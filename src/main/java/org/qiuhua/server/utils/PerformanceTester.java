package org.qiuhua.server.utils;

import org.qiuhua.server.utils.logger.MSLogger;

public class PerformanceTester {
    /**
     * 测量代码执行时间
     */
    public static long measureExecutionTime(Runnable task) {
        long startTime = TimeUtils.systemTimestamp();
        task.run();
        long endTime = TimeUtils.systemTimestamp();
        return endTime - startTime;
    }

    /**
     * 多次测试取平均值
     */
    public static void measureAverageTime(Runnable task, int iterations) {
        long totalTime = 0;
        for (int i = 0; i < iterations; i++) {
            totalTime += measureExecutionTime(task);
        }
        MSLogger.warn("平均耗时 {}ms | 总耗时 {}ms", (totalTime / iterations), totalTime);
    }
}
