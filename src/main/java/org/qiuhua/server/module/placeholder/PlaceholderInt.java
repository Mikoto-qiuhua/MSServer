package org.qiuhua.server.module.placeholder;

import java.util.Map;

import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.placeholder.IPlaceholder;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 预编译的整数占位符配置。
 */
public class PlaceholderInt implements IPlaceholder<Integer> {

    private final PlaceholderDouble delegate;

    private PlaceholderInt(String raw, int defaultValue) {
        this.delegate = PlaceholderDouble.of(raw, defaultValue);
    }

    /**
     * 预编译整数配置。
     *
     * @param raw 原始配置
     * @param defaultValue 默认值
     * @return 预编译对象
     */
    public static PlaceholderInt of(String raw, int defaultValue) {
        return new PlaceholderInt(raw, defaultValue);
    }

    /**
     * 使用施法者、目标和变量求取整数。
     *
     * @param caster 施法者，可为空
     * @param target 当前目标，可为空
     * @param variables 变量
     * @return 求值结果
     */
    @Override
    public Integer get(@Nullable Entity caster, @Nullable Entity target, Map<String, Object> variables) {
        return delegate.get(caster, target, variables).intValue();
    }

    /**
     * 使用技能元数据和当前目标求取整数。
     *
     * @param metadata 技能元数据
     * @param target 当前目标，可为空
     * @return 求值结果
     */
    @Override
    public Integer get(SkillMetadata metadata, @Nullable Entity target) {
        return IPlaceholder.super.get(metadata, target);
    }

    /**
     * 判断整数是否为静态值。
     *
     * @return 静态数值时为 true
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
