package org.qiuhua.server.module.itemlib;


import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 物品定义变更后的实例刷新策略（五种刷新模式）。
 */
public enum ItemUpdatePolicy {

    /**
     * 模式1：仅刷新展示内容并同步基础物品属性，组件实例数据不写回。
     */
    DISPLAY_ONLY("displayOnly"),

    /**
     * 模式2：保留内部与外部数据，按最新配置刷新全部内容，同步配置新增、修改、删除（默认模式）。
     */
    PRESERVE_DATA("preserveData"),

    /**
     * 模式3：清空全部外部数据，恢复到内部数据状态。
     */
    RESET_EXTERNAL("resetExternal"),

    /**
     * 模式4：完全重新构建。
     */
    REBUILD("rebuild"),

    /**
     * 模式5：不进行自动刷新，仅允许业务代码显式调用刷新接口。
     */
    NONE("none"),;

    private final String name;

    ItemUpdatePolicy(@NotNull String name) {
        this.name = name;
    }

    /**
     * 解析刷新模式名。
     *
     * <p>旧值 cosmetic、rebuildPreserveData、manual 不兼容新体系，解析为默认
     * {@link #PRESERVE_DATA} 并记录警告；none 与新模式5同名且语义一致，直接解析为
     * {@link #NONE}。</p>
     *
     * @param name 配置值
     * @return 刷新模式，输入为空时返回 null
     */
    @Nullable
    public static ItemUpdatePolicy parse(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        for (ItemUpdatePolicy type : values()) {
            if (type.name.equalsIgnoreCase(name) || type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        MSLogger.warn("未知的物品更新类型 {}", name);
        return PRESERVE_DATA;
    }

}
