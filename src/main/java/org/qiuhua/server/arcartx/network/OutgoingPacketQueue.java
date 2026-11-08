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
    /** 单批最多投递的分片数，避免一次性向单连接写入过多数据 */
    private static final int MAX_DELIVERY_FRAMES = 128;
    /** 单批最多投递的字节数（首个分片始终允许发送，保证最终能推进） */
    private static final long MAX_DELIVERY_BYTES = 256L * 1024;
    private static final int MAX_INITIALIZATION_PACKETS = MAX_PENDING_PACKETS * 8;
    /** 初始化消息使用独立预算，避免大量初始化包挤占普通消息额度 */
    private static final long MAX_INITIALIZATION_BYTES = MAX_PENDING_BYTES;
    private static final int MAX_INITIALIZATION_STEPS_PER_TICK = 32;
    private static final long MAX_INITIALIZATION_TIME_NANOS = 2_000_000L;

    private final UUID playerId;
    private final PlayerConnection playerConnection;
    private final ArrayDeque<PendingEntry> pendingEntries = new ArrayDeque<>();
    private int pendingNormalPackets;
    private int pendingInitializationPackets;
    private int pendingInitializationEntries;
    /** 普通消息待发送字节数 */
    private long pendingBytes;
    /** 初始化消息待发送字节数，与普通消息预算隔离 */
    private long pendingInitializationBytes;
    /** 已完成编码、等待按字节预算投递的分片 */
    private PendingDelivery pendingDelivery;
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

    /**
     * 已编码分片的分批投递游标；只有全部分片发送完后才允许处理下一个包。
     */
    private static final class PendingDelivery {
        private final List<byte[]> frames;
        private final InitializationEntry initialization;
        private int nextFrame;

        private PendingDelivery(List<byte[]> frames, InitializationEntry initialization) {
            this.frames = frames;
            this.initialization = initialization;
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
        boolean duplicate = false;
        BacklogWarning backlogWarning = null;
        synchronized (this) {
            if (closed || !OutgoingPacketDispatcher.isCurrent(this)) {
                return;
            }
            if (pendingInitializationEntries > 0) {
                // 同一玩家同时只保留一个初始化流程，重复请求直接合并/忽略
                duplicate = true;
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

        if (duplicate) {
            MSLogger.debug("玩家 {} 的 ArcartX 初始化尚未完成，忽略重复初始化请求", playerId);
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
                    || pendingInitializationBytes + packet.pendingBytes() > MAX_INITIALIZATION_BYTES) {
                initialization.failed = true;
                overflow = true;
                if (!initialization.overflowWarningLogged) {
                    initialization.overflowWarningLogged = true;
                    shouldWarn = true;
                }
            } else {
                initialization.pendingPackets.addLast(packet);
                pendingInitializationPackets++;
                pendingInitializationBytes += packet.pendingBytes();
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
        int deliveredFrames = 0;
        long deliveredBytes = 0;

        while (processed < MAX_PACKETS_PER_BATCH) {
            PendingDelivery delivery;
            synchronized (this) {
                if (closed || !OutgoingPacketDispatcher.isCurrent(this)) {
                    clearPending();
                    workerScheduled = false;
                    return;
                }
                delivery = pendingDelivery;
            }

            if (delivery != null) {
                int sentFrames = 0;
                long sentBytes = 0;
                try {
                    while (delivery.nextFrame < delivery.frames.size()
                            && sentFrames < MAX_DELIVERY_FRAMES
                            && (sentFrames == 0
                            || deliveredBytes + sentBytes + delivery.frames.get(delivery.nextFrame).length <= MAX_DELIVERY_BYTES)) {
                        if (!isActive()) {
                            return;
                        }
                        byte[] frame = delivery.frames.get(delivery.nextFrame);
                        playerConnection.sendPacket(new PluginMessagePacket(NetWorkManager.CHANNEL, frame));
                        delivery.nextFrame++;
                        sentFrames++;
                        sentBytes += frame.length;
                    }
                } catch (Exception e) {
                    MSLogger.error("发送 ArcartX 出站分片失败: player={}", e, playerId);
                    if (delivery.initialization != null) {
                        markInitializationFailed(delivery.initialization);
                    }
                    synchronized (this) {
                        if (pendingDelivery == delivery) {
                            pendingDelivery = null;
                        }
                    }
                    continue;
                }

                deliveredFrames += sentFrames;
                deliveredBytes += sentBytes;
                if (delivery.nextFrame < delivery.frames.size()) {
                    // 当前包还有分片，下一批继续投递
                    if (!OutgoingPacketDispatcher.schedule(this)) {
                        discardPendingAfterRejection();
                    }
                    return;
                }
                synchronized (this) {
                    if (pendingDelivery == delivery) {
                        pendingDelivery = null;
                    }
                }
                continue;
            }

            if (deliveredBytes >= MAX_DELIVERY_BYTES && deliveredFrames > 0) {
                // 达到本批投递预算，让出工作线程，剩余消息下一批继续
                if (!OutgoingPacketDispatcher.schedule(this)) {
                    discardPendingAfterRejection();
                }
                return;
            }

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
                        pendingInitializationBytes -= packet.pendingBytes();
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
                synchronized (this) {
                    if (closed || !OutgoingPacketDispatcher.isCurrent(this)) {
                        clearPending();
                        workerScheduled = false;
                        return;
                    }
                    pendingDelivery = new PendingDelivery(frames, packetInitialization);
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
            if (pendingEntries.isEmpty() && pendingDelivery == null) {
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
        long totalBytes = pendingBytes + pendingInitializationBytes;
        if (backlogWarningLogged
                || (pendingNormalPackets < MAX_PENDING_PACKETS * 3 / 4
                && pendingInitializationPackets < MAX_INITIALIZATION_PACKETS * 3 / 4
                && totalBytes < MAX_PENDING_BYTES * 3 / 4)) {
            return null;
        }
        backlogWarningLogged = true;
        return new BacklogWarning(pendingNormalPackets, pendingInitializationPackets, totalBytes);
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
        pendingDelivery = null;
        pendingNormalPackets = 0;
        pendingInitializationPackets = 0;
        pendingInitializationEntries = 0;
        pendingBytes = 0;
        pendingInitializationBytes = 0;
    }
}
