package org.qiuhua.server.module.relic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

/**
 * 物品定义中已编译的遗物组件。
 * <p>解析物品配置中的 {@code relic.effects}（允许重复 id 的列表），
 * 空列表代表"空组件"，供其他模块向其中写入新效果。</p>
 */
public class RelicComponent {

    /** 效果条目模板。 */
    @Getter
    private final List<RelicEffectEntry> entries;

    /**
     * 编译遗物组件配置。
     *
     * @param config 遗物组件配置
     */
    public RelicComponent(ConfigurationSection config) {
        List<RelicEffectEntry> entries = new ArrayList<>();
        for (Map<?, ?> raw : config.getMapList("effects")) {
            Object rawId = raw.get("id");
            if (!(rawId instanceof String id) || id.isEmpty()) {
                continue;
            }
            entries.add(new RelicEffectEntry(id, toStringList(raw.get("description"))));
        }
        this.entries = List.copyOf(entries);
    }

    private static List<String> toStringList(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (Object element : list) {
            if (element != null) {
                result.add(String.valueOf(element));
            }
        }
        return List.copyOf(result);
    }
}