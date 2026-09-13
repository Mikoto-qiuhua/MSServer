package org.qiuhua.server.module.placeholder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.placeholder.PlaceholderResolver;

/**
 * 占位符文本解析器。
 */
public class PlaceholderParser {

    private final PlaceholderRegistry registry;

    /**
     * 创建解析器。
     *
     * @param registry 占位符注册表
     */
    public PlaceholderParser(PlaceholderRegistry registry) {
        this.registry = registry;
    }

    /**
     * 解析文本中的占位符。
     *
     * @param caster 施法者，可为空
     * @param target 当前目标，可为空
     * @param variables 变量
     * @param raw 原始文本
     * @return 解析后的文本
     */
    public String parse(@Nullable Entity caster, @Nullable Entity target, Map<String, Object> variables, String raw) {
        if (raw == null || raw.isEmpty()) {
            return raw;
        }
        StringBuilder result = new StringBuilder();
        int cursor = 0;
        while (cursor < raw.length()) {
            int start = raw.indexOf('<', cursor);
            if (start < 0) {
                result.append(raw, cursor, raw.length());
                break;
            }
            int end = raw.indexOf('>', start + 1);
            if (end < 0) {
                result.append(raw, cursor, raw.length());
                break;
            }
            result.append(raw, cursor, start);
            String original = raw.substring(start, end + 1);
            ParsedPlaceholder placeholder = parsePlaceholder(original);
            PlaceholderResolver resolver = placeholder == null ? null : registry.findResolver(placeholder.path());
            PlaceholderResult resolved;
            if(resolver != null){
                resolved = resolver.resolve(caster, target, variables, placeholder);
            } else if(placeholder != null && variables.containsKey(placeholder.path())){
                resolved = PlaceholderResult.resolved(String.valueOf(variables.get(placeholder.path())));
            } else {
                resolved = PlaceholderResult.unresolved();
            }
            result.append(resolved.isResolved() ? resolved.value() : original);
            cursor = end + 1;
        }
        return result.toString();
    }

    private ParsedPlaceholder parsePlaceholder(String raw) {
        String content = raw.substring(1, raw.length() - 1);
        int attributeStart = content.indexOf('{');
        if (attributeStart < 0) {
            return content.isEmpty() ? null : new ParsedPlaceholder(raw, content, Collections.emptyMap());
        }
        if (!content.endsWith("}")) {
            return null;
        }
        String path = content.substring(0, attributeStart);
        if (path.isEmpty()) {
            return null;
        }
        Map<String, String> attributes = new LinkedHashMap<>();
        String text = content.substring(attributeStart + 1, content.length() - 1);
        for (String entry : splitTopLevelAttributes(text)) {
            int separator = entry.indexOf('=');
            if (separator > 0) {
                attributes.put(entry.substring(0, separator), entry.substring(separator + 1));
            }
        }
        return new ParsedPlaceholder(raw, path, Collections.unmodifiableMap(attributes));
    }

    /**
     * 按顶层分号拆分属性。
     *
     * @param text 属性文本
     * @return 属性条目
     */
    private Iterable<String> splitTopLevelAttributes(String text) {
        StringBuilder entry = new StringBuilder();
        List<String> entries = new ArrayList<>();
        int depth = 0;
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == '{') {
                depth++;
            } else if (character == '}') {
                depth--;
            }
            if (character == ';' && depth == 0) {
                entries.add(entry.toString());
                entry.setLength(0);
                continue;
            }
            entry.append(character);
        }
        entries.add(entry.toString());
        return entries;
    }
}
