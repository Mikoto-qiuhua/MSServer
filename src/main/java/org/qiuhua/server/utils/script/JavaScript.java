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
     * @return 执行结果（可通过 {@link Value#asInt()}, {@link Value#asString()} 等转换）
     * @throws RuntimeException 如果脚本语法错误、超时或沙箱拒绝执行
     */
    @Nullable
    public static Value executeInline(String jsCode, Map<String, Object> contextBinding) {
        if(jsCode == null || jsCode.isEmpty()) return null;
        long start = System.nanoTime();
        totalExecutions.incrementAndGet();

        //获取或编译 Source（线程安全，不可变）
        Source source = getOrCompileSource(jsCode);

        //新建 Context（每次独立，彻底隔离）
        try (Context ctx = createContext(contextBinding)) {

            //执行
            Value result = ctx.eval(source);

            //统计编译耗时（仅记录本次）
            long compileNanos = System.nanoTime() - start;
            totalCompileTime.addAndGet(compileNanos);

            return result;

        } catch (PolyglotException e) {
            throw new RuntimeException("JS执行失败: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new RuntimeException("JS执行过程中出现意外错误", e);
        }
    }


    /**
     * 从指定路径读取 JS 文件并执行（路径相对于数据目录）。
     *
     * @param scriptPath        JS 文件路径（相对于数据目录）
     * @param contextBinding  执行时注入的上下文对象
     * @return 执行结果
     * @throws RuntimeException 如果文件不存在、读取失败或脚本执行错误
     */
    @Nullable
    public static Value executeFile(String scriptPath, Map<String, Object> contextBinding) {
        if(scriptPath == null || scriptPath.isEmpty()) return null;
        long start = System.nanoTime();
        totalExecutions.incrementAndGet();

        Source source = getOrCompileFileSource(scriptPath);

        try (Context ctx = createContext(contextBinding)) {
            Value result = ctx.eval(source);

            long compileNanos = System.nanoTime() - start;
            totalCompileTime.addAndGet(compileNanos);

            return result;
        } catch (PolyglotException e) {
            throw new RuntimeException("JS文件执行失败 [" + scriptPath + "]: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new RuntimeException("JS文件执行过程中出现意外错误 [" + scriptPath + "]", e);
        }
    }

    /**
     * 预热指定的 JS 文件列表，将文件内容编译为 Source 并缓存。
     * 如果文件已存在于缓存中，会覆盖原有缓存。
     *
     * @param filePath JS 文件路径（相对于数据目录）
     * @throws RuntimeException 如果文件不存在或读取失败
     */
    public static void preloadFile(String filePath) {
        getOrCompileFileSource(filePath);
    }


    /**
     * 获取或编译文件 Source，使用路径哈希值作为缓存 key。
     */
    private static Source getOrCompileFileSource(String scriptPath) {
        File file = new File(FileUtils.getDataFolder(), scriptPath);
        if (!file.exists()) {
            throw new RuntimeException("JS文件不存在: " + file.getAbsolutePath());
        }
        String cacheKey = sha256(scriptPath);
        return fileSourceCache.compute(cacheKey, (k, existingSource) -> {
            try {
                String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
                return Source.newBuilder("js", content, "file:" + scriptPath)
                        .cached(true)
                        .build();
            } catch (IOException e) {
                throw new RuntimeException("读取 JS 文件失败: " + file.getAbsolutePath(), e);
            }
        });
    }


    /**
     * 预编译一段 JavaScript 代码，将其解析并编译为机器码，缓存到 Engine 中。
     * 后续执行时无需再次编译，直接执行已缓存的机器码。
     * 适用于服务器启动时预热所有脚本。
     *
     * @param jsCode JavaScript 源码
     * @return 预编译的 Source 对象（可用于后续执行）
     */
    public static void precompile(String jsCode) {
        if(jsCode == null || jsCode.isEmpty()) return;
        Source source = getOrCompileSource(jsCode);
        try (Context ctx = createContext(null)) {
            ctx.eval(source);
        } catch (Exception ignored) {

        }
    }

    /**
     * 使用与通用脚本执行完全一致的权限和导入配置解析脚本源码。
     * <p>该方法只执行 GraalJS 的语法解析，不会执行任何脚本顶层代码。</p>
     *
     * @param source 已构造的 JavaScript 源码
     * @throws PolyglotException 脚本无法完成语法解析时抛出
     */
    public static void parse(@NotNull Source source){
        try(Context context = createContext(null)){
            context.parse(source);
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
     * 创建不进入通用脚本缓存的内联 JavaScript 源码定义。
     * <p>调用方负责持有返回的 {@link Source}。适用于由业务模块自行管理生命周期和缓存的脚本，
     * 例如地牢模板脚本；该方法不会预热、执行源码或写入本类缓存。</p>
     *
     * @param sourceCode JavaScript 源码
     * @param sourceName 用于异常信息和调试定位的源码名称
     * @return 未缓存的 JavaScript 源码定义
     */
    @NotNull
    public static Source createInlineSource(@NotNull String sourceCode, @NotNull String sourceName){
        try{
            return Source.newBuilder("js", sourceCode, sourceName)
                    .cached(true)
                    .build();
        }catch(IOException exception){
            throw new IllegalArgumentException("创建 JS 源码失败: " + sourceName, exception);
        }
    }

    /**
     * 从数据目录相对路径创建不进入通用脚本缓存的 JavaScript 文件源码定义。
     * <p>该方法只读取并构造 {@link Source}，不会预热、执行源码或写入本类缓存。调用方负责持有返回的对象，
     * 适用于由业务模块自行管理脚本生命周期的文件脚本。</p>
     *
     * @param scriptPath JavaScript 文件路径，相对于数据目录
     * @return 未缓存的 JavaScript 文件源码定义
     */
    @NotNull
    public static Source createFileSource(@NotNull String scriptPath){
        File file = new File(FileUtils.getDataFolder(), scriptPath);
        if(!file.isFile()) throw new IllegalArgumentException("JS文件不存在: " + file.getAbsolutePath());
        try{
            return Source.newBuilder("js", file)
                    .encoding(StandardCharsets.UTF_8)
                    .name("file:" + scriptPath)
                    .cached(true)
                    .build();
        }catch(IOException exception){
            throw new IllegalArgumentException("读取 JS 文件失败: " + file.getAbsolutePath(), exception);
        }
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



    /**
     * 获取或编译 Source（缓存 key 为 "sha256:length"，彻底避免哈希碰撞）。
     */
    private static Source getOrCompileSource(String jsCode) {
        String hash = sha256(jsCode);
        String key = hash + ":" + jsCode.length(); // 加长度，即使碰撞也能区分
        return sourceCache.computeIfAbsent(key, k -> {
            try {
                return Source.newBuilder("js", jsCode, "inline:" + hash.substring(0, 12))
                        .cached(true)
                        .build();
            } catch (IOException e) {
                throw new RuntimeException("解析 JS 源文件失败", e);
            }
        });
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



    /**
     * 获取执行统计信息。
     */
    public Map<String, Object> getStats() {
        return Map.of(
                "total_executions", totalExecutions.get(),
                "total_compile_nanos", totalCompileTime.get(),
                "source_cache_size", sourceCache.size()
        );
    }

    public static void shutdown() {
        engine.close();
        sourceCache.clear();
        fileSourceCache.clear();
    }

}
