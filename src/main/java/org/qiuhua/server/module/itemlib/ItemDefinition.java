package org.qiuhua.server.module.itemlib;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.enchantment.EnchantmentComponent;
import org.qiuhua.server.module.furniture.FurnitureComponent;
import org.qiuhua.server.module.skill.SkillComponent;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

/**
 * 已编译的物品定义。
 */
public class ItemDefinition {

    /**
     * 物品 ID。
     */
    @Getter
    private final String id;

    /**
     * 规范化定义哈希。
     */
    @Getter
    private final String definitionHash;

    /**
     * 物品 UI 分组。
     */
    @Getter
    private final String uiGroup;

    /**
     * 弃用物品重定向目标 ID。
     */
    @Getter
    private final String deprecated;

    /**
     * 物品更新策略。
     */
    @Getter
    private final ItemUpdatePolicy updatePolicy;

    /**
     * 最大堆叠数量。
     */
    @Getter
    private final int maxStackSize;

    /**
     * 是否记录物品创建时间。
     */
    @Getter
    private final boolean recordCreatedAt;

    /**
     * 原版物品材质。
     */
    @Getter
    private final String material;

    /**
     * 物品名称模板。
     */
    @Getter
    private final String name;

    /**
     * 物品 Lore 模板。
     */
    @Getter
    private final List<String> lore;

    /**
     * 属性模板。
     */
    @Getter
    private final List<String> attributes;

    /**
     * 属性 Lore 格式化模式。
     *
     * <p>未配置时由渲染层使用默认 {@code "{name}: {value}"}。</p>
     */
    @Getter
    private final @Nullable String attributeFormat;

    /**
     * 属性 Lore 数值保留的小数位数。
     */
    @Getter
    private final int attributeFixed;

    /**
     * 是否隐藏物品提示。
     */
    @Getter
    private final boolean hideTooltip;

    /**
     * 自定义 NBT 配置。
     */
    @Getter
    private final Map<String, Object> nbt;

    /**
     * 可选家具组件。
     */
    @Getter
    private final FurnitureComponent furniture;

    /**
     * 可选技能组件。
     */
    @Getter
    private final SkillComponent skill;

    /**
     * 可选附魔组件。
     */
    @Getter
    private final EnchantmentComponent enchantment;

    /**
     * 物品私有节点定义。
     */
    @Getter
    private final Map<String, NodeDefinition> sections;

    /**
     * 全局节点导入列表：只有以 .yml 结尾的引用才是配置文件名，其余一律为单个节点标识。
     */
    @Getter
    private final List<String> globalSections;

    /**
     * 是否需要在创建时解析节点。
     */
    @Getter
    private final boolean requiresNodeResolution;

    /**
     * 编译后生成的默认物品。
     */
    @Getter
    @Setter
    private ItemStack defaultItemStack;

    public ItemDefinition(String id, ConfigurationSection config){
        this.id = id;
        this.definitionHash = calculateHash(config);
        this.uiGroup = config.getString("ui_group", "默认");
        this.deprecated = config.getString("deprecated", null);
        this.updatePolicy = Objects.requireNonNullElse(ItemUpdatePolicy.parse(config.getString("update")), ItemUpdatePolicy.PRESERVE_DATA);
        this.maxStackSize = config.getInt("max_stack_size", 99);
        if (maxStackSize < 1 || maxStackSize > 99) {
            throw new IllegalArgumentException("最大堆叠数量必须在 1 至 99 之间");
        }
        ConfigurationSection sections = config.getConfigurationSection("sections");
        if (sections != null && (sections.contains("attributes") || sections.getKeys(false).stream()
                .anyMatch(key -> "skill".equals(key) || key.startsWith("skill.")))) {
            throw new IllegalArgumentException("sections 不允许定义保留节点 attributes 或 skill.*");
        }
        Map<String, NodeDefinition> nodeDefinitions = compileNodes(sections);
        List<String> globalSections = config.getStringList("global_sections");
        this.requiresNodeResolution = requiresNodeResolution(config, nodeDefinitions, globalSections);
        this.material = config.getString("material", "AIR");
        this.name = config.getString("name", "");
        this.lore =  config.getStringList("lore");
        ConfigurationSection attributeSection = config.getConfigurationSection("attribute");
        if (attributeSection != null) {
            this.attributes = attributeSection.getStringList("list");
            String format = attributeSection.getString("format", "");
            this.attributeFormat = format.isEmpty() ? null : format;
            this.attributeFixed = attributeSection.getInt("fixed", 2);
        } else {
            // 兼容旧的顶层 attributes 写法
            this.attributes = config.getStringList("attributes");
            this.attributeFormat = null;
            this.attributeFixed = 2;
        }
        if (attributeFixed < 0 || attributeFixed > 12) {
            throw new IllegalArgumentException("属性展示小数位数必须在 0 至 12 之间");
        }
        this.hideTooltip = config.getBoolean("hide_tooltip", false);
        this.nbt = copySections(config.getConfigurationSection("nbt"));
        ConfigurationSection furniture = config.getConfigurationSection("furniture");
        this.furniture = furniture == null ? null : new FurnitureComponent(id, furniture);
        ConfigurationSection skill = config.getConfigurationSection("skill");
        this.skill = skill == null ? null : new SkillComponent(skill);
        this.enchantment = config.contains("enchantment")
                ? new EnchantmentComponent(config.getStringList("enchantment")) : null;
        this.sections = compileNodes(sections);
        this.globalSections = config.getStringList("global_sections");
        this.recordCreatedAt = config.getBoolean("record_created_at", false);


    }

    /**
     * 使用已编译数据创建物品定义。
     *
     * @param id 物品 ID
     * @param definitionHash 定义哈希
     * @param uiGroup 物品 UI 分组
     * @param deprecated 弃用物品重定向目标 ID
     * @param updatePolicy 物品更新策略
     * @param maxStackSize 最大堆叠数量
     * @param recordCreatedAt 是否记录物品创建时间
     * @param material 原版物品材质
     * @param name 物品名称模板
     * @param lore 物品 Lore 模板
     * @param attributes 属性模板
     * @param attributeFormat 属性 Lore 格式化模式，null 时使用默认
     * @param hideTooltip 是否隐藏物品提示
     * @param nbt 自定义 NBT 配置
     * @param sections 物品私有节点定义
     * @param globalSections 全局节点导入列表（节点标识或 .yml 配置文件名）
     * @param requiresNodeResolution 是否需要在创建时解析节点
     */
    public ItemDefinition(String id, String definitionHash, String uiGroup, String deprecated,
                          ItemUpdatePolicy updatePolicy, int maxStackSize, boolean recordCreatedAt, String material,
                          String name, List<String> lore, List<String> attributes, @Nullable String attributeFormat,
                          boolean hideTooltip,
                          Map<String, Object> nbt, Map<String, NodeDefinition> sections, List<String> globalSections,
                          boolean requiresNodeResolution) {
        this.id = id;
        this.definitionHash = definitionHash;
        this.uiGroup = uiGroup;
        this.deprecated = deprecated;
        this.updatePolicy = updatePolicy;
        this.maxStackSize = maxStackSize;
        this.recordCreatedAt = recordCreatedAt;
        this.material = material;
        this.name = name;
        this.lore = List.copyOf(lore);
        this.attributes = List.copyOf(attributes);
        this.attributeFormat = attributeFormat;
        this.attributeFixed = 2;
        this.hideTooltip = hideTooltip;
        this.nbt = Map.copyOf(nbt);
        this.furniture = null;
        this.skill = null;
        this.enchantment = null;
        this.sections = Map.copyOf(sections);
        this.globalSections = List.copyOf(globalSections);
        this.requiresNodeResolution = requiresNodeResolution;
    }

    /**
     * 读取属性模板列表。
     *
     * <p>优先读取新的 {@code attribute.list} 结构，未配置时回退旧的顶层 {@code attributes} 写法。</p>
     *
     * @param config 物品配置节
     * @return 属性模板列表
     */
    private List<String> getAttributeTemplates(ConfigurationSection config) {
        ConfigurationSection attributeSection = config.getConfigurationSection("attribute");
        if (attributeSection != null) {
            return attributeSection.getStringList("list");
        }
        return config.getStringList("attributes");
    }

    private String calculateHash(ConfigurationSection configuration) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] digest = messageDigest.digest(normalizeSection(configuration).getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                result.append(String.format("%02x", value));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }

    private String normalizeSection(ConfigurationSection section) {
        List<String> keys = new ArrayList<>(section.getKeys(false));
        keys.remove("inherit");
        keys.sort(String::compareTo);
        StringBuilder result = new StringBuilder("{");
        for (String key : keys) {
            result.append(escape(key)).append(':').append(normalizeValue(section.get(key))).append(';');
        }
        return result.append('}').toString();
    }

    private String normalizeValue(Object value) {
        switch (value) {
            case null -> {
                return "null";
            }
            case ConfigurationSection section -> {
                return normalizeSection(section);
            }
            case Map<?, ?> map -> {
                return normalizeMap(map);
            }
            case List<?> list -> {
                StringBuilder result = new StringBuilder("[");
                for (Object element : list) {
                    result.append(normalizeValue(element)).append(';');
                }
                return result.append(']').toString();
            }
            default -> {
            }
        }
        return value.getClass().getName() + ':' + escape(String.valueOf(value));
    }

    private String normalizeMap(Map<?, ?> map) {
        List<Map.Entry<?, ?>> entries = new ArrayList<>(map.entrySet());
        entries.sort(Comparator.comparing(entry -> String.valueOf(entry.getKey())));
        StringBuilder result = new StringBuilder("{");
        for (Map.Entry<?, ?> entry : entries) {
            result.append(escape(String.valueOf(entry.getKey()))).append(':')
                    .append(normalizeValue(entry.getValue())).append(';');
        }
        return result.append('}').toString();
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace(";", "\\;").replace(":", "\\:")
                .replace("{", "\\{").replace("}", "\\}").replace("[", "\\[").replace("]", "\\]");
    }

    private boolean requiresNodeResolution(ConfigurationSection configuration, Map<String, NodeDefinition> sections,
                                           List<String> globalSections) {
        if (!sections.isEmpty() || !globalSections.isEmpty()) {
            return true;
        }
        if (containsNodeReference(configuration.getString("name", ""))) {
            return true;
        }
        if (configuration.getStringList("lore").stream().anyMatch(this::containsNodeReference)
                || getAttributeTemplates(configuration).stream().anyMatch(this::containsNodeReference)
                || configuration.getStringList("enchantment").stream().anyMatch(this::containsNodeReference)
                || containsNodeReference(configuration.getConfigurationSection("nbt"))) {
            return true;
        }
        ConfigurationSection skill = configuration.getConfigurationSection("skill");
        if (skill == null) {
            return false;
        }
        if (!skill.getString("skillId", "").isEmpty()) {
            return true;
        }
        if (skill.getStringList("description").stream().anyMatch(this::containsNodeReference)) {
            return true;
        }
        ConfigurationSection meta = skill.getConfigurationSection("meta");
        return meta != null && meta.getKeys(false).stream()
                .map(key -> String.valueOf(meta.get(key))).anyMatch(this::containsNodeReference);
    }

    private boolean containsNodeReference(ConfigurationSection section) {
        return section != null && section.getKeys(false).stream()
                .map(section::get)
                .anyMatch(this::containsNodeReference);
    }

    private boolean containsNodeReference(Object value) {
        if (value instanceof String string) {
            return containsNodeReference(string);
        }
        if (value instanceof ConfigurationSection section) {
            return containsNodeReference(section);
        }
        if (value instanceof Map<?, ?> map) {
            return map.values().stream().anyMatch(this::containsNodeReference);
        }
        if (value instanceof List<?> list) {
            return list.stream().anyMatch(this::containsNodeReference);
        }
        return false;
    }

    private boolean containsNodeReference(String value) {
        for (int index = 0; index < value.length() - 2; index++) {
            if (value.charAt(index) == '<' && value.charAt(index + 1) != '\\') {
                int closingIndex = value.indexOf('>', index + 1);
                if (closingIndex > index + 1) {
                    return true;
                }
            }
        }
        return false;
    }

    private Map<String, NodeDefinition> compileNodes(ConfigurationSection sections) {
        if (sections == null) {
            return Map.of();
        }
        Map<String, NodeDefinition> result = new LinkedHashMap<>();
        for (String id : sections.getKeys(false)) {
            Object value = sections.get(id);
            if (value instanceof ConfigurationSection section) {
                Map<String, Object> values = copySections(section);
                String type = section.getString("type", "data");
                result.put(id, new NodeDefinition(id, type, values));
            } else {
                result.put(id, new NodeDefinition(id, null, Map.of("value", copyValue(value))));
            }
        }
        return Map.copyOf(result);
    }

    private Map<String, Object> copySections(ConfigurationSection sections) {
        if (sections == null) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : sections.getKeys(false)) {
            result.put(key, copyValue(sections.get(key)));
        }
        return result;
    }

    private Object copyValue(Object value) {
        if (value instanceof ConfigurationSection section) {
            return copySections(section);
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                result.put(String.valueOf(entry.getKey()), copyValue(entry.getValue()));
            }
            return Map.copyOf(result);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(this::copyValue).toList();
        }
        return value;
    }

}
