package org.qiuhua.server;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.event.server.ServerTickMonitorEvent;
import net.minestom.server.monitoring.BenchmarkManager;
import net.minestom.server.monitoring.TickMonitor;
import net.minestom.server.monitoring.ThreadResult;
import net.minestom.server.utils.time.TimeUnit;
import org.qiuhua.server.base.config.ServerConfig;
import org.qiuhua.server.utils.logger.MSLogger;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 使用 Minestom 自带的监控数据提供服务器性能快照。
 */
public class ServerStatus {

    private static final PlainTextComponentSerializer PLAIN_TEXT = PlainTextComponentSerializer.plainText();
    private static final AtomicReference<TickMonitor> lastTick = new AtomicReference<>();
    private static final double CPU_BUSY_PERCENTAGE = 50D;
    private static final double CPU_HIGH_PERCENTAGE = 80D;
    private static final double BLOCKED_NOTICE_PERCENTAGE = 5D;
    private static final double BLOCKED_HIGH_PERCENTAGE = 10D;
    private static final double WAITED_DOMINANT_PERCENTAGE = 80D;

    private static final BenchmarkManager benchmarkManager = MinecraftServer.getBenchmarkManager();

    public ServerStatus() {
        benchmarkManager.enable(Duration.ofSeconds(10));
        MinecraftServer.getGlobalEventHandler().addListener(ServerTickMonitorEvent.class,
                event -> lastTick.set(event.getTickMonitor()));
        if(ServerConfig.statusMessageTime > 0){
            MinecraftServer.getSchedulerManager().buildTask(this::logStatus)
                    .delay(ServerConfig.statusMessageTime, TimeUnit.MINUTE)
                    .repeat(ServerConfig.statusMessageTime, TimeUnit.MINUTE)
                    .schedule();
        }
    }

    /**
     * 构建供管理指令和控制台日志共用的性能快照。
     */
    public static Component getStatusComponent() {
        double usedMemoryMb = benchmarkManager.getUsedMemory() / 1_000_000D;
        Component status = Component.text("服务器性能状态")
                .append(Component.newline())
                .append(Component.text("在线玩家: " + MinecraftServer.getConnectionManager().getOnlinePlayerCount()))
                .append(Component.newline())
                .append(Component.text("已用堆内存: " + roundToTwoDecimals(usedMemoryMb) + " MB"));

        TickMonitor tickMonitor = lastTick.get();
        if (tickMonitor == null) {
            status = status.append(Component.newline())
                    .append(Component.text("Tick 监控: 暂无数据"));
        } else {
            status = status.append(Component.newline())
                    .append(Component.text("Tick 处理耗时: " + roundToTwoDecimals(tickMonitor.getTickTime()) + " ms"))
                    .append(Component.newline())
                    .append(Component.text("跨线程获取耗时: " + roundToTwoDecimals(tickMonitor.getAcquisitionTime()) + " ms"));
        }

        return status.append(Component.newline()).append(getThreadMonitoringComponent());
    }

    private static Component getThreadMonitoringComponent() {
        List<Map.Entry<String, ThreadResult>> threadResults = new ArrayList<>(benchmarkManager.getResultMap().entrySet());
        if (threadResults.isEmpty()) {
            return Component.text("Minestom 线程监控: 暂无数据");
        }

        threadResults.sort(Map.Entry.comparingByKey());
        Component status = Component.text("Minestom 线程监控:");
        for (Map.Entry<String, ThreadResult> entry : threadResults) {
            ThreadResult result = entry.getValue();
            status = status.append(Component.newline())
                    .append(Component.text("线程: " + entry.getKey()
                            + " | 线程 CPU 占用: " + percentage(result.getCpuPercentage())
                            + " | 用户态 CPU: " + percentage(result.getUserPercentage())
                            + " | 锁阻塞: " + percentage(result.getBlockedPercentage())
                            + " | 等待状态: " + percentage(result.getWaitedPercentage())
                            + " | 综合性能状态: " + getOverallThreadStatus(entry.getKey(), result)));
        }
        return status;
    }

    /**
     * 将采样指标转换为便于排查的提示；该阈值用于快速观察，不等同于通用健康判定。
     */
    private static String getOverallThreadStatus(String threadName, ThreadResult result) {
        double cpu = result.getCpuPercentage();
        double user = result.getUserPercentage();
        double blocked = result.getBlockedPercentage();
        double waited = result.getWaitedPercentage();
        List<String> findings = new ArrayList<>();

        if (cpu >= CPU_HIGH_PERCENTAGE) {
            findings.add(getCpuFinding("线程 CPU 负载偏高", cpu, user));
        } else if (cpu >= CPU_BUSY_PERCENTAGE) {
            findings.add(getCpuFinding("线程 CPU 较忙", cpu, user));
        }

        if (blocked >= BLOCKED_HIGH_PERCENTAGE) {
            findings.add("锁竞争明显");
        } else if (blocked >= BLOCKED_NOTICE_PERCENTAGE) {
            findings.add("存在锁阻塞");
        }

        if (!findings.isEmpty()) {
            return String.join("；", findings);
        }
        if (waited >= WAITED_DOMINANT_PERCENTAGE) {
            if (threadName.startsWith(MinecraftServer.THREAD_NAME_TICK_SCHEDULER)) {
                return "主要等待下一次 Tick（调度线程通常正常）";
            }
            return "主要处于等待状态";
        }
        return "运行正常";
    }

    private static String getCpuFinding(String description, double cpu, double user) {
        if (cpu > 0D && user / cpu >= 0.8D) {
            return description + "（以用户态运行为主）";
        }
        if (cpu > 0D && user / cpu <= 0.2D) {
            return description + "（系统态耗时较多）";
        }
        return description;
    }

    private static String percentage(double value) {
        return roundToTwoDecimals(value) + "%";
    }

    private static double roundToTwoDecimals(double value) {
        return Math.round(value * 100D) / 100D;
    }

    private void logStatus() {
        MSLogger.info("性能状态快照:\n{}", PLAIN_TEXT.serialize(getStatusComponent()));
    }
}
