package org.qiuhua.server.module.skill;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

/**
 * 物品定义中的已编译技能组件。
 */
public class SkillComponent {

    /** 技能标识。 */
    @Getter
    private final String skillId;

    /** 技能元数据模板。 */
    @Getter
    private final Map<String, Object> meta;

    /** 技能描述模板。 */
    @Getter
    private final List<String> description;

    /**
     * 编译技能组件配置。
     *
     * @param config 技能组件配置
     */
    public SkillComponent(ConfigurationSection config) {
        this.skillId = config.getString("skillId", "");
        if (skillId.isEmpty()) {
            throw new IllegalArgumentException("技能组件缺少 skillId");
        }
        this.meta = compileMeta(config.getConfigurationSection("meta"));
        this.description = List.copyOf(config.getStringList("description"));
    }

    private Map<String, Object> compileMeta(ConfigurationSection section) {
        if (section == null) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>(section.toMap());
        return Map.copyOf(result);
    }
}
