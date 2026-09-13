package org.qiuhua.server.utils.logger;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.pattern.color.ForegroundCompositeConverterBase;

public class FullLineColorConverter extends ForegroundCompositeConverterBase<ILoggingEvent> {

    @Override
    protected String getForegroundColorCode(ILoggingEvent event) {
        Level level = event.getLevel();
        return switch (level.toInt()) {
            case Level.ERROR_INT -> "0;31";  // 红色
            case Level.WARN_INT -> "0;33";  // 黄色
            case Level.INFO_INT -> "0;37";  // 白色
            case Level.DEBUG_INT -> "0;32";  // 绿色
            default -> "0;37";  // 默认
        };
    }
}