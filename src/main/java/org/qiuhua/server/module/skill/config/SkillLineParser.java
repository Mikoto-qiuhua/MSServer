package org.qiuhua.server.module.skill.config;

import org.qiuhua.server.base.skill.ISkillMechanic;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 单行技能文本解析器
 * <p>
 * 将单行技能文本解析为 SkillConfig 对象。
 * 支持格式：技能名{参数1=值1;参数2=值2} @目标选择器{选择器参数1=值1} ?条件1{条件参数} ?条件2{条件参数}
 * </p>
 */
public final class SkillLineParser {

    /**
     * 单行条件的正则模式
     */
    private static final Pattern CONDITION_EXPR_PATTERN = Pattern.compile(
            "\\?\\s*([^?]+?)(?=\\s*\\?|$)"
    );

    /**
     * 失败类型过滤器的正则模式。
     */
    private static final Pattern FAILURE_TYPE_PATTERN = Pattern.compile(
            "\\?\\s*fail_?type\\s*\\{([^}]*)\\}", Pattern.CASE_INSENSITIVE
    );

    /**
     * 私有构造函数，工具类禁止实例化
     */
    private SkillLineParser() {
    }

    /**
     * 解析单行技能文本。
     *
     * @param line 单行技能文本
     * @return 解析后的 SkillConfig，解析失败返回 null
     */
    public static SkillConfig parse(String line) {
        if (line == null || line.trim().isEmpty()) {
            MSLogger.warn("技能文本为空，跳过解析");
            return null;
        }

        String text = line.trim();
        int index = skipWhitespace(text, 0);
        int skillEnd = readIdentifierEnd(text, index);
        if (skillEnd == index) {
            MSLogger.warn("技能文本格式错误: {}", line);
            return null;
        }

        String skillId = text.substring(index, skillEnd);
        index = skipWhitespace(text, skillEnd);
        String paramsStr = null;
        if (index < text.length() && text.charAt(index) == '{') {
            DelimitedContent content = readDelimited(text, index, '{', '}');
            if (content == null) {
                MSLogger.warn("技能参数括号未闭合: {}", line);
                return null;
            }
            paramsStr = content.content();
            index = skipWhitespace(text, content.endIndex());
        }

        String selectorId = null;
        String selectorParamsStr = null;
        if (index < text.length() && text.charAt(index) == '@') {
            index = skipWhitespace(text, index + 1);
            int selectorEnd = readIdentifierEnd(text, index);
            if (selectorEnd == index) {
                MSLogger.warn("目标选择器格式错误: {}", line);
                return null;
            }
            selectorId = text.substring(index, selectorEnd);
            index = skipWhitespace(text, selectorEnd);
            if (index < text.length() && text.charAt(index) == '{') {
                DelimitedContent content = readDelimited(text, index, '{', '}');
                if (content == null) {
                    MSLogger.warn("目标选择器参数括号未闭合: {}", line);
                    return null;
                }
                selectorParamsStr = content.content();
                index = skipWhitespace(text, content.endIndex());
            }
        }

        String remaining = text.substring(index).trim();
        if (!remaining.isEmpty() && !remaining.startsWith("?")) {
            MSLogger.warn("技能文本包含无法识别的后缀: {}", line);
            return null;
        }

        try {
            Matcher failureMatcher = FAILURE_TYPE_PATTERN.matcher(remaining);
            String failureType = null;
            if (failureMatcher.find()) {
                failureType = parseParams(failureMatcher.group(1)).get("type");
                remaining = (remaining.substring(0, failureMatcher.start()) + remaining.substring(failureMatcher.end())).trim();
            }
            return new SkillConfig(skillId, parseParams(paramsStr), parseConditionExpression(remaining),
                    selectorId, parseParams(selectorParamsStr), failureType);
        } catch (IllegalArgumentException exception) {
            MSLogger.warn("技能行条件表达式无效: {}，原因: {}", line, exception.getMessage());
            return null;
        }
    }

    /**
     * 解析方括号包裹的行内技能列表。
     *
     * @param inlineValue 行内技能列表，例如 "[ - message{m=消息} @caster - delay{d=20} ]"
     * @return 已构建的机制列表，格式或机制构建失败时返回 null
     */
    public static List<ISkillMechanic> parseInlineMechanics(String inlineValue) {
        if (inlineValue == null) {
            return null;
        }

        String value = inlineValue.trim();
        if (value.length() < 2 || value.charAt(0) != '[' || value.charAt(value.length() - 1) != ']') {
            return null;
        }

        List<String> lines = splitInlineMechanicLines(value.substring(1, value.length() - 1));
        if (lines == null || lines.isEmpty()) {
            MSLogger.warn("行内技能列表为空或格式错误: {}", inlineValue);
            return null;
        }

        List<ISkillMechanic> mechanics = new ArrayList<>();
        for (String mechanicLine : lines) {
            ISkillMechanic mechanic = parseToMechanic(mechanicLine);
            if (mechanic == null) {
                MSLogger.warn("行内技能解析失败: {}", mechanicLine);
                return null;
            }
            mechanics.add(mechanic);
        }
        return List.copyOf(mechanics);
    }

    /**
     * 解析方括号包裹的行内条件列表。
     *
     * @param inlineValue 行内条件列表，例如 "[ - gameMode{gm=survival} - altitude{y=>64} ]"
     * @return 条件表达式；格式错误时返回 null，多项条件以 AND 组合
     */
    public static ConditionExpression parseInlineConditions(String inlineValue) {
        if (inlineValue == null) {
            return null;
        }

        String value = inlineValue.trim();
        if (value.length() < 2 || value.charAt(0) != '[' || value.charAt(value.length() - 1) != ']') {
            return null;
        }

        List<String> lines = splitInlineMechanicLines(value.substring(1, value.length() - 1));
        if (lines == null || lines.isEmpty()) {
            MSLogger.warn("行内条件列表为空或格式错误: {}", inlineValue);
            return null;
        }

        List<ConditionExpression> expressions = new ArrayList<>();
        for (String conditionLine : lines) {
            ConditionExpression expression = ConditionFactory.buildExpression(conditionLine);
            if (expression == null) {
                MSLogger.warn("行内条件解析失败: {}", conditionLine);
                return null;
            }
            expressions.add(expression);
        }
        return expressions.size() == 1 ? expressions.getFirst()
                : new ConditionExpression(ConditionExpression.NodeType.AND, expressions);
    }

    /**
     * 解析剩余部分中的条件表达式。
     *
     * @param remaining 剩余字符串
     * @return 条件表达式树，无条件时返回 null
     */
    private static ConditionExpression parseConditionExpression(String remaining) {
        if (remaining == null || remaining.trim().isEmpty()) {
            return null;
        }

        Matcher matcher = CONDITION_EXPR_PATTERN.matcher(remaining);
        List<ConditionExpression> expressions = new ArrayList<>();
        while (matcher.find()) {
            String exprStr = matcher.group(1).trim();
            if (!exprStr.isEmpty()) {
                ConditionExpression expression = ConditionExpressionParser.parse(exprStr);
                if (expression != null) {
                    expressions.add(expression);
                }
            }
        }

        if (expressions.isEmpty()) {
            return null;
        }
        if (expressions.size() == 1) {
            return expressions.getFirst();
        }
        return new ConditionExpression(ConditionExpression.NodeType.AND, expressions);
    }

    /**
     * 解析参数字符串为 Map。
     *
     * @param paramsStr 参数字符串，可为 null 或空
     * @return 参数 Map，保证不为 null
     */
    static Map<String, String> parseParams(String paramsStr) {
        Map<String, String> result = new LinkedHashMap<>();
        if (paramsStr == null || paramsStr.trim().isEmpty()) {
            return result;
        }

        for (String pair : splitParams(paramsStr)) {
            int eqIndex = findTopLevelEquals(pair);
            if (eqIndex <= 0) {
                MSLogger.warn("{} 参数格式错误（缺少等号）: {}", paramsStr, pair);
                continue;
            }

            String key = pair.substring(0, eqIndex).trim();
            String value = pair.substring(eqIndex + 1).trim();
            if (value.length() >= 2) {
                char first = value.charAt(0);
                char last = value.charAt(value.length() - 1);
                if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                    value = value.substring(1, value.length() - 1);
                }
            }
            result.put(key, value);
        }
        return result;
    }

    /**
     * 按顶层分号分割参数，忽略引号和嵌套括号内的分号。
     *
     * @param paramsStr 参数字符串
     * @return 分割后的参数列表
     */
    private static List<String> splitParams(String paramsStr) {
        return splitAtTopLevel(paramsStr, ';');
    }

    /**
     * 将单行技能文本直接解析为完整的技能机制对象。
     *
     * @param line 单行技能文本
     * @return 完整的技能机制对象（含条件和选择器），解析失败返回 null
     */
    public static ISkillMechanic parseToMechanic(String line) {
        SkillConfig config = parse(line);
        if (config == null) {
            return null;
        }
        return SkillMechanicFactory.buildMechanic(config);
    }

    /**
     * 分割方括号中的顶层技能条目。
     *
     * @param content 去除最外层方括号后的内容
     * @return 技能条目，格式错误返回 null
     */
    private static List<String> splitInlineMechanicLines(String content) {
        List<String> result = new ArrayList<>();
        int index = skipWhitespace(content, 0);
        if (index >= content.length() || content.charAt(index) != '-') {
            return null;
        }

        int lineStart = skipWhitespace(content, index + 1);
        BracketState state = new BracketState();
        for (int i = lineStart; i < content.length(); i++) {
            char character = content.charAt(i);
            if (!state.accept(character)) {
                return null;
            }
            if (character == '-' && state.isTopLevel() && isListMarker(content, i)) {
                String line = content.substring(lineStart, i).trim();
                if (line.isEmpty()) {
                    return null;
                }
                result.add(line);
                lineStart = skipWhitespace(content, i + 1);
            }
        }

        if (!state.isComplete()) {
            return null;
        }
        String line = content.substring(lineStart).trim();
        if (line.isEmpty()) {
            return null;
        }
        result.add(line);
        return result;
    }

    /**
     * 判断减号是否为列表条目标记。
     *
     * @param text 文本
     * @param index 减号索引
     * @return 是否为条目标记
     */
    private static boolean isListMarker(String text, int index) {
        return (index == 0 || Character.isWhitespace(text.charAt(index - 1)))
                && index + 1 < text.length()
                && Character.isWhitespace(text.charAt(index + 1));
    }

    /**
     * 在顶层分隔符处切割字符串。
     *
     * @param text 待切割文本
     * @param separator 分隔符
     * @return 切割后的内容
     */
    private static List<String> splitAtTopLevel(String text, char separator) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        BracketState state = new BracketState();
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            if (!state.accept(character)) {
                return List.of(text);
            }
            if (character == separator && state.isTopLevel()) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }
        result.add(current.toString());
        return result;
    }

    /**
     * 查找顶层等号。
     *
     * @param text 参数文本
     * @return 等号位置，不存在时返回 -1
     */
    private static int findTopLevelEquals(String text) {
        BracketState state = new BracketState();
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            if (!state.accept(character)) {
                return -1;
            }
            if (character == '=' && state.isTopLevel()) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 读取成对分隔符中的内容。
     *
     * @param text 文本
     * @param startIndex 起始分隔符索引
     * @param open 开始分隔符
     * @param close 结束分隔符
     * @return 分隔符内容，未闭合时返回 null
     */
    private static DelimitedContent readDelimited(String text, int startIndex, char open, char close) {
        boolean inQuote = false;
        char quote = '\0';
        boolean escaped = false;
        int depth = 0;
        for (int i = startIndex; i < text.length(); i++) {
            char character = text.charAt(i);
            if (inQuote) {
                if (escaped) {
                    escaped = false;
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == quote) {
                    inQuote = false;
                }
                continue;
            }
            if (character == '"' || character == '\'') {
                inQuote = true;
                quote = character;
            } else if (character == open) {
                depth++;
            } else if (character == close && --depth == 0) {
                return new DelimitedContent(text.substring(startIndex + 1, i), i + 1);
            }
        }
        return null;
    }

    /**
     * 跳过空白字符。
     *
     * @param text 文本
     * @param index 起始索引
     * @return 第一个非空白字符索引
     */
    private static int skipWhitespace(String text, int index) {
        while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
            index++;
        }
        return index;
    }

    /**
     * 读取标识符终止位置。
     *
     * @param text 文本
     * @param index 标识符起始位置
     * @return 标识符终止位置
     */
    private static int readIdentifierEnd(String text, int index) {
        if (index >= text.length() || !(Character.isLetter(text.charAt(index)) || text.charAt(index) == '_')) {
            return index;
        }
        int end = index + 1;
        while (end < text.length() && (Character.isLetterOrDigit(text.charAt(end)) || text.charAt(end) == '_')) {
            end++;
        }
        return end;
    }

    /**
     * 成对分隔符内容。
     *
     * @param content 分隔符内的内容
     * @param endIndex 结束分隔符后的索引
     */
    private record DelimitedContent(String content, int endIndex) {
    }

    /**
     * 用于识别引号与嵌套括号状态。
     */
    private static final class BracketState {

        private int curlyDepth;
        private int squareDepth;
        private int roundDepth;
        private boolean inQuote;
        private char quote;
        private boolean escaped;

        /**
         * 接收一个字符并更新状态。
         *
         * @param character 当前字符
         * @return 括号是否仍然合法
         */
        private boolean accept(char character) {
            if (inQuote) {
                if (escaped) {
                    escaped = false;
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == quote) {
                    inQuote = false;
                }
                return true;
            }
            if (character == '"' || character == '\'') {
                inQuote = true;
                quote = character;
                return true;
            }
            switch (character) {
                case '{' -> curlyDepth++;
                case '}' -> curlyDepth--;
                case '[' -> squareDepth++;
                case ']' -> squareDepth--;
                case '(' -> roundDepth++;
                case ')' -> roundDepth--;
                default -> {
                    return true;
                }
            }
            return curlyDepth >= 0 && squareDepth >= 0 && roundDepth >= 0;
        }

        /**
         * 判断是否位于所有嵌套结构之外。
         *
         * @return 是否在顶层
         */
        private boolean isTopLevel() {
            return !inQuote && curlyDepth == 0 && squareDepth == 0 && roundDepth == 0;
        }

        /**
         * 判断解析是否完整。
         *
         * @return 引号与括号是否均已闭合
         */
        private boolean isComplete() {
            return isTopLevel();
        }
    }
}
