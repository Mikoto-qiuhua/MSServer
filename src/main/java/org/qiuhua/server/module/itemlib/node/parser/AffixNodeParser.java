package org.qiuhua.server.module.itemlib.node.parser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 结构化词条生成节点。
 *
 * <p>词条池和词条定义使用 data 全局节点保存，生成结果以普通节点默认值持久化。</p>
 */
public final class AffixNodeParser implements NodeParser {

    @Override
    public NodeValue parse(NodeDefinition definition, ItemDefinition itemDefinition, String argument,
                           NodeResolutionContext context, NodeEngine engine) {
        String profileId = resolveString(definition.getValues().get("profile"), itemDefinition, context, engine);
        String quality = resolveString(definition.getValues().get("quality"), itemDefinition, context, engine);
        if (profileId.isEmpty() || quality.isEmpty()) {
            throw new IllegalArgumentException("affix 节点需要 profile 和 quality");
        }
        Object profileObject = engine.resolveStructuredValue(profileId, itemDefinition, context);
        if (!(profileObject instanceof Map<?, ?> profile)) {
            throw new IllegalArgumentException("词条池 " + profileId + " 不存在或不是 data 节点");
        }
        Map<String, Object> profileValues = stringMap(profile);
        Object candidatesObject = profileValues.get("candidates");
        int amount = resolveAmount(definition.getValues().get("count"), quality, itemDefinition, context, engine);
        boolean allowDuplicate = booleanValue(profileValues.get("allow_duplicate_attributes"));
        List<String> candidates = selectCandidates(candidatesObject, amount, allowDuplicate,
                itemDefinition, context, engine);
        List<String> selected = selectUnique(candidates, amount, allowDuplicate, itemDefinition, context, engine);
        if (booleanValue(definition.getValues().get("shuffle"))) {
            Collections.shuffle(selected, new java.util.Random(context.getRandom().nextLong()));
        }

        String id = definition.getId();
        context.getDefaultValues().keySet().removeIf(key -> key.startsWith(id + ".affix."));
        context.getDefaultValues().put(id + ".quality", quality);
        context.getDefaultValues().put(id + ".length", String.valueOf(selected.size()));
        for (int index = 0; index < selected.size(); index++) {
            writeAffix(id, index, selected.get(index), quality, itemDefinition, context, engine);
        }
        return new NodeValue(String.join(",", selected), true);
    }

    private List<String> selectCandidates(Object candidatesObject, int amount, boolean allowDuplicate,
                                          ItemDefinition itemDefinition,
                                          NodeResolutionContext context,
                                          NodeEngine engine) {
        if (!(candidatesObject instanceof Map<?, ?> candidateMap)) {
            throw new IllegalArgumentException("词条池 candidates 必须是包含 values 的映射");
        }
        Map<String, Object> candidates = stringMap(candidateMap);
        Object rawValues = candidates.get("values");
        if (!(rawValues instanceof List<?> list) || list.isEmpty()) {
            throw new IllegalArgumentException("词条池 candidates.values 不能为空");
        }
        List<WeightedSelectionUtils.Entry> entries = new ArrayList<>();
        // 候选结果直接保存词条 ID，仅权重部分参与普通节点解析。
        for (WeightedSelectionUtils.Entry entry : WeightedSelectionUtils.parse(list, itemDefinition, context, engine)) {
            String result = entry.value().trim();
            if (result.isEmpty()) {
                throw new IllegalArgumentException("词条池候选 ID 不能为空");
            }
            entries.add(new WeightedSelectionUtils.Entry(entry.weight(), result));
        }
        if (allowDuplicate) {
            List<String> selected = new ArrayList<>();
            // 允许重复时每次从完整池中抽取，同一词条 ID 可以再次出现并独立生成数值。
            for (int index = 0; index < amount; index++) {
                selected.add(WeightedSelectionUtils.select(entries, 1, context).getFirst().value());
            }
            return selected;
        }
        return WeightedSelectionUtils.select(entries, Integer.MAX_VALUE, context).stream()
                .map(WeightedSelectionUtils.Entry::value).toList();
    }

    private List<String> selectUnique(List<String> candidates, int amount, boolean allowDuplicate,
                                     ItemDefinition itemDefinition, NodeResolutionContext context,
                                     NodeEngine engine) {
        if (amount < 0) {
            throw new IllegalArgumentException("affix 节点 count 不能为负");
        }
        List<String> selected = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        // 仅按词条 ID 判断重复；不同 ID 的 format 即使相同，也作为不同词条补选。
        for (String candidate : candidates) {
            if (selected.size() >= amount) {
                break;
            }
            if (!allowDuplicate && !ids.add(candidate)) {
                continue;
            }
            Object definition = engine.resolveStructuredValue(candidate, itemDefinition, context);
            if (!(definition instanceof Map<?, ?>)) {
                throw new IllegalArgumentException("词条 " + candidate + " 不存在或不是 data 节点");
            }
            selected.add(candidate);
        }
        return selected;
    }

    private void writeAffix(String nodeId, int index, String affixId, String quality,
                            ItemDefinition itemDefinition, NodeResolutionContext context, NodeEngine engine) {
        Object object = engine.resolveStructuredValue(affixId, itemDefinition, context);
        if (!(object instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("词条 " + affixId + " 不存在");
        }
        Map<String, Object> values = stringMap(map);
        String format = String.valueOf(values.getOrDefault("format", ""));
        if (format.isBlank()) {
            throw new IllegalArgumentException("词条 " + affixId + " 的 format 不能为空，品质 " + quality);
        }
        Map<String, Object> ranges = stringMap(values.get("value"));
        Map<String, Object> range = stringMap(ranges.get(quality));
        double min = number(range.get("min"), itemDefinition, context, engine);
        double max = number(range.get("max"), itemDefinition, context, engine);
        int fixed = (int) number(range.getOrDefault("fixed", 0), itemDefinition, context, engine);
        if (!Double.isFinite(min) || !Double.isFinite(max) || min > max || fixed < 0 || fixed > 12) {
            throw new IllegalArgumentException("词条 " + affixId + " 的数值范围无效");
        }
        double value = min == max ? min : min + context.getRandom().nextDouble() * (max - min);
        String valueText = BigDecimal.valueOf(value).setScale(fixed, RoundingMode.HALF_UP).toPlainString();
        Map<String, Object> prefixes = stringMap(values.get("prefix"));
        String prefix = String.valueOf(prefixes.getOrDefault(quality, ""));
        context.getDefaultValues().put(nodeId + ".affix." + index + ".id", affixId);
        // 词条完整结果由配置模板提供，只替换数值占位符，不拼接属性名称和分隔符。
        context.getDefaultValues().put(nodeId + ".affix." + index, format.replace("{value}", valueText));
        context.getDefaultValues().put(nodeId + ".affix." + index + ".format", format);
        context.getDefaultValues().put(nodeId + ".affix." + index + ".value", valueText);
        context.getDefaultValues().put(nodeId + ".affix." + index + ".prefix", prefix);
    }

    private int resolveAmount(Object raw, String quality, ItemDefinition itemDefinition,
                              NodeResolutionContext context, NodeEngine engine) {
        if (raw == null || "quality".equalsIgnoreCase(String.valueOf(raw))) {
            Object qualityObject = engine.resolveStructuredValue("quality." + quality, itemDefinition, context);
            if (!(qualityObject instanceof Map<?, ?> map)) {
                throw new IllegalArgumentException("品质 " + quality + " 不存在");
            }
            return (int) number(stringMap(map).get("default_affix_count"), itemDefinition, context, engine);
        }
        return (int) number(raw, itemDefinition, context, engine);
    }

    private double number(Object raw, ItemDefinition itemDefinition, NodeResolutionContext context, NodeEngine engine) {
        String value = resolveString(raw, itemDefinition, context, engine);
        return Double.parseDouble(value);
    }

    private String resolveString(Object raw, ItemDefinition itemDefinition, NodeResolutionContext context,
                                 NodeEngine engine) {
        return raw == null ? "" : engine.resolveText(String.valueOf(raw), itemDefinition, context).trim();
    }

    private boolean booleanValue(Object raw) {
        return raw != null && Boolean.parseBoolean(String.valueOf(raw));
    }

    private Map<String, Object> stringMap(Object raw) {
        if (!(raw instanceof Map<?, ?> map)) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        map.forEach((key, value) -> result.put(String.valueOf(key), value));
        return result;
    }
}
