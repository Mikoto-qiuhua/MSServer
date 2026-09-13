package org.qiuhua.server.module.placeholder;

import java.util.Map;

import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.placeholder.IPlaceholder;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.StringUtils;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 预编译的布尔占位符配置。
 */
public class PlaceholderBoolean implements IPlaceholder<Boolean> {

    private final PlaceholderString delegate;
    private final boolean defaultValue;

    private PlaceholderBoolean(String raw, boolean defaultValue) {
        this.delegate = PlaceholderString.of(raw, String.valueOf(defaultValue));
        this.defaultValue = defaultValue;
    }

    /**
     * 预编译布尔配置。
     *
     * @param raw 原始配置
     * @param defaultValue 默认值
     * @return 预编译对象
     */
    public static PlaceholderBoolean of(String raw, boolean defaultValue) {
        return new PlaceholderBoolean(raw, defaultValue);
    }

    /**
     * 使用施法者、目标和变量求取布尔值。
     *
     * @param caster 施法者，可为空
     * @param target 当前目标，可为空
     * @param variables 变量
     * @return 求值结果
     */
    @Override
    public Boolean get(@Nullable Entity caster, @Nullable Entity target, Map<String, Object> variables) {
        String text = delegate.get(caster, target, variables);
        Boolean value = StringUtils.stringToBoolean(text);
        if (value == null) {
            MSLogger.warn("占位符布尔值无效: {}", text);
            return defaultValue;
        }
        return value;
    }

    /**
     * 使用技能元数据和当前目标求取布尔值。
     *
     * @param metadata 技能元数据
     * @param target 当前目标，可为空
     * @return 求值结果
     */
    @Override
    public Boolean get(SkillMetadata metadata, @Nullable Entity target) {
        return IPlaceholder.super.get(metadata, target);
    }

    /**
     * 判断布尔值是否为静态值。
     *
     * @return 静态文本时为 true
     */
    @Override
    public boolean isStatic() {
        return delegate.isStatic();
    }

    /**
     * 序列化为原始配置文本。
     *
     * @return 原始配置文本
     */
    @Override
    public String serialize() {
        return delegate.serialize();
    }
}
