package org.qiuhua.server.module.itemlib.node.parser;

import java.util.ArrayList;
import java.util.List;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;

final class WeightedSelectionUtils {

    private WeightedSelectionUtils() {
    }

    static List<Entry> parse(List<?> values, ItemDefinition itemDefinition, NodeResolutionContext context,
                             NodeEngine engine) {
        List<Entry> entries = new ArrayList<>();
        for (Object rawValue : values) {
            String value = String.valueOf(rawValue);
            int separator = value.indexOf("::");
            if (separator <= 0) {
                throw new IllegalArgumentException("加权节点值格式无效");
            }
            double weight = Double.parseDouble(engine.resolveText(value.substring(0, separator).trim(), itemDefinition,
                    context));
            if (!Double.isFinite(weight) || weight < 0) {
                throw new IllegalArgumentException("加权节点权重不能为负");
            }
            entries.add(new Entry(weight, value.substring(separator + 2)));
        }
        if (entries.isEmpty() || entries.stream().mapToDouble(Entry::weight).sum() <= 0) {
            throw new IllegalArgumentException("加权节点总权重必须大于 0");
        }
        return entries;
    }

    static List<Entry> select(List<Entry> entries, int amount, NodeResolutionContext context) {
        if (amount < 0) {
            throw new IllegalArgumentException("加权节点 amount 不能为负");
        }
        List<Entry> remaining = new ArrayList<>(entries);
        List<Entry> selected = new ArrayList<>();
        for (int index = 0; index < amount && !remaining.isEmpty(); index++) {
            double totalWeight = remaining.stream().mapToDouble(Entry::weight).sum();
            if (totalWeight <= 0) {
                break;
            }
            double target = context.getRandom().nextDouble(totalWeight);
            double accumulated = 0;
            for (int entryIndex = 0; entryIndex < remaining.size(); entryIndex++) {
                Entry entry = remaining.get(entryIndex);
                accumulated += entry.weight();
                if (target < accumulated) {
                    selected.add(entry);
                    remaining.remove(entryIndex);
                    break;
                }
            }
        }
        return selected;
    }

    record Entry(double weight, String value) {
    }
}
