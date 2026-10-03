package org.qiuhua.server.arcartx.network;

import net.minestom.server.network.packet.server.common.PluginMessagePacket;
import net.minestom.server.network.player.PlayerConnection;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;

final class OutgoingPacketQueue {

    private static final int MAX_PENDING_PACKETS = 2048;
    private static final long MAX_PENDING_BYTES = 16L * 1024 * 1024;
    private static final int MAX_PACKETS_PER_BATCH = 128;

    private final UUID playerId;
    private final PlayerConnection playerConnection;
    private final ArrayDeque<OutgoingPacket> pendingPackets = new ArrayDeque<>();
    private long pendingBytes;
    private boolean workerScheduled;
    private boolean closed;
    private boolean overflowWarningLogged;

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

    synchronized boolean isClosed() {
        return closed;
    }

    void submit(OutgoingPacket packet) {
        boolean shouldSchedule = false;
        boolean shouldWarn = false;
        synchronized (this) {
            if (closed) {
                return;
            }
            if (pendingPackets.size() >= MAX_PENDING_PACKETS
                    || pendingBytes + packet.pendingBytes() > MAX_PENDING_BYTES) {
                if (!overflowWarningLogged) {
                    overflowWarningLogged = true;
                    shouldWarn = true;
                }
            } else {
                pendingPackets.addLast(packet);
                pendingBytes += packet.pendingBytes();
                if (!workerScheduled) {
                    workerScheduled = true;
                    shouldSchedule = true;
                }
            }
        }

        if (shouldWarn) {
            MSLogger.warn("玩家 {} 的 ArcartX 出站队列已满，丢弃消息 {}", playerId, packet.id());
        }
        if (shouldSchedule && !OutgoingPacketDispatcher.schedule(this)) {
            discardPendingAfterRejection();
        }
    }

    void drainBatch() {
        int processed = 0;
        while (processed < MAX_PACKETS_PER_BATCH) {
            OutgoingPacket packet;
            synchronized (this) {
                if (closed || !OutgoingPacketDispatcher.isCurrent(this)) {
                    clearPending();
                    workerScheduled = false;
                    return;
                }
                packet = pendingPackets.pollFirst();
                if (packet == null) {
                    workerScheduled = false;
                    overflowWarningLogged = false;
                    return;
                }
                pendingBytes -= packet.pendingBytes();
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
            }
            processed++;
        }

        synchronized (this) {
            if (closed || !OutgoingPacketDispatcher.isCurrent(this)) {
                clearPending();
                workerScheduled = false;
                return;
            }
            if (pendingPackets.isEmpty()) {
                workerScheduled = false;
                overflowWarningLogged = false;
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
        synchronized (this) {
            return !closed && OutgoingPacketDispatcher.isCurrent(this);
        }
    }

    private void discardPendingAfterRejection() {
        int droppedMessages;
        synchronized (this) {
            if (closed) {
                workerScheduled = false;
                return;
            }
            droppedMessages = pendingPackets.size();
            clearPending();
            workerScheduled = false;
            overflowWarningLogged = false;
        }
        if (droppedMessages > 0) {
            OutgoingPacketDispatcher.logRejected(playerId, droppedMessages);
        }
    }

    private void clearPending() {
        pendingPackets.clear();
        pendingBytes = 0;
    }
}
