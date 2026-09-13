package org.qiuhua.server.base.placeholder;

import java.util.Map;

import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 预编译的占位符配置。
 *
 * @param <T> 求值结果类型
 */
public interface IPlaceholder<T> {

    /**
     * 使用施法者、目标和变量求值。
     *
     * @param caster 施法者，可为空
     * @param target 当前目标，可为空
     * @param variables 变量
     * @return 求值结果
     */
    T get(@Nullable Entity caster, @Nullable Entity target, Map<String, Object> variables);

    /**
     * 使用技能元数据和当前目标求值。
     *
     * @param metadata 技能元数据
     * @param target 当前目标，可为空
     * @return 求值结果
     */
    default T get(SkillMetadata metadata, @Nullable Entity target) {
        return get(metadata.getCaster(), target, metadata.getPlaceholderVariables());
    }

    /**
     * 判断配置是否为静态值。
     *
     * @return 静态值时为 true
     */
    boolean isStatic();

    /**
     * 判断配置是否需要运行期求值。
     *
     * @return 非静态值时为 true
     */
    default boolean isDynamic() {
        return !isStatic();
    }

    /**
     * 序列化为原始配置文本。
     *
     * @return 原始配置文本
     */
    String serialize();
}
