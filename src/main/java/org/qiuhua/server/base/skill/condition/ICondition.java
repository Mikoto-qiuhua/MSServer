package org.qiuhua.server.base.skill.condition;

/**
 * 技能条件公共接口。
 * <p>
 * 具体条件必须实现 {@link IEntityCondition} 或 {@link IPosCondition}，也可以同时实现两者。
 * </p>
 */
public interface ICondition {
    /**
     * 在配置字段映射完成后预编译条件配置。
     */
    default void init() {
    }
}
