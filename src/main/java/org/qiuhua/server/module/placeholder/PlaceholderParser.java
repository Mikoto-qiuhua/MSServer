package org.qiuhua.server.module.placeholder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ezylang.evalex.EvaluationException;
import com.ezylang.evalex.Expression;
import com.ezylang.evalex.data.EvaluationValue;
import com.ezylang.evalex.parser.ParseException;
import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.placeholder.PlaceholderResolver;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.evalex.EvalExUtil;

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
     * 按实际解析规则提取文本中能够识别的占位符。
     *
     * @param raw 原始文本，可为空
     * @return 按文本顺序排列的占位符
     */
    public static List<ParsedPlaceholder> extractPlaceholders(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        List<ParsedPlaceholder> placeholders = new ArrayList<>();
        int cursor = 0;
        while (cursor < raw.length()) {
            int start = raw.indexOf('<', cursor);
            if (start < 0) {
                break;
            }
            int end = raw.indexOf('>', start + 1);
            if (end < 0) {
                break;
            }
            ParsedPlaceholder placeholder = parsePlaceholder(raw.substring(start, end + 1));
            if (placeholder != null) {
                placeholders.add(placeholder);
            }
            cursor = end + 1;
        }
        return List.copyOf(placeholders);
    }

    /**
     * 先解析文本中的占位符，再计算花括号包裹的数值表达式。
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
        return calculateExpressions(result.toString(), variables);
    }

    /**
     * 跳过保留下来的占位符，并按完整花括号片段分别计算。
     */
    private String calculateExpressions(String text, Map<String, Object> variables) {
        if (text.indexOf('{') < 0 || text.indexOf('}') < 0) {
            return text;
        }

        StringBuilder result = new StringBuilder(text.length());
        int cursor = 0;
        while (cursor < text.length()) {
            char character = text.charAt(cursor);
            if (character == '<') {
                int placeholderEnd = text.indexOf('>', cursor + 1);
                if (placeholderEnd >= 0) {
                    result.append(text, cursor, placeholderEnd + 1);
                    cursor = placeholderEnd + 1;
                    continue;
                }
            }
            if (character != '{') {
                result.append(character);
                cursor++;
                continue;
            }

            int end = findClosingBrace(text, cursor);
            if (end < 0) {
                result.append(text, cursor, text.length());
                break;
            }
            String value = evaluateExpression(text.substring(cursor + 1, end), variables);
            if (value == null) {
                result.append(text, cursor, end + 1);
            } else {
                result.append(value);
            }
            cursor = end + 1;
        }
        return result.toString();
    }

    private int findClosingBrace(String text, int start) {
        int depth = 0;
        int fallbackDepth = 0;
        int fallbackEnd = -1;
        boolean quoted = false;
        boolean escaped = false;
        for (int index = start; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == '{') {
                fallbackDepth++;
            } else if (character == '}' && --fallbackDepth == 0 && fallbackEnd < 0) {
                fallbackEnd = index;
            }
            // 引号中的花括号属于字符串；引号未闭合时使用普通边界恢复后续片段。
            if (quoted) {
                if (escaped) {
                    escaped = false;
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == '"') {
                    quoted = false;
                }
                continue;
            }
            if (character == '"') {
                quoted = true;
                continue;
            }
            if (character == '{') {
                depth++;
            } else if (character == '}' && --depth == 0) {
                return index;
            }
        }
        return quoted ? fallbackEnd : -1;
    }

    @Nullable
    private String evaluateExpression(String formula, Map<String, Object> variables) {
        int placeholderStart = formula.indexOf('<');
        if (placeholderStart >= 0 && formula.indexOf('>', placeholderStart + 1) >= 0) {
            return null;
        }
        try {
            Expression expression = new Expression(formula, EvalExUtil.CONFIGURATION);
            Map<String, Object> usedValues = EvalExUtil.filterUsedValues(expression, variables);
            if (usedValues.containsValue(null)) {
                return null;
            }
            // 由严格求值检查实际读取的变量，避免把结构体字段或惰性分支误判为缺失变量。
            EvaluationValue value = expression.withValues(usedValues).evaluate();
            return value.isNumberValue() ? value.getNumberValue().stripTrailingZeros().toPlainString() : null;
        } catch (EvaluationException | ParseException | RuntimeException exception) {
            MSLogger.debug("花括号表达式未计算，保留原文: {} ({})", formula, exception.getMessage());
            return null;
        }
    }

    private static ParsedPlaceholder parsePlaceholder(String raw) {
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
    private static Iterable<String> splitTopLevelAttributes(String text) {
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
