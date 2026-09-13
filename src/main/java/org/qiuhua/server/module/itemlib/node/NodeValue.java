package org.qiuhua.server.module.itemlib.node;

import lombok.Getter;

/**
 * 节点解析结果。
 */
public class NodeValue {

    /**
     * 节点文本值。
     */
    @Getter
    private final String value;

    /**
     * 是否应写入默认节点值。
     */
    @Getter
    private final boolean cacheDefaultValue;

    /**
     * 创建节点解析结果。
     *
     * @param value 节点文本值
     * @param cacheDefaultValue 是否应写入默认节点值
     */
    public NodeValue(String value, boolean cacheDefaultValue) {
        this.value = value == null ? "" : value;
        this.cacheDefaultValue = cacheDefaultValue;
    }
}
