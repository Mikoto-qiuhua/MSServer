package org.qiuhua.server.module.relic;

import java.util.List;

import lombok.Getter;

/**
 * 遗物物品组件数据。
 * <p>写入物品 NBT 的运行时数据，作用对标技能的 {@code SkillData}：
 * 保存文档上的遗物效果条目列表。空列表即"空组件"，可由其他模块（附魔等）写入新效果。</p>
 */
public class RelicEffectData {

    /** 数据结构版本。 */
    @Getter
    private final int schemaVersion;

    /** 效果条目列表。 */
    @Getter
    private final List<RelicEffectEntry> entries;

    /**
     * 创建遗物物品组件数据。
     *
     * @param schemaVersion 数据结构版本
     * @param entries 效果条目列表
     */
    public RelicEffectData(int schemaVersion, List<RelicEffectEntry> entries) {
        this.schemaVersion = schemaVersion;
        this.entries = List.copyOf(entries == null ? List.of() : entries);
    }
}