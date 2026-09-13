package org.qiuhua.server.module.skill;

import java.util.List;
import java.util.Map;

import lombok.Getter;

/**
 * 技能物品组件数据。
 */
public class SkillData {

    /** 技能数据结构版本。 */
    @Getter
    private final int schemaVersion;

    /** 技能标识。 */
    @Getter
    private final String skillId;

    /** 已解析的技能元数据。 */
    @Getter
    private final Map<String, Object> meta;

    /** 已解析的技能描述。 */
    @Getter
    private final List<String> description;

    /**
     * 创建技能物品组件数据。
     *
     * @param schemaVersion 数据结构版本
     * @param skillId 技能标识
     * @param meta 已解析的技能元数据
     * @param description 已解析的技能描述
     */
    public SkillData(int schemaVersion, String skillId, Map<String, Object> meta, List<String> description) {
        this.schemaVersion = schemaVersion;
        this.skillId = skillId;
        this.meta = Map.copyOf(meta == null ? Map.of() : meta);
        this.description = List.copyOf(description == null ? List.of() : description);
    }
}
