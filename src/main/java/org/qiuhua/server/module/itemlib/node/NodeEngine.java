package org.qiuhua.server.module.itemlib.node;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.config.ItemConfig;
import org.qiuhua.server.module.itemlib.node.parser.CalculationNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.CheckNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.GaussianNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.GradientNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.AttributesNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.AffixNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.JoinNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.NumberNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.RepeatNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.SkillDescriptionNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.SkillNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.StringsNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.WeightNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.WeightDeclareNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.WeightJoinNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.WhenNodeParser;
import org.qiuhua.server.module.itemlib.node.parser.VariableNodeParser;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 物品节点解析引擎。
 */
public class NodeEngine {

    /**
     * 节点类型注册表。
     */
    private final NodeRegistry nodeRegistry;

    /**
     * 创建节点解析引擎。
     */
    public NodeEngine() {
        this.nodeRegistry = new NodeRegistry();
        nodeRegistry.register("affix", new AffixNodeParser());
        nodeRegistry.register("attributes", new AttributesNodeParser());
        nodeRegistry.register("skill.description", new SkillDescriptionNodeParser());
        nodeRegistry.register("skill", new SkillNodeParser());
        nodeRegistry.register("strings", new StringsNodeParser());
        nodeRegistry.register("number", new NumberNodeParser());
        nodeRegistry.register("weight", new WeightNodeParser());
        nodeRegistry.register("calculation", new CalculationNodeParser());
        nodeRegistry.register("when", new WhenNodeParser());
        nodeRegistry.register("join", new JoinNodeParser());
        nodeRegistry.register("repeat", new RepeatNodeParser());
        nodeRegistry.register("gaussian", new GaussianNodeParser());
        nodeRegistry.register("weightjoin", new WeightJoinNodeParser());
        nodeRegistry.register("weightdeclare", new WeightDeclareNodeParser());
        nodeRegistry.register("gradient", new GradientNodeParser());
        nodeRegistry.register("check", new CheckNodeParser());
        nodeRegistry.register("variable", new VariableNodeParser());
    }

    /**
     * 解析文本中的节点。
     *
     * @param text 原始文本
     * @param definition 当前物品定义
     * @param context 节点解析上下文
     * @return 解析后的文本
     */
    public String resolveText(String text, ItemDefinition definition, NodeResolutionContext context) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (context.getParseMode() == NodeResolutionContext.ParseMode.PACK) {
            return text;
        }
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == '\\' && index + 1 < text.length()) {
                char escaped = text.charAt(index + 1);
                if (escaped == '<' || escaped == '>' || escaped == '_') {
                    result.append(escaped);
                    index++;
                    continue;
                }
            }
            if (character != '<') {
                result.append(character);
                continue;
            }
            int endIndex = findNodeEnd(text, index);
            if (endIndex < 0) {
                result.append(character);
                continue;
            }
            String original = text.substring(index, endIndex + 1);
            String nodeText = text.substring(index + 1, endIndex);
            result.append(resolveNode(nodeText, original, definition, context));
            index = endIndex;
        }
        return result.toString();
    }

    /**
     * 获取节点注册表。
     *
     * @return 节点注册表
     */
    public NodeRegistry getNodeRegistry() {
        return nodeRegistry;
    }

    /**
     * 解析结构化节点值（用于 NBT List/Map 写入）。
     *
     * <p>覆盖值优先；无类型且 value 为 List/Map 的节点直接返回结构化结果，
     * 已注册类型节点、标量节点或文本节点回退到默认值缓存，仍不可结构化时返回 null，
     * 由调用方回退到文本解析。</p>
     *
     * @param nodeId 节点标识
     * @param definition 当前物品定义
     * @param context 节点解析上下文
     * @return 结构化值，不可结构化解析时返回 null
     */
    public Object resolveStructuredValue(String nodeId, ItemDefinition definition, NodeResolutionContext context) {
        String resolvedNodeId = nodeId.indexOf('<') >= 0 ? resolveText(nodeId, definition, context) : nodeId.trim();
        if (context.getCurrentValues().containsKey(resolvedNodeId)) {
            return context.getCurrentValues().get(resolvedNodeId);
        }
        NodeDefinition nodeDefinition = findNodeDefinition(resolvedNodeId, definition, context);
        if (nodeDefinition == null) {
            Object derived = resolveStructuredPath(resolvedNodeId, definition, context);
            if (derived != null) {
                return derived;
            }
        }
        if (nodeDefinition != null && ("data".equalsIgnoreCase(nodeDefinition.getType())
                || !nodeDefinition.isTyped())) {
            return resolveStructuredObject(nodeDefinition.getValues(), definition, context);
        }
        if (context.getDefaultValues().containsKey(resolvedNodeId)) {
            return context.getDefaultValues().get(resolvedNodeId);
        }
        return null;
    }

    private Object resolveStructuredPath(String nodeId, ItemDefinition definition, NodeResolutionContext context) {
        String[] parts = nodeId.split("\\.");
        if (parts.length < 2) {
            return null;
        }
        for (int split = parts.length - 1; split > 0; split--) {
            String parentId = String.join(".", java.util.Arrays.copyOf(parts, split));
            NodeDefinition parent = findNodeDefinition(parentId, definition, context);
            if (parent == null || !("data".equalsIgnoreCase(parent.getType()) || !parent.isTyped())) {
                continue;
            }
            Object value = parent.getValues();
            for (int index = split; index < parts.length; index++) {
                if (!(value instanceof Map<?, ?> map)) {
                    return null;
                }
                value = map.get(parts[index]);
            }
            return resolveStructuredElement(value, definition, context);
        }
        return null;
    }

    private Object resolveStructuredObject(Map<String, Object> values, ItemDefinition definition,
                                           NodeResolutionContext context) {
        if (values.containsKey("value") && values.size() == 1) {
            return resolveStructuredElement(values.get("value"), definition, context);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        values.forEach((key, value) -> result.put(key, resolveStructuredElement(value, definition, context)));
        return Map.copyOf(result);
    }

    private Object resolveStructuredElement(Object element, ItemDefinition definition, NodeResolutionContext context) {
        if (element instanceof String text) {
            String trimmed = text.trim();
            if (trimmed.length() > 2 && trimmed.startsWith("<") && trimmed.endsWith(">")
                    && trimmed.indexOf('<', 1) < 0) {
                Object structured = resolveStructuredValue(trimmed.substring(1, trimmed.length() - 1),
                        definition, context);
                if (structured != null) {
                    return structured instanceof Map<?, ?> || structured instanceof List<?> ? text : structured;
                }
            }
            return resolveText(text, definition, context);
        }
        if (element instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, nestedValue) -> result.put(String.valueOf(key),
                    resolveStructuredElement(nestedValue, definition, context)));
            return Map.copyOf(result);
        }
        if (element instanceof List<?> list) {
            List<Object> result = new ArrayList<>();
            for (Object value : list) {
                result.add(resolveStructuredElement(value, definition, context));
            }
            return List.copyOf(result);
        }
        return element;
    }

    private String resolveNode(String nodeText, String original, ItemDefinition definition,
                               NodeResolutionContext context) {
        String resolvedNodeText = nodeText.indexOf('<') >= 0 ? resolveText(nodeText, definition, context) : nodeText;
        int separatorIndex = resolvedNodeText.indexOf("::");
        if (separatorIndex >= 0) {
            String type = resolvedNodeText.substring(0, separatorIndex).trim();
            String argument = resolvedNodeText.substring(separatorIndex + 2);
            return resolveInstantNode(type, argument, original, definition, context);
        }
        String nodeId = resolvedNodeText.trim();
        if (nodeId.isEmpty()) {
            return handleUnknownNode(original, definition, context);
        }
        if (context.getCurrentValues().containsKey(nodeId)) {
            return context.getCurrentValues().get(nodeId);
        }
        if (context.getDefaultValues().containsKey(nodeId)) {
            return context.getDefaultValues().get(nodeId);
        }
        NodeDefinition nodeDefinition = findNodeDefinition(nodeId, definition, context);
        if (nodeDefinition == null && resolveDerivedNodeValue(nodeId, definition, context)) {
            return context.getDefaultValues().getOrDefault(nodeId, "");
        }
        if (nodeDefinition == null) {
            NodeParser parser = nodeRegistry.getParser(nodeId);
            if (parser != null) {
                return parser.parse(new NodeDefinition(nodeId, nodeId, Map.of()), definition, null, context, this)
                        .getValue();
            }
            int separator = nodeId.indexOf('.');
            if (separator > 0) {
                String type = nodeId.substring(0, separator);
                String argument = nodeId.substring(separator + 1);
                parser = nodeRegistry.getParser(type);
                if (parser != null) {
                    return parser.parse(new NodeDefinition(type, type, Map.of("value", argument)), definition,
                            argument, context, this).getValue();
                }
            }
            return handleUnknownNode(original, definition, context);
        }
        if ("data".equalsIgnoreCase(nodeDefinition.getType())) {
            return nodeId;
        }
        if (!enterNode(nodeId, definition, context)) {
            return handleUnknownNode(original, definition, context);
        }
        try {
            if (!nodeDefinition.isTyped()) {
                String resolvedValue = resolveText(nodeDefinition.getTextValue(), definition, context);
                context.getDefaultValues().put(nodeId, resolvedValue);
                return resolvedValue;
            }
            NodeParser parser = nodeRegistry.getParser(nodeDefinition.getType());
            if (parser == null) {
                return handleUnknownNode(original, definition, context);
            }
            NodeValue nodeValue = parser.parse(nodeDefinition, definition, null, context, this);
            if (nodeValue.isCacheDefaultValue()) {
                context.getDefaultValues().put(nodeId, nodeValue.getValue());
            }
            return nodeValue.getValue();
        } catch (RuntimeException exception) {
            MSLogger.error("物品库物品 {} 解析节点 {} 失败,调用链 {}", exception, definition.getId(), nodeId,
                    String.join(" -> ", context.getResolvingStack()));
            return handleUnknownNode(original, definition, context);
        } finally {
            context.getResolvingStack().removeLast();
        }
    }

    private String resolveInstantNode(String type, String argument, String original, ItemDefinition definition,
                                      NodeResolutionContext context) {
        String cacheKey = normalizeInstantNode(type, argument);
        if (ItemConfig.instantNodeCache && context.getDefaultValues().containsKey(cacheKey)) {
            return context.getDefaultValues().get(cacheKey);
        }
        NodeParser parser = nodeRegistry.getParser(type);
        if (parser == null) {
            return handleUnknownNode(original, definition, context);
        }
        NodeDefinition nodeDefinition = new NodeDefinition(type, type, Map.of("value", argument));
        NodeValue nodeValue = parser.parse(nodeDefinition, definition, argument, context, this);
        if (ItemConfig.instantNodeCache && nodeValue.isCacheDefaultValue()) {
            context.getDefaultValues().put(cacheKey, nodeValue.getValue());
        }
        return nodeValue.getValue();
    }

    private NodeDefinition findNodeDefinition(String nodeId, ItemDefinition definition, NodeResolutionContext context) {
        NodeDefinition privateNode = definition.getSections().get(nodeId);
        if (privateNode != null) {
            return privateNode;
        }
        return context.getImportedGlobalSections(definition).get(nodeId);
    }

    private boolean resolveDerivedNodeValue(String nodeId, ItemDefinition definition, NodeResolutionContext context) {
        int separatorIndex = nodeId.indexOf('.');
        if (separatorIndex <= 0) {
            return false;
        }
        String[] parts = nodeId.split("\\.");
        for (int split = parts.length - 1; split > 0; split--) {
            String parentId = String.join(".", java.util.Arrays.copyOf(parts, split));
            NodeDefinition parent = findNodeDefinition(parentId, definition, context);
            if (parent == null || !"data".equalsIgnoreCase(parent.getType())) {
                continue;
            }
            Object value = parent.getValues();
            for (int index = split; index < parts.length; index++) {
                if (!(value instanceof Map<?, ?> map)) {
                    return false;
                }
                value = map.get(parts[index]);
            }
            if (value == null || value instanceof Map<?, ?> || value instanceof List<?>) {
                return false;
            }
            String resolved = resolveText(String.valueOf(value), definition, context);
            context.getDefaultValues().put(nodeId, resolved);
            return true;
        }
        String parentNodeId = nodeId.substring(0, separatorIndex);
        NodeDefinition parentDefinition = findNodeDefinition(parentNodeId, definition, context);
        if (parentDefinition == null) {
            return false;
        }
        if ("affix".equalsIgnoreCase(parentDefinition.getType())
                && nodeId.startsWith(parentNodeId + ".affix.")) {
            context.getDefaultValues().put(nodeId, "");
            return true;
        }
        if ("data".equalsIgnoreCase(parentDefinition.getType())) {
            Object value = resolveStructuredPath(nodeId, definition, context);
            if (value == null) {
                return false;
            }
            context.getDefaultValues().put(nodeId, String.valueOf(value));
            return true;
        }
        if (!"weightdeclare".equalsIgnoreCase(parentDefinition.getType())) {
            return false;
        }
        resolveText("<" + parentNodeId + ">", definition, context);
        if (context.getDefaultValues().containsKey(nodeId)) {
            return true;
        }
        String suffix = nodeId.substring(separatorIndex + 1);
        String lengthKey = parentNodeId + ".length";
        if (suffix.startsWith("else.")) {
            suffix = suffix.substring("else.".length());
            lengthKey = parentNodeId + ".else.length";
        }
        // 成功抽取后索引连续；缺失的合法数字索引为空，不补缓存索引或重新抽取。
        // 仅在数量已写入时兜底，避免掩盖父节点解析失败及错误的派生字段。
        return suffix.matches("0|[1-9][0-9]*") && context.getDefaultValues().containsKey(lengthKey);
    }

    private boolean enterNode(String nodeId, ItemDefinition definition, NodeResolutionContext context) {
        List<String> resolvingStack = new ArrayList<>(context.getResolvingStack());
        if (context.getResolvingStack().contains(nodeId)) {
            resolvingStack.add(nodeId);
            MSLogger.warn("物品库物品 {} 节点出现循环引用: {}", definition.getId(),
                    String.join(" -> ", resolvingStack));
            return false;
        }
        if (context.getResolvingStack().size() >= Math.max(1, ItemConfig.maxRecursionDepth)) {
            resolvingStack.add(nodeId);
            MSLogger.warn("物品库物品 {} 节点递归深度超过限制 {}: {}", definition.getId(),
                    ItemConfig.maxRecursionDepth, String.join(" -> ", resolvingStack));
            return false;
        }
        context.getResolvingStack().addLast(nodeId);
        return true;
    }

    private String handleUnknownNode(String original, ItemDefinition definition, NodeResolutionContext context) {
        String policy = ItemConfig.unknownNodePolicy == null ? "KEEP_AND_WARN"
                : ItemConfig.unknownNodePolicy.toUpperCase(Locale.ROOT);
        MSLogger.warn("物品库物品 {} 存在未知或无效节点 {},调用链 {}", definition.getId(), original,
                String.join(" -> ", context.getResolvingStack()));
        return "EMPTY_AND_WARN".equals(policy) ? "" : original;
    }

    private int findNodeEnd(String text, int startIndex) {
        int depth = 0;
        for (int index = startIndex; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == '\\') {
                index++;
                continue;
            }
            if (character == '<') {
                depth++;
            } else if (character == '>' && --depth == 0) {
                return index;
            }
        }
        return -1;
    }

    private String normalizeInstantNode(String type, String argument) {
        return "__instant__." + type.toLowerCase(Locale.ROOT) + "::" + argument.trim();
    }
}
