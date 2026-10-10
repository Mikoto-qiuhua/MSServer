package org.qiuhua.server.arcartx.network;

import net.minestom.server.network.packet.server.common.PluginMessagePacket;
import net.minestom.server.network.player.PlayerConnection;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class OutgoingPacketQueue {

    private static final int MAX_PENDING_PACKETS = 2048;
    private static final long MAX_PENDING_BYTES = 16L * 1024 * 1024;
    private static final int MAX_PACKETS_PER_BATCH = 128;
    private static final int MAX_INITIALIZATION_PACKETS = MAX_PENDING_PACKETS * 8;
    private static final int MAX_PENDING_INITIALIZATIONS = 16;
    private static final int MAX_INITIALIZATION_STEPS_PER_TICK = 32;
    private static final long MAX_INITIALIZATION_TIME_NANOS = 2_000_000L;

    private final UUID playerId;
    private final PlayerConnection playerConnection;
    private final ArrayDeque<PendingEntry> pendingEntries = new ArrayDeque<>();
    private int pendingNormalPackets;
    private int pendingInitializationPackets;
    private int pendingInitializationEntries;
    private long pendingBytes;
    private boolean workerScheduled;
    private volatile boolean closed;
    private boolean overflowWarningLogged;
    private boolean backlogWarningLogged;

    private interface PendingEntry {
    }

    private record PacketEntry(OutgoingPacket packet) implements PendingEntry {
    }

    private static final class InitializationEntry implements PendingEntry {
        private final RPGPlayer player;
        private final Supplier<Iterator<Consumer<RPGPlayer>>> stepsSupplier;
        private final Consumer<RPGPlayer> completion;
        private final ArrayDeque<OutgoingPacket> pendingPackets = new ArrayDeque<>();
        private Iterator<Consumer<RPGPlayer>> steps;
        private boolean producing;
        private boolean stepsComplete;
        private boolean completionProduced;
        private volatile boolean failed;
        private boolean overflowWarningLogged;

        private InitializationEntry(RPGPlayer player,
                                    Supplier<Iterator<Consumer<RPGPlayer>>> stepsSupplier,
                                    Consumer<RPGPlayer> completion) {
            this.player = player;
            this.stepsSupplier = stepsSupplier;
            this.completion = completion;
        }
    }

    private record BacklogWarning(int normalPackets, int initializationPackets, long pendingBytes) {
    }

    OutgoingPacketQueue(UUID playerId, PlayerConnection playerConnection) {
        this.playerId = playerId;
        this.playerConnection = playerConnection;
    }

    UUID playerId() {
        return playerId;
    }

    boolean uses(PlayerConnection connection) {
        return playerConnection == connection;
    }

    boolean isClosed() {
        return closed;
    }

    void submit(OutgoingPacket packet) {
        boolean shouldSchedule = false;
        boolean shouldWarn = false;
        BacklogWarning backlogWarning = null;
        synchronized (this) {
            if (closed) {
                return;
            }
            if (pendingNormalPackets >= MAX_PENDING_PACKETS
                    || pendingBytes + packet.pendingBytes() > MAX_PENDING_BYTES) {
                if (!overflowWarningLogged) {
                    overflowWarningLogged = true;
                    shouldWarn = true;
                }
            } else {
                pendingEntries.addLast(new PacketEntry(packet));
                pendingNormalPackets++;
                pendingBytes += packet.pendingBytes();
                backlogWarning = takeBacklogWarning();
                if (!workerScheduled) {
                    workerScheduled = true;
                    shouldSchedule = true;
                }
            }
        }

        if (shouldWarn) {
            MSLogger.warn("玩家 {} 的 ArcartX 出站队列已满，丢弃消息 {}", playerId, packet.id());
        }
        logBacklog(backlogWarning);
        if (shouldSchedule && !OutgoingPacketDispatcher.schedule(this)) {
            discardPendingAfterRejection();
        }
    }

    void submitInitialization(RPGPlayer player,
                              Supplier<Iterator<Consumer<RPGPlayer>>> steps,
                              Consumer<RPGPlayer> completion) {
        boolean shouldSchedule = false;
        boolean shouldWarn = false;
        BacklogWarning backlogWarning = null;
        synchronized (this) {
            if (closed || !OutgoingPacketDispatcher.isCurrent(this)) {
                return;
            }
            if (pendingInitializationEntries >= MAX_PENDING_INITIALIZATIONS) {
                if (!overflowWarningLogged) {
                    overflowWarningLogged = true;
                    shouldWarn = true;
                }
            } else {
                pendingEntries.addLast(new InitializationEntry(player, steps, completion));
                pendingInitializationEntries++;
                backlogWarning = takeBacklogWarning();
                if (!workerScheduled) {
                    workerScheduled = true;
                    shouldSchedule = true;
                }
            }
        }

        if (shouldWarn) {
            MSLogger.warn("玩家 {} 的 ArcartX 出站队列已满，丢弃初始化请求", playerId);
        }
        logBacklog(backlogWarning);
        if (shouldSchedule && !OutgoingPacketDispatcher.schedule(this)) {
            discardPendingAfterRejection();
        }
    }

    void submitInitializationPacket(Object initializationToken,
                                    PlayerConnection captureConnection,
                                    PlayerConnection submittedConnection,
                                    OutgoingPacket packet) {
        boolean shouldWarn = false;
        boolean connectionChanged = false;
        boolean overflow = false;
        BacklogWarning backlogWarning = null;
        synchronized (this) {
            if (closed || !OutgoingPacketDispatcher.isCurrent(this)
                    || !(initializationToken instanceof InitializationEntry initialization)
                    || pendingEntries.peekFirst() != initialization
                    || !initialization.producing) {
                return;
            }
            if (initialization.failed) {
                return;
            }
            if (captureConnection != playerConnection || submittedConnection != playerConnection) {
                initialization.failed = true;
                connectionChanged = true;
            } else if (pendingInitializationPackets >= MAX_INITIALIZATION_PACKETS
                    || pendingBytes + packet.pendingBytes() > MAX_PENDING_BYTES) {
                initialization.failed = true;
                overflow = true;
                if (!initialization.overflowWarningLogged) {
                    initialization.overflowWarningLogged = true;
                    shouldWarn = true;
                }
            } else {
                initialization.pendingPackets.addLast(packet);
                pendingInitializationPackets++;
                pendingBytes += packet.pendingBytes();
                backlogWarning = takeBacklogWarning();
            }
        }

        if (connectionChanged) {
            MSLogger.warn("玩家 {} 的 ArcartX 初始化期间连接已变化，终止本次初始化", playerId);
        }
        if (overflow) {
            if (shouldWarn) {
                MSLogger.warn("玩家 {} 的 ArcartX 初始化出站队列已满，终止本次初始化", playerId);
            }
            throw new IllegalStateException("ArcartX 初始化出站队列已满");
        }
        logBacklog(backlogWarning);
    }

    void drainBatch() {
        int processed = 0;
        while (processed < MAX_PACKETS_PER_BATCH) {
            OutgoingPacket packet;
            InitializationEntry packetInitialization = null;
            InitializationEntry initializationToSchedule = null;
            boolean scheduleCompletion = false;
            synchronized (this) {
                if (closed || !OutgoingPacketDispatcher.isCurrent(this)) {
                    clearPending();
                    workerScheduled = false;
                    return;
                }
                PendingEntry pendingEntry = pendingEntries.peekFirst();
                if (pendingEntry == null) {
                    workerScheduled = false;
                    overflowWarningLogged = false;
                    backlogWarningLogged = false;
                    return;
                }

                if (pendingEntry instanceof PacketEntry packetEntry) {
                    pendingEntries.pollFirst();
                    packet = packetEntry.packet();
                    pendingNormalPackets--;
                    pendingBytes -= packet.pendingBytes();
                } else {
                    InitializationEntry initialization = (InitializationEntry) pendingEntry;
                    packet = initialization.pendingPackets.pollFirst();
                    if (packet != null) {
                        pendingInitializationPackets--;
                        pendingBytes -= packet.pendingBytes();
                        packetInitialization = initialization;
                    } else if (initialization.producing) {
                        workerScheduled = false;
                        return;
                    } else if (initialization.failed) {
                        pendingEntries.pollFirst();
                        pendingInitializationEntries--;
                        continue;
                    } else if (!initialization.stepsComplete) {
                        initialization.producing = true;
                        initializationToSchedule = initialization;
                        workerScheduled = false;
                    } else if (!initialization.completionProduced) {
                        initialization.producing = true;
                        initializationToSchedule = initialization;
                        scheduleCompletion = true;
                        workerScheduled = false;
                    } else {
                        pendingEntries.pollFirst();
                        pendingInitializationEntries--;
                        continue;
                    }
                }
            }

            if (initializationToSchedule != null) {
                scheduleInitialization(initializationToSchedule, scheduleCompletion);
                return;
            }
            try {
                List<byte[]> frames = OutgoingPacketEncoder.encode(packet);
                for (byte[] frame : frames) {
                    if (!isActive()) {
                        return;
                    }
                    playerConnection.sendPacket(new PluginMessagePacket(NetWorkManager.CHANNEL, frame));
                }
            } catch (Exception e) {
                MSLogger.error("发送 ArcartX 出站消息失败: player={}, messageId={}, code={}",
                        e, playerId, packet.id(), packet.code());
                if (packetInitialization != null) {
                    markInitializationFailed(packetInitialization);
                }
            }
            processed++;
        }

        synchronized (this) {
            if (closed || !OutgoingPacketDispatcher.isCurrent(this)) {
                clearPending();
                workerScheduled = false;
                return;
            }
            if (pendingEntries.isEmpty()) {
                workerScheduled = false;
                overflowWarningLogged = false;
                backlogWarningLogged = false;
                return;
            }
        }
        if (!OutgoingPacketDispatcher.schedule(this)) {
            discardPendingAfterRejection();
        }
    }

    void close() {
        synchronized (this) {
            closed = true;
            clearPending();
            workerScheduled = false;
        }
    }

    private boolean isActive() {
        return !closed && OutgoingPacketDispatcher.isCurrent(this);
    }

    private void discardPendingAfterRejection() {
        int droppedMessages;
        synchronized (this) {
            if (closed) {
                workerScheduled = false;
                return;
            }
            droppedMessages = pendingNormalPackets + pendingInitializationPackets;
            clearPending();
            workerScheduled = false;
            overflowWarningLogged = false;
            backlogWarningLogged = false;
        }
        if (droppedMessages > 0) {
            OutgoingPacketDispatcher.logRejected(playerId, droppedMessages);
        }
    }

    private void scheduleInitialization(InitializationEntry initialization, boolean completion) {
        try {
            initialization.player.scheduleNextTick(entity -> {
                if (entity instanceof RPGPlayer player) {
                    runInitializationCallback(initialization, player, completion);
                } else {
                    failInitialization(initialization, new IllegalStateException(
                            "ArcartX 初始化回调的实体不是 RPGPlayer"));
                }
            });
        } catch (Throwable throwable) {
            failInitialization(initialization, throwable);
        }
    }

    private void runInitializationCallback(InitializationEntry initialization,
                                           RPGPlayer player,
                                           boolean completion) {
        if (!isInitializationActive(initialization)) {
            return;
        }

        Throwable failure = null;
        boolean hasMoreSteps = false;
        try {
            if (completion) {
                OutgoingPacketDispatcher.withInitializationCapture(
                        this, initialization, playerConnection,
                        () -> initialization.completion.accept(player));
            } else {
                if (initialization.steps == null) {
                    initialization.steps = initialization.stepsSupplier.get();
                }
                int processed = 0;
                long startedAt = System.nanoTime();
                while (processed < MAX_INITIALIZATION_STEPS_PER_TICK) {
                    if (initialization.failed || !initialization.steps.hasNext()) {
                        break;
                    }
                    if (processed > 0 && System.nanoTime() - startedAt >= MAX_INITIALIZATION_TIME_NANOS) {
                        break;
                    }
                    Consumer<RPGPlayer> step = initialization.steps.next();
                    OutgoingPacketDispatcher.withInitializationCapture(
                            this, initialization, playerConnection,
                            () -> step.accept(player));
                    processed++;
                }
                hasMoreSteps = !initialization.failed && initialization.steps.hasNext();
            }
        } catch (Throwable throwable) {
            failure = throwable;
        }
        finishInitializationCallback(initialization, completion, hasMoreSteps, failure);
    }

    private void finishInitializationCallback(InitializationEntry initialization,
                                              boolean completion,
                                              boolean hasMoreSteps,
                                              Throwable failure) {
        boolean shouldSchedule = false;
        synchronized (this) {
            initialization.producing = false;
            if (!closed && OutgoingPacketDispatcher.isCurrent(this)
                    && pendingEntries.peekFirst() == initialization) {
                if (failure != null) {
                    initialization.failed = true;
                } else if (!initialization.failed) {
                    if (completion) {
                        initialization.completionProduced = true;
                    } else if (!hasMoreSteps) {
                        initialization.stepsComplete = true;
                    }
                }
                if (!workerScheduled) {
                    workerScheduled = true;
                    shouldSchedule = true;
                }
            }
        }

        if (failure != null) {
            MSLogger.error("处理 ArcartX 初始化回调失败: player={}", failure, playerId);
        }
        if (shouldSchedule && !OutgoingPacketDispatcher.schedule(this)) {
            discardPendingAfterRejection();
        }
    }

    private void failInitialization(InitializationEntry initialization, Throwable failure) {
        boolean shouldSchedule = false;
        synchronized (this) {
            initialization.producing = false;
            initialization.failed = true;
            if (!closed && OutgoingPacketDispatcher.isCurrent(this)
                    && pendingEntries.peekFirst() == initialization
                    && !workerScheduled) {
                workerScheduled = true;
                shouldSchedule = true;
            }
        }
        MSLogger.error("安排 ArcartX 初始化回调失败: player={}", failure, playerId);
        if (shouldSchedule && !OutgoingPacketDispatcher.schedule(this)) {
            discardPendingAfterRejection();
        }
    }

    private void markInitializationFailed(InitializationEntry initialization) {
        initialization.failed = true;
    }

    private boolean isInitializationActive(InitializationEntry initialization) {
        synchronized (this) {
            return initialization != null
                    && !closed
                    && OutgoingPacketDispatcher.isCurrent(this)
                    && pendingEntries.peekFirst() == initialization
                    && initialization.producing
                    && !initialization.failed;
        }
    }

    private BacklogWarning takeBacklogWarning() {
        if (backlogWarningLogged
                || (pendingNormalPackets < MAX_PENDING_PACKETS * 3 / 4
                && pendingInitializationPackets < MAX_INITIALIZATION_PACKETS * 3 / 4
                && pendingBytes < MAX_PENDING_BYTES * 3 / 4)) {
            return null;
        }
        backlogWarningLogged = true;
        return new BacklogWarning(pendingNormalPackets, pendingInitializationPackets, pendingBytes);
    }

    private void logBacklog(BacklogWarning backlogWarning) {
        if (backlogWarning != null) {
            OutgoingPacketDispatcher.onBacklog(playerId,
                    backlogWarning.normalPackets(),
                    backlogWarning.initializationPackets(),
                    backlogWarning.pendingBytes());
        }
    }

    private void clearPending() {
        for (PendingEntry entry : pendingEntries) {
            if (entry instanceof InitializationEntry initialization) {
                initialization.pendingPackets.clear();
                initialization.failed = true;
            }
        }
        pendingEntries.clear();
        pendingNormalPackets = 0;
        pendingInitializationPackets = 0;
        pendingInitializationEntries = 0;
        pendingBytes = 0;
    }
}
