package org.qiuhua.server.module.skill.config;

import lombok.Getter;
import org.qiuhua.server.module.skill.trigger.TriggerType;

import java.util.Map;

/**
 * 技能触发器的静态配置。
 */
public class TriggerSkillConfig {

    /**
     * 触发器类型。
     */
    @Getter
    private final TriggerType triggerType;

    /**
     * 移除触发器后缀后的单行技能文本。
     */
    @Getter
    private final String skillLine;

    /**
     * 周期触发的间隔，单位为 tick。
     */
    @Getter
    private final int interval;

    /**
     * 根据单行技能文本创建触发器配置。
     *
     * @param skillLine 单行技能文本
     * @param triggerType 触发器类型
     */
    public TriggerSkillConfig(String skillLine, TriggerType triggerType) {
        this(skillLine, triggerType, 20);
    }

    /**
     * 根据单行技能文本创建触发器配置。
     *
     * @param skillLine 单行技能文本
     * @param triggerType 触发器类型
     * @param interval 周期触发间隔，单位为 tick
     */
    public TriggerSkillConfig(String skillLine, TriggerType triggerType, int interval) {
        this.triggerType = triggerType;
        this.skillLine = skillLine;
        this.interval = Math.max(1, interval);
    }

    /**
     * 获取字符串配置值。
     *
     * @param value 配置值
     * @return 字符串值
     */
    private static String getString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    /**
     * 将配置值转换为整数。
     *
     * @param value 配置值
     * @param defaultValue 默认值
     * @return 转换后的整数
     */
    private static int getInt(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }
}
