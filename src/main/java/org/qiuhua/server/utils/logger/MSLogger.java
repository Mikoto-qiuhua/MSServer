package org.qiuhua.server.utils.logger;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import org.qiuhua.server.module.player.RPGPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.slf4j.helpers.MessageFormatter;
import org.slf4j.spi.LocationAwareLogger;

public class MSLogger {

    /**
     * FQCN - Full Qualified Class Name
     * 告诉 Logback 真正的日志包装类是谁
     */
    private static final String FQCN = MSLogger.class.getName();

    /**
     * 使用 LocationAwareLogger 获取正确的调用位置
     */
    private static final LocationAwareLogger LOGGER = (LocationAwareLogger) LoggerFactory.getLogger("Minestom");

    private MSLogger() {}

    /**
     * 修改 Root Logger 日志等级
     * @param levelName
     */
    public static void setLogLevel(String levelName) {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        ch.qos.logback.classic.Logger rootLogger = context.getLogger(Logger.ROOT_LOGGER_NAME);
        Level level = Level.toLevel(levelName.toUpperCase(), Level.INFO);
        rootLogger.setLevel(level);
        info("日志等级已切换为 {}", level);
    }


    public static void debug(String format, Object... args) {
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.DEBUG_INT, formattedMessage, null, null);
    }

    public static void warn(String format, Object... args) {
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.WARN_INT, formattedMessage, null, null);
    }

    public static void info(String format, Object... args) {
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.INFO_INT, formattedMessage, null, null);
    }

    public static void error(String format, Object... args) {
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.ERROR_INT, formattedMessage, null, null);
    }

    public static void error(String format, Throwable throwable, Object... args) {
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.ERROR_INT, formattedMessage, null, throwable);
    }

    // ==================== 参数化日志方法 ====================

    public static void debug(RPGPlayer player, String format, Object... args) {
        setupContext(player.getUsername());
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.DEBUG_INT, formattedMessage, null, null);
        clearContext();
    }

    public static void info(RPGPlayer player, String format, Object... args) {
        setupContext(player.getUsername());
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.INFO_INT, formattedMessage, null, null);
        clearContext();
    }

    public static void warn(RPGPlayer player, String format, Object... args) {
        setupContext(player.getUsername());
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.WARN_INT, formattedMessage, null, null);
        clearContext();
    }

    public static void error(RPGPlayer player, String format, Object... args) {
        setupContext(player.getUsername());
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.ERROR_INT, formattedMessage, null, null);
        clearContext();
    }

    public static void error(RPGPlayer player, String format, Throwable throwable, Object... args) {
        setupContext(player.getUsername());
        String formattedMessage = formatMessage(format, args);
        LOGGER.log(null, FQCN, LocationAwareLogger.ERROR_INT, formattedMessage, null, throwable);
        clearContext();
    }

    // ==================== 私有辅助方法 ====================

    private static String formatMessage(String format, Object... args) {
        if (args == null || args.length == 0) {
            return format;
        }
        //使用 SLF4J 内置的格式化器
        return MessageFormatter.arrayFormat(format, args).getMessage();
    }

    private static void setupContext(String type) {
        if(type != null && !type.isEmpty()){
            MDC.put("type", type);
        }
    }

    private static void clearContext() {
        MDC.clear();
    }
}