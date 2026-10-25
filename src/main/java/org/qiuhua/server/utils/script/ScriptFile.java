package org.qiuhua.server.utils.script;

import lombok.Getter;
import org.graalvm.polyglot.Source;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 一个 JavaScript 文件的可复用源码及其注解入口定义。
 *
 * <p>构造时预编译源码并解析 {@code //@类型(key=value)} 注解；注解必须紧邻其入口函数声明，即函数声明位于下一行。
 * 本类不持有运行时 Context，Context 由每个 {@link ScriptRuntime} 分别创建。</p>
 */
public class ScriptFile {

    /**
     * 用于读取和预编译脚本的路径，通常相对于服务器数据目录。
     */
    @Getter
    private final String scriptPath;

    /**
     * 预编译后的可复用源码；不同运行时可基于同一个 Source 创建独立 Context。
     */
    @Getter
    private final Source source;


    /** 按函数名保存的入口定义，保持源码中的首次声明顺序；重复名称只保留首次解析成功的定义。 */
    @Getter
    private final Map<String, ScriptFunction> functions = new LinkedHashMap<>();

    /** 匹配注解下一行的普通、异步、生成器及 export 函数声明，并提取函数名。 */
    private static final Pattern FUNCTION_PATTERN = Pattern.compile(
            "^(?:export\\s+)?(?:default\\s+)?(?:async\\s+)?function\\s*\\*?\\s*([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\(");

    /** 匹配注解下一行的 const、let 或 var 箭头函数声明，并提取变量名作为入口名。 */
    private static final Pattern ARROW_FUNCTION_PATTERN = Pattern.compile(
            "^(?:export\\s+)?(?:const|let|var)\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*=\\s*(?:async\\s+)?(?:\\([^)]*\\)|[A-Za-z_$][A-Za-z0-9_$]*)\\s*=>");


    /**
     * 预编译脚本文件，并解析其中的注解函数定义；此过程不在运行时 Context 中执行脚本。
     *
     * <p>解析结果以函数名为键存入 {@link #functions}。同一文件出现重复函数名时记录警告并保留首次解析到的入口。</p>
     *
     * @param scriptPath 脚本文件路径，通常相对于服务器数据目录
     * @throws IllegalArgumentException 脚本文件无法预编译时抛出
     */
    public ScriptFile(String scriptPath) {
        this.scriptPath = scriptPath;
        this.source = JavaScript.precompileFile(scriptPath);
        if (this.source == null) {
            throw new IllegalArgumentException("解析脚本 " + scriptPath + " 文件失败");
        }
        // 解析脚本内的全部注解内容，并关联注解下一行的函数声明。
        String[] lines = source.getCharacters().toString().split("\\R", -1);
        for (int index = 0; index < lines.length; index++) {
            String nextLine = index + 1 < lines.length ? lines[index + 1] : null;
            ScriptFunction function = parse(lines[index], nextLine);
            if (function == null) {
                continue;
            }
            if (functions.putIfAbsent(function.functionName(), function) != null) {
                MSLogger.warn("脚本文件 {} 中的函数名称重复 {}", scriptPath, function.functionName());
            }
        }
    }









    /**
     * 解析一行以 {@code //@} 开头的注解及其参数。
     *
     * <p>支持不带括号的无参数注解，以及由逗号分隔的 {@code key=value} 参数；单引号或双引号包裹的参数值会去掉外层引号。
     * 此方法只解析注解名称和字符串参数，不会将名称转换为 {@link ScriptType}。</p>
     *
     * @param line 待解析的脚本行
     * @return 注解名称与参数映射；当前行不是注解或注解格式非法时返回 {@code null}
     */
    public Map.Entry<String, Map<String, String>> parse(String line) {
        if (line == null) return null;
        String s = line.trim();
        if (!s.startsWith("//@")) {
            return null;
        }
        //去掉 //@ 前缀
        String body = s.substring(3).trim();
        if (body.isEmpty()) {
            MSLogger.warn("脚本文件 {} 中的注解名称为空 {}", scriptPath, line);
            return null;
        }
        int left = body.indexOf('(');
        String name;
        String inside;
        if (left < 0) {
            // 没有括号，整个 body 就是名称，参数为空
            if (body.indexOf(')') >= 0) {
                MSLogger.warn("脚本文件 {} 中的括号不匹配 {}", scriptPath, line);
                return null;
            }
            name = body;
            inside = "";
        } else {
            int right = findClosingParenthesis(body, left);
            if (right < 0 || !body.substring(right + 1).trim().isEmpty()) {
                MSLogger.warn("脚本文件 {} 中的括号不匹配 {}", scriptPath, line);
                return  null;
            }
            name = body.substring(0, left).trim();
            inside = body.substring(left + 1, right).trim();
        }
        if (name.isEmpty()) {
            MSLogger.warn("脚本文件 {} 中的注解名称为空 {}", scriptPath, line);
            return null;
        }
        Map<String, String> params = new LinkedHashMap<>();
        if (!inside.isEmpty()) {
            int pairStart = 0;
            boolean quoted = false;
            char quote = 0;
            boolean escaped = false;
            for (int index = 0; index <= inside.length(); index++) {
                char current = index < inside.length() ? inside.charAt(index) : ',';
                if (quoted) {
                    if (escaped) {
                        escaped = false;
                    } else if (current == '\\') {
                        escaped = true;
                    } else if (current == quote) {
                        quoted = false;
                    }
                    continue;
                }
                if (current == '\'' || current == '"') {
                    quoted = true;
                    quote = current;
                    continue;
                }
                if (current != ',') {
                    continue;
                }

                String pair = inside.substring(pairStart, index).trim();
                pairStart = index + 1;
                if (pair.isEmpty()) {
                    MSLogger.warn("脚本文件 {} 中缺少 '=' {}", scriptPath, line);
                    return  null;
                }
                int eq = pair.indexOf('=');
                if (eq < 0) {
                    MSLogger.warn("脚本文件 {} 中缺少 '=' {}", scriptPath, line);
                    return null;
                }
                String key = pair.substring(0, eq).trim();
                String value = pair.substring(eq + 1).trim();
                if (key.isEmpty() || value.isEmpty()) {
                    MSLogger.warn("脚本文件 {} 中的注解参数不完整 {}", scriptPath, line);
                    return null;
                }

                if (value.length() >= 2
                        && (value.charAt(0) == '"' || value.charAt(0) == '\'')
                        && value.charAt(value.length() - 1) == value.charAt(0)) {
                    value = value.substring(1, value.length() - 1);
                }
                if (params.putIfAbsent(key, value) != null) {
                    MSLogger.warn("脚本文件 {} 中的注解参数重复 {}", scriptPath, key);
                    return null;
                }
            }
            if (quoted) {
                MSLogger.warn("脚本文件 {} 中的注解参数引号不匹配 {}", scriptPath, line);
                return null;
            }
        }
        return Map.entry(name, params);
    }

    /**
     * 将一行注解与紧邻的下一行 JavaScript 函数声明解析为入口定义。
     *
     * @param annotationLine 注解行
     * @param functionLine 注解下一行的函数或箭头函数声明
     * @return 入口定义；注解或函数声明格式非法时返回 {@code null}。无法识别的脚本类型会记录警告，并以 {@code type == null} 的定义返回
     */
    public ScriptFunction parse(String annotationLine, String functionLine) {
        Map.Entry<String, Map<String, String>> annotation = parse(annotationLine);
        if (annotation == null) {
            return null;
        }

        String functionName = parseFunctionName(functionLine);
        if (functionName == null) {
            MSLogger.warn("脚本文件 {} 中注解 {} 的下一行不是合法函数声明", scriptPath, annotation.getKey());
            return null;
        }

        ScriptType type;
        try {
            type = ScriptType.parse(annotation.getKey());
        } catch (IllegalArgumentException exception) {
            MSLogger.warn("脚本文件 {} 中的注解类型非法 {}", scriptPath, annotation.getKey());
            return null;
        }
        return new ScriptFunction(functionName, type, annotation.getValue());
    }

    /**
     * 从脚本行中提取支持的函数声明名称。
     *
     * @param line 待解析的普通函数或 const、let、var 箭头函数声明行
     * @return 函数名称；不是支持的函数声明时返回 {@code null}
     */
    private String parseFunctionName(String line) {
        if (line == null) {
            return null;
        }
        String sourceLine = line.trim();
        Matcher functionMatcher = FUNCTION_PATTERN.matcher(sourceLine);
        if (functionMatcher.find()) {
            return functionMatcher.group(1);
        }
        Matcher arrowMatcher = ARROW_FUNCTION_PATTERN.matcher(sourceLine);
        if (arrowMatcher.find()) {
            return arrowMatcher.group(1);
        }
        return null;
    }

    /**
     * 查找注解参数列表对应的右括号，统计嵌套括号并忽略引号中的括号。
     *
     * @param body 注解主体
     * @param left 左括号下标
     * @return 匹配的右括号下标；括号或引号不匹配时返回 {@code -1}
     */
    private int findClosingParenthesis(String body, int left) {
        int depth = 0;
        boolean quoted = false;
        char quote = 0;
        boolean escaped = false;
        for (int index = left; index < body.length(); index++) {
            char current = body.charAt(index);
            if (quoted) {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if (current == quote) {
                    quoted = false;
                }
                continue;
            }
            if (current == '\'' || current == '"') {
                quoted = true;
                quote = current;
            } else if (current == '(') {
                depth++;
            } else if (current == ')' && --depth == 0) {
                return index;
            } else if (current == ')' && depth < 0) {
                return -1;
            }
        }
        return -1;
    }
    /**
     * 单个带注解脚本入口的解析结果。
     *
     * @param functionName JavaScript 函数名称
     * @param type 注解对应的脚本事件类型；未识别时为 {@code null}
     * @param params 注解中解析出的字符串参数
     */
    public record ScriptFunction(String functionName, ScriptType type, Map<String, String> params) {
    }

}
