package org.qiuhua.server.base.skill.selector;

/**
 * 技能目标选择器。
 */
public interface ISelector {

    /**
     * 在配置字段映射完成后预编译选择器配置。
     */
    default void init() {
    }
}
