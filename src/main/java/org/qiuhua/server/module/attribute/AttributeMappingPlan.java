package org.qiuhua.server.module.attribute;

import org.qiuhua.server.module.placeholder.ParsedPlaceholder;
import org.qiuhua.server.module.placeholder.PlaceholderParser;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * 属性映射的依赖顺序；配置发生变化时重新构建。
 */
final class AttributeMappingPlan {

    private static final String CASTER_ATTRIBUTE_PREFIX = "caster.attribute.";
    private static final String TARGET_ATTRIBUTE_PREFIX = "target.attribute.";

    private final List<MappingStep> steps;

    private AttributeMappingPlan(List<MappingStep> steps) {
        this.steps = List.copyOf(steps);
    }

    List<MappingStep> steps() {
        return steps;
    }

    /**
     * 按属性 Key 和映射列表顺序检查规则，跳过形成循环的整条映射，再进行拓扑排序。
     * 同一目标的映射集中执行，保证下游读取前所有上游加成都已合并。
     */
    static AttributeMappingPlan create(Map<String, AttributeDataConfig> configs) {
        List<String> attributeKeys = configs.keySet().stream().sorted().toList();
        Map<String, Set<String>> outgoing = new HashMap<>();
        Map<String, Integer> incomingCounts = new HashMap<>();
        Map<String, List<MappingRule>> rulesByTarget = new HashMap<>();
        for (String attributeKey : attributeKeys) {
            outgoing.put(attributeKey, new LinkedHashSet<>());
            incomingCounts.put(attributeKey, 0);
            rulesByTarget.put(attributeKey, new ArrayList<>());
        }

        for (String sourceKey : attributeKeys) {
            AttributeDataConfig sourceConfig = configs.get(sourceKey);
            for (MappingData mappingData : sourceConfig.getMappingDataList()) {
                AttributeDataConfig targetConfig = AttributeManager.getAttributeDataConfig(mappingData.getAttributeName());
                if (targetConfig == null || !configs.containsKey(targetConfig.getAttributeKey())) {
                    continue;
                }
                String targetKey = targetConfig.getAttributeKey();
                Set<String> dependencies = dependencies(sourceKey, mappingData, configs);
                String cycleDependency = null;
                for (String dependency : dependencies) {
                    if (hasPath(targetKey, dependency, outgoing)) {
                        cycleDependency = dependency;
                        break;
                    }
                }
                if (cycleDependency != null) {
                    String suffix = mappingData.getReadPattern() == ReadPattern.PERCENT ? "%" : "";
                    MSLogger.warn("属性配置 attribute/attributes.yml 中 {}.mapping 的 {}:{}{} 形成循环依赖（属性 {}），已忽略该映射",
                            sourceKey, mappingData.getAttributeName(), mappingData.getValue(), suffix, cycleDependency);
                    continue;
                }
                for (String dependency : dependencies) {
                    if (outgoing.get(dependency).add(targetKey)) {
                        incomingCounts.put(targetKey, incomingCounts.get(targetKey) + 1);
                    }
                }
                rulesByTarget.get(targetKey).add(new MappingRule(sourceKey, mappingData));
            }
        }

        PriorityQueue<String> ready = new PriorityQueue<>();
        for (String attributeKey : attributeKeys) {
            if (incomingCounts.get(attributeKey) == 0) {
                ready.add(attributeKey);
            }
        }
        List<MappingStep> steps = new ArrayList<>();
        while (!ready.isEmpty()) {
            String attributeKey = ready.remove();
            steps.add(new MappingStep(attributeKey, List.copyOf(rulesByTarget.get(attributeKey))));
            for (String targetKey : outgoing.get(attributeKey)) {
                int remaining = incomingCounts.get(targetKey) - 1;
                incomingCounts.put(targetKey, remaining);
                if (remaining == 0) {
                    ready.add(targetKey);
                }
            }
        }
        if (steps.size() != attributeKeys.size()) {
            throw new IllegalStateException("属性映射依赖排序失败");
        }
        return new AttributeMappingPlan(steps);
    }

    private static Set<String> dependencies(String sourceKey, MappingData mappingData,
                                            Map<String, AttributeDataConfig> configs) {
        Set<String> dependencies = new LinkedHashSet<>();
        dependencies.add(sourceKey);
        for (ParsedPlaceholder placeholder : PlaceholderParser.extractPlaceholders(mappingData.getValue())) {
            String path = placeholder.path();
            String attributeKey;
            if (path.startsWith(CASTER_ATTRIBUTE_PREFIX)) {
                attributeKey = path.substring(CASTER_ATTRIBUTE_PREFIX.length());
            } else if (path.startsWith(TARGET_ATTRIBUTE_PREFIX)) {
                attributeKey = path.substring(TARGET_ATTRIBUTE_PREFIX.length());
            } else {
                continue;
            }
            if (configs.containsKey(attributeKey)) {
                dependencies.add(attributeKey);
            }
        }
        return dependencies;
    }

    private static boolean hasPath(String start, String target, Map<String, Set<String>> outgoing) {
        Set<String> visited = new HashSet<>();
        Deque<String> pending = new ArrayDeque<>();
        pending.add(start);
        while (!pending.isEmpty()) {
            String current = pending.removeFirst();
            if (current.equals(target)) {
                return true;
            }
            if (visited.add(current)) {
                pending.addAll(outgoing.get(current));
            }
        }
        return false;
    }

    record MappingRule(String sourceKey, MappingData mappingData) {
    }

    record MappingStep(String attributeKey, List<MappingRule> rules) {
    }
}
