package org.qiuhua.server.module.relic;

import java.util.List;

import lombok.Getter;

/**
 * 单条遗物效果条目。
 * <p>对应物品组件中一个效果实例，允许同一效果 id 重复出现（逐条渲染），
 * 运行时按 id 聚合并传层数。</p>
 */
public class RelicEffectEntry {

    /** 遗物效果 ID。 */
    @Getter
    private final String id;

    /** 单条效果的工具提示描述。 */
    @Getter
    private final List<String> description;

    /**
     * 创建一条遗物效果条目。
     *
     * @param id 遗物效果 ID
     * @param description 工具提示描述
     */
    public RelicEffectEntry(String id, List<String> description) {
        this.id = id;
        this.description = List.copyOf(description == null ? List.of() : description);
    }
}