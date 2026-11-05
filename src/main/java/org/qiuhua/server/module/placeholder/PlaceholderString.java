package org.qiuhua.server.module.placeholder;

import java.util.Map;

import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.placeholder.IPlaceholder;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 预编译的字符串占位符配置。
 */
public class PlaceholderString implements IPlaceholder<String> {

    private final String raw;
    private final String defaultValue;
    private final boolean staticValue;

    private PlaceholderString(String raw, String defaultValue) {
        this.raw = raw;
        this.defaultValue = defaultValue;
        this.staticValue = raw == null
                || ((!raw.contains("<") || !raw.contains(">"))
                && (!raw.contains("{") || !raw.contains("}")));
    }

    /**
     * 预编译字符串配置。
     *
     * @param raw 原始配置
     * @param defaultValue 默认值
     * @return 预编译对象
     */
    public static PlaceholderString of(String raw, String defaultValue) {
        return new PlaceholderString(raw, defaultValue);
    }

    /**
     * 使用施法者、目标和变量解析文本。
     *
     * @param caster 施法者，可为空
     * @param target 当前目标，可为空
     * @param variables 变量
     * @return 解析后的文本
     */
    @Override
    public String get(@Nullable Entity caster, @Nullable Entity target, Map<String, Object> variables) {
        if (raw == null) {
            return defaultValue;
        }
        return staticValue ? raw : PlaceholderManager.parse(caster, target, variables, raw);
    }

    /**
     * 使用技能元数据和当前目标解析文本。
     *
     * @param metadata 技能元数据
     * @param target 当前目标，可为空
     * @return 解析后的文本
     */
    @Override
    public String get(SkillMetadata metadata, @Nullable Entity target) {
        return IPlaceholder.super.get(metadata, target);
    }

    /**
     * 判断文本是否为静态值。
     *
     * @return 不同时包含尖括号两种字符，且不同时包含花括号两种字符时为 true
     */
    @Override
    public boolean isStatic() {
        return staticValue;
    }

    /**
     * 序列化为原始配置文本。
     *
     * @return 原始配置文本
     */
    @Override
    public String serialize() {
        return raw;
    }
}
