package org.qiuhua.server.arcartx.network;

import net.minestom.server.network.player.PlayerConnection;
import org.qiuhua.server.arcartx.util.ByteArrayUtils;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** 管理 ArcartX 出站消息的有界编码线程池和逐玩家有序发送队列。 */
public final class OutgoingPacketDispatcher {

    private static final int WORKER_COUNT = Math.clamp(Runtime.getRuntime().availableProcessors(), 1, 2);
    private static final int WORKER_QUEUE_CAPACITY = 1024;
    private static final AtomicInteger threadCounter = new AtomicInteger();
    private static final AtomicBoolean shuttingDown = new AtomicBoolean();
    private static final ConcurrentMap<UUID, OutgoingPacketQueue> connections = new ConcurrentHashMap<>();
    private static final ThreadLocal<InitializationCapture> initializationCapture = new ThreadLocal<>();
    private static final ThreadPoolExecutor encoder = createEncoder();

    private record InitializationCapture(OutgoingPacketQueue queue,
                                         Object initializationToken,
                                         UUID playerId,
                                         PlayerConnection connection) {
    }

    private OutgoingPacketDispatcher() {
    }

    static void submit(UUID playerId, PlayerConnection playerConnection, OutgoingPacket packet) {
        if (shuttingDown.get()) {
            return;
        }

        InitializationCapture capture = initializationCapture.get();
        if (capture != null && capture.playerId().equals(playerId)) {
            capture.queue().submitInitializationPacket(
                    capture.initializationToken(), capture.connection(), playerConnection, packet);
            return;
        }

        OutgoingPacketQueue queue = connectionQueue(playerId, playerConnection);
        if (shuttingDown.get()) {
            connections.remove(playerId, queue);
            queue.close();
            return;
        }
        queue.submit(packet);
    }

    /**
     * 按玩家出站 FIFO 队列执行初始化步骤，并在全部初始化消息发出后运行完成回调。
     */
    public static void submitInitialization(
            RPGPlayer player,
            Supplier<Iterator<Consumer<RPGPlayer>>> steps,
            Consumer<RPGPlayer> completion) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(steps, "steps");
        Objects.requireNonNull(completion, "completion");
        if (shuttingDown.get()) {
            return;
        }

        UUID playerId = player.getUuid();
        PlayerConnection playerConnection = player.getPlayerConnection();
        OutgoingPacketQueue queue = connectionQueue(playerId, playerConnection);
        if (shuttingDown.get()) {
            connections.remove(playerId, queue);
            queue.close();
            return;
        }
        queue.submitInitialization(player, steps, completion);
    }

    private static OutgoingPacketQueue connectionQueue(UUID playerId, PlayerConnection playerConnection) {
        return connections.compute(playerId, (uuid, current) -> {
            if (current == null || current.isClosed() || !current.uses(playerConnection)) {
                if (current != null) {
                    current.close();
                }
                return new OutgoingPacketQueue(uuid, playerConnection);
            }
            return current;
        });
    }

    static boolean isPreparingInitialization(RPGPlayer player) {
        InitializationCapture capture = initializationCapture.get();
        return capture != null && capture.playerId().equals(player.getUuid());
    }

    static void withInitializationCapture(OutgoingPacketQueue queue,
                                          Object initializationToken,
                                          PlayerConnection connection,
                                          Runnable callback) {
        InitializationCapture previous = initializationCapture.get();
        initializationCapture.set(new InitializationCapture(
                queue, initializationToken, queue.playerId(), connection));
        try {
            callback.run();
        } finally {
            if (previous == null) {
                initializationCapture.remove();
            } else {
                initializationCapture.set(previous);
            }
        }
    }

    /** 玩家断开时清理对应连接尚未发送的消息。 */
    public static void disconnect(UUID playerId, PlayerConnection playerConnection) {
        connections.computeIfPresent(playerId, (uuid, queue) -> {
            if (!queue.uses(playerConnection)) {
                return queue;
            }
            queue.close();
            return null;
        });
    }

    /** 关闭出站编码线程池并清空待发送消息。 */
    public static void shutdown() {
        if (!shuttingDown.compareAndSet(false, true)) {
            return;
        }

        for (Map.Entry<UUID, OutgoingPacketQueue> entry : connections.entrySet()) {
            entry.getValue().close();
        }
        connections.clear();
        encoder.shutdown();
        try {
            if (!encoder.awaitTermination(5, TimeUnit.SECONDS)) {
                encoder.shutdownNow();
            }
        } catch (InterruptedException e) {
            encoder.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    static boolean schedule(OutgoingPacketQueue queue) {
        if (shuttingDown.get()) {
            return false;
        }
        try {
            encoder.execute(queue::drainBatch);
            return true;
        } catch (RejectedExecutionException e) {
            return false;
        }
    }

    static boolean isCurrent(OutgoingPacketQueue queue) {
        return connections.get(queue.playerId()) == queue;
    }

    private static ThreadPoolExecutor createEncoder() {
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(() -> {
                try {
                    runnable.run();
                } finally {
                    ByteArrayUtils.releaseCompressionResources();
                }
            }, "ArcartX-Packet-" + threadCounter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        return new ThreadPoolExecutor(
                WORKER_COUNT,
                WORKER_COUNT,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(WORKER_QUEUE_CAPACITY),
                threadFactory,
                new ThreadPoolExecutor.AbortPolicy()
        );
    }

    static void logRejected(UUID playerId, int droppedMessages) {
        MSLogger.warn("玩家 {} 的 ArcartX 编码任务队列已满，丢弃 {} 条待发送消息", playerId, droppedMessages);
    }

    static void onBacklog(UUID playerId,
                          int normalPackets,
                          int initializationPackets,
                          long pendingBytes) {
        MSLogger.warn("玩家 {} 的 ArcartX 出站队列出现积压: normal={}, initialization={}, bytes={}",
                playerId, normalPackets, initializationPackets, pendingBytes);
    }
}
