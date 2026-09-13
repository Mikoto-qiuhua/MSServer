package org.qiuhua.server.module.itemlib.node.parser;

import java.util.ArrayList;
import java.util.List;

import net.kyori.adventure.text.format.TextColor;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * RGB 渐变文本节点解析器。
 */
public final class GradientNodeParser implements NodeParser {

    /**
     * 解析 RGB 渐变文本节点。
     *
     * @param definition 节点定义
     * @param itemDefinition 当前物品定义
     * @param argument 即时节点参数
     * @param context 节点解析上下文
     * @param engine 节点解析引擎
     * @return 节点解析结果
     */
    @Override
    public NodeValue parse(NodeDefinition definition, ItemDefinition itemDefinition, String argument,
                           NodeResolutionContext context, NodeEngine engine) {
        String text = engine.resolveText(argument == null ? definition.getString("value", "") : argument,
                itemDefinition, context);
        List<TextColor> colors = colors(definition, itemDefinition, context, engine);
        if (colors.size() < 2) {
            throw new IllegalArgumentException("gradient 节点至少需要两种颜色");
        }
        return new NodeValue(gradient(text, colors), true);
    }

    private List<TextColor> colors(NodeDefinition definition, ItemDefinition itemDefinition,
                                   NodeResolutionContext context, NodeEngine engine) {
        List<?> rawColors = definition.getList("colors");
        List<TextColor> result = new ArrayList<>();
        if (rawColors.isEmpty()) {
            rawColors = List.of(definition.getString("from", ""), definition.getString("to", ""));
        }
        for (Object rawColor : rawColors) {
            TextColor color = TextColor.fromHexString(engine.resolveText(String.valueOf(rawColor), itemDefinition, context));
            if (color == null) {
                throw new IllegalArgumentException("gradient 节点颜色格式无效");
            }
            result.add(color);
        }
        return result;
    }

    private String gradient(String text, List<TextColor> colors) {
        if (text.isEmpty()) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        int codePointCount = text.codePointCount(0, text.length());
        int position = 0;
        for (int offset = 0; offset < text.length();) {
            int codePoint = text.codePointAt(offset);
            TextColor color = colorAt(colors, codePointCount == 1 ? 0 : (double) position / (codePointCount - 1));
            appendLegacyHex(result, color);
            result.appendCodePoint(codePoint);
            offset += Character.charCount(codePoint);
            position++;
        }
        return result.toString();
    }

    private TextColor colorAt(List<TextColor> colors, double progress) {
        double scaled = progress * (colors.size() - 1);
        int index = Math.min((int) scaled, colors.size() - 2);
        double fraction = scaled - index;
        TextColor first = colors.get(index);
        TextColor second = colors.get(index + 1);
        return TextColor.color(interpolate(first.red(), second.red(), fraction),
                interpolate(first.green(), second.green(), fraction), interpolate(first.blue(), second.blue(), fraction));
    }

    private int interpolate(int first, int second, double fraction) {
        return (int) Math.round(first + (second - first) * fraction);
    }

    private void appendLegacyHex(StringBuilder builder, TextColor color) {
        String hex = String.format("%06X", color.value());
        builder.append("§x");
        for (int index = 0; index < hex.length(); index++) {
            builder.append('§').append(Character.toLowerCase(hex.charAt(index)));
        }
    }
}
