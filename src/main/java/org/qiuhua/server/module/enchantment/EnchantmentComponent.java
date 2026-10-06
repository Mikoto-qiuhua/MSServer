package org.qiuhua.server.module.enchantment;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.Getter;

/**
 * 物品定义中的已编译附魔组件。
 */
public class EnchantmentComponent {

    /** 附魔模板列表，保留配置顺序及重复项。 */
    @Getter
    private final List<Entry> enchantments;

    /**
     * 编译 {@code enchantment} 列表。
     *
     * @param values 附魔 ID 与等级模板，格式为 {@code 附魔ID::等级}
     */
    public EnchantmentComponent(List<String> values) {
        List<Entry> entries = new ArrayList<>();
        if (values != null) {
            for (int index = 0; index < values.size(); index++) {
                String value = values.get(index);
                if (value == null) {
                    throw new IllegalArgumentException("enchantment[" + (index + 1) + "] 不能为空");
                }
                int separator = findSeparator(value, 0);
                if (separator < 0 || findSeparator(value, separator + 2) >= 0) {
                    throw new IllegalArgumentException("enchantment[" + (index + 1)
                            + "] 格式无效，预期为 附魔ID::等级");
                }
                String enchantmentId = value.substring(0, separator).trim();
                String level = value.substring(separator + 2).trim();
                if (enchantmentId.isEmpty()) {
                    throw new IllegalArgumentException("enchantment[" + (index + 1) + "] 附魔 ID 不能为空");
                }
                if (level.isEmpty()) {
                    throw new IllegalArgumentException("enchantment[" + (index + 1) + "] 附魔等级不能为空");
                }
                entries.add(new Entry(enchantmentId, level, UUID.randomUUID().toString()));
            }
        }
        this.enchantments = List.copyOf(entries);
    }

    private static int findSeparator(String value, int startIndex) {
        int nodeDepth = 0;
        for (int index = startIndex; index < value.length() - 1; index++) {
            char current = value.charAt(index);
            if (current == '\\' && index + 1 < value.length()
                    && (value.charAt(index + 1) == '<' || value.charAt(index + 1) == '>')) {
                index++;
                continue;
            }
            if (current == '<') {
                nodeDepth++;
            } else if (current == '>' && nodeDepth > 0) {
                nodeDepth--;
            } else if (nodeDepth == 0 && current == ':' && value.charAt(index + 1) == ':') {
                return index;
            }
        }
        return -1;
    }

    /** 单条附魔配置。 */
    @Getter
    public static class Entry {

        private final String enchantmentId;
        private final String level;
        private final String uuid;

        private Entry(String enchantmentId, String level, String uuid) {
            this.enchantmentId = enchantmentId;
            this.level = level;
            this.uuid = uuid;
        }

        /**
         * 检查 ID 或等级是否引用物品库节点。
         *
         * @return 是否包含节点引用
         */
        public boolean hasNodeReference() {
            return containsNodeReference(enchantmentId) || containsNodeReference(level);
        }

        /**
         * 检查附魔 ID 是否引用物品库节点。
         *
         * @return 是否包含节点引用
         */
        public boolean hasDynamicEnchantmentId() {
            return containsNodeReference(enchantmentId);
        }

        private boolean containsNodeReference(String value) {
            for (int index = 0; index < value.length(); index++) {
                char current = value.charAt(index);
                if (current == '\\' && index + 1 < value.length()
                        && (value.charAt(index + 1) == '<' || value.charAt(index + 1) == '>')) {
                    index++;
                    continue;
                }
                if (current == '<') {
                    int closingIndex = value.indexOf('>', index + 1);
                    if (closingIndex > index + 1) {
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
