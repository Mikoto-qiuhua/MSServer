package org.qiuhua.server.utils.script;


import org.graalvm.polyglot.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ServerConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JavaScript {

    private static final Engine engine =
            Engine.newBuilder()
                    .allowExperimentalOptions(true)
                    .option("js.ecmascript-version", "2023")
                    .option("js.nashorn-compat", "true")
                    .option("js.scripting", "true")
                    .build();

    private static final ConcurrentHashMap<String, Source> sourceCache = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Source> fileSourceCache = new ConcurrentHashMap<>();

    private static final Pattern ANNOTATED_FUNCTION_PATTERN =
            Pattern.compile("^\\s*function\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\(");

    private static final AtomicLong totalExecutions = new AtomicLong(0);
    private static final AtomicLong totalCompileTime = new AtomicLong(0);

    /**
     * 执行单行/多行 JavaScript 字符串（如从 YAML 读取的 {@code js: |- ...}）。
     *
     * @param jsCode          JavaScript 源代码
     * @param contextBinding  执行时注入的上下文对象（Key 为变量名，Value 为 Java 对象）
     * @param converter 在 Context 关闭前将脚本结果转换为业务值
     * @return 转换后的执行结果
     */
    @Nullable
    public static <T> T executeInline(String jsCode, Map<String, Object> contextBinding, Function<Value, T> converter) {
        if(jsCode == null || jsCode.isEmpty()) return null;
        long start = System.nanoTime();
        totalExecutions.incrementAndGet();

        Source source = getOrCompileSource(jsCode);

        try (Context ctx = createContext(contextBinding)) {

            Value result = ctx.eval(source);

            long compileNanos = System.nanoTime() - start;
            totalCompileTime.addAndGet(compileNanos);

            return result == null ? null : converter.apply(result);

        } catch (PolyglotException e) {
            MSLogger.error("JS执行失败 [{}]: {}", e, jsCode, e.getMessage());
            return null;
        } catch (Exception e) {
            MSLogger.error("JS执行过程中出现意外错误 [{}]: {}", e, jsCode, e.getMessage());
            return null;
        }
    }


    /**
     * 执行数据目录下 JS 文件中的指定全局函数。
     *
     * @param scriptPath JS 文件路径（相对于数据目录）
     * @param functionName 要调用的全局函数名称
     * @param functionArguments 传递给 JS 函数的参数
     * @param converter 在 Context 关闭前将函数结果转换为业务值
     * @return 转换后的执行结果；参数无效、脚本加载或执行失败时返回 {@code null}
     */
    @Nullable
    public static <T> T executeFile(String scriptPath, String functionName, Function<Value, T> converter, Object... functionArguments) {
        if(scriptPath == null || scriptPath.isBlank()) {
            MSLogger.error("JS文件路径不能为空");
            return null;
        }
        if(functionName == null || functionName.isBlank()) {
            MSLogger.error("JS文件 {} 的入口函数名不能为空", scriptPath);
            return null;
        }
        long start = System.nanoTime();
        totalExecutions.incrementAndGet();

        try {
            Source source = getOrCompileFileSource(scriptPath);
            if(source == null) {
                MSLogger.error("JS文件无法加载或预热失败: {}", scriptPath);
                return null;
            }

            try (Context ctx = createContext(Map.of())) {
                ctx.eval(source);
                Value function = ctx.getBindings("js").getMember(functionName);
                if(function == null || !function.canExecute()) {
                    MSLogger.error("JS文件 {} 中不存在可执行入口: {}", scriptPath, functionName);
                    return null;
                }
                Value result = function.execute(functionArguments == null ? new Object[0] : functionArguments);
                long compileNanos = System.nanoTime() - start;
                totalCompileTime.addAndGet(compileNanos);

                return result == null ? null : converter.apply(result);
            }
        } catch (PolyglotException e) {
            MSLogger.error("JS文件执行失败 [{}]: {}", e, scriptPath, e.getMessage());
            return null;
        } catch (Exception e) {
            MSLogger.error("JS文件执行过程中出现意外错误 [{}]: {}", e, scriptPath, e.getMessage());
            return null;
        }
    }


    /**
     * 预编译一段JS代码，每次执行都会覆盖之前相同的代码结果
     * @param jsCode JS代码
     * @return 已预热的结果
     */
    @Nullable
    public static Source precompile(String jsCode) {
        if (jsCode == null || jsCode.isEmpty()) return null;

        String hash = sha256(jsCode);
        String key = hash + ":" + jsCode.length();

        try {
            Source source = Source.newBuilder("js", jsCode, "inline:" + key)
                    .cached(true)
                    .build();
            try (Context ctx = createContext(null)) {
                ctx.parse(source);
            }
            sourceCache.put(key, source);
            return source;
        } catch (IOException e) {
            MSLogger.error("解析 JS 代码失败: {}", e, jsCode);
            return null;
        } catch (PolyglotException e) {
            MSLogger.error("JS 代码预编译失败: {}", e, jsCode);
            return null;
        }
    }


    /**
     *  预编译一个JS文件，每次执行都会覆盖之前相同的路径结果
     * @param scriptPath JS文件路径
     * @return 已预热的结果
     */
    @Nullable
    public static Source precompileFile(String scriptPath) {
        if(scriptPath == null || scriptPath.isBlank()){
            return null;
        }

        File file = new File(FileUtils.getDataFolder(), scriptPath);
        if(!file.exists()){
            MSLogger.warn("JS 文件不存在: {}", scriptPath);
            return null;
        }

        String content;
        try {
            content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            MSLogger.error("读取 JS 文件失败: {}", e, scriptPath);
            return null;
        }

        String hash = sha256(scriptPath);
        String key = hash + ":" + scriptPath.length();

        try {
            Source source = Source.newBuilder("js", content, "file:" + key)
                    .cached(true)
                    .build();
            try (Context ctx = createContext(null)) {
                ctx.parse(source);
            }
            fileSourceCache.put(key, source);
            return source;
        } catch (IOException e) {
            MSLogger.error("解析 JS 文件失败: {}", e, scriptPath);
            return null;
        } catch (PolyglotException e) {
            MSLogger.error("JS 文件预编译失败: {}", e, scriptPath);
            return null;
        }
    }





    /**
     * JS 文件指定注解入口的解析结果。
     *
     * @param annotationValue 注解匹配规则第一个捕获组的值
     * @param functionName 注解下一行声明的函数名
     */
    public record AnnotatedParseResult(@NotNull String annotationValue, @NotNull String functionName) {
    }

    /**
     * 解析指定入口的结果
     * @param source
     * @param annotationPattern
     * @return
     */
    public static List<AnnotatedParseResult> parseEntryPoint(Source source, Pattern annotationPattern){
        List<AnnotatedParseResult> entries = new ArrayList<>();
        String[] lines = source.getCharacters().toString().split("\\R", -1);
        for(int index = 0; index < lines.length; index++){
            Matcher annotationMatcher = annotationPattern.matcher(lines[index]);
            if(!annotationMatcher.matches()) continue;

            String annotationValue;
            String functionName;

            String matchedValue = annotationMatcher.group(1);
            if(matchedValue == null || matchedValue.isBlank()){
                MSLogger.error("JS 文件 {} 第 {} 行匹配到的注解值为空: {}", source.getPath(), index + 1, annotationPattern.pattern());
                continue;
            }
            annotationValue = matchedValue.trim();
            if(index + 1 >= lines.length){
                MSLogger.error("JS 文件 {} 第 {} 行的注解缺少紧邻函数声明: {}", source.getPath(), index + 1, annotationPattern.pattern());
                continue;
            }

            Matcher functionMatcher = ANNOTATED_FUNCTION_PATTERN.matcher(lines[index + 1]);
            if(!functionMatcher.find()){
                MSLogger.error("JS 文件 {} 第 {} 行的注解必须紧邻 function 声明: {}", source.getPath(), index + 1, annotationPattern.pattern());
                continue;
            }
            functionName = functionMatcher.group(1);
            entries.add(new AnnotatedParseResult(annotationValue, functionName));
        }
        return entries;
    }


    /**
     * 创建具有通用脚本完整权限的独立 JavaScript 执行上下文。
     * <p>上下文已注入 {@link ServerConfig#JSImports} 和传入绑定对象，允许通过 {@code Java.type} 访问内部类。
     * 调用方必须在所属运行生命周期结束时关闭返回的上下文；其中产生的 {@link Value} 不可跨上下文或在关闭后保存使用。</p>
     *
     * @param contextBinding 需要注入到 JavaScript 全局作用域的运行期对象，可为 {@code null}
     * @return 已完成导入和绑定注入的独立上下文
     */
    @NotNull
    public static Context createContext(@Nullable Map<String, Object> contextBinding){
        Context context = buildContext();
        injectImports(context);
        injectBindings(context, contextBinding);
        return context;
    }


    public static Source getOrCompileFileSource(String scriptPath) {
        String hash = sha256(scriptPath);
        String key = hash + ":" + scriptPath.length();
        if(fileSourceCache.containsKey(key)) {
            return fileSourceCache.get(key);
        }
        return precompileFile(scriptPath);
    }


    public static Source getOrCompileSource(String jsCode) {
        String hash = sha256(jsCode);
        String key = hash + ":" + jsCode.length();
        if(sourceCache.containsKey(key)) {
            return sourceCache.get(key);
        }
        return precompile(jsCode);
    }

    /**
     * 创建一个全新的 Context，配置沙箱和默认绑定。
     */
    private static Context buildContext() {
        Context.Builder builder = Context.newBuilder("js")
                .engine(engine)
                .allowHostAccess(HostAccess.ALL)
                .allowHostClassLookup(className -> true)
                .allowNativeAccess(false)
                .allowCreateThread(false)
                .allowAllAccess(false);
        return builder.build();
    }

    //注入内置的对象
    private static void injectImports(Context ctx) {
        Value bindings = ctx.getBindings("js");

        //遍历 JSImports 将每个类名作为对象注入到 JS 全局作用域
        for(Map.Entry<String, String> entry : ServerConfig.JSImports.entrySet()){
            String shortName = entry.getKey();   //例如 "ConversationManager"
            String className = entry.getValue(); //例如 "org.qiuhua.server.module.conversation.ConversationManager"

            try{
                //通过 GraalVM 的 Java.type 功能获取 Java 类对象
                Value javaClass = ctx.eval("js", "Java.type('" + className + "')");

                //将类对象绑定到短名称，脚本可直接使用 ConversationManager.someStaticMethod()
                bindings.putMember(shortName, javaClass);

            }catch (Exception e){
                MSLogger.error("导入失败: {} -> {}", e, shortName, className);
            }
        }
    }





    /**
     * 注入绑定的 Java 对象，并进行安全校验。
     */
    private static void injectBindings(Context ctx, Map<String, Object> contextBinding) {
        if (contextBinding == null || contextBinding.isEmpty()) return;

        Value bindings = ctx.getBindings("js");
        for (Map.Entry<String, Object> entry : contextBinding.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            bindings.putMember(key, value);
        }
    }

    /**
     * SHA-256 哈希工具。
     */
    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 不可用", e);
        }
    }




    public static void shutdown() {
        engine.close();
        sourceCache.clear();
        fileSourceCache.clear();
    }

}
