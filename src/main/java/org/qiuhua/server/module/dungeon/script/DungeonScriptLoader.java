package org.qiuhua.server.module.dungeon.script;

import org.graalvm.polyglot.Source;
import org.qiuhua.server.module.dungeon.template.DungeonScriptType;
import org.qiuhua.server.module.world.config.WorldConfigData;
import org.qiuhua.server.module.world.config.WorldFileConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 地牢模板脚本加载器。
 * <p>负责扫描模板脚本目录、解析脚本注解、校验注解函数并构建模板脚本定义。</p>
 */
public class DungeonScriptLoader {

    /**
     * 单个带注解地牢脚本函数的解析定义。
     *
     * @param functionName JavaScript 函数名称
     * @param type 注解对应的脚本事件类型
     * @param regionId 区域事件绑定的区域 ID；非区域事件为 {@code null}
     * @param filePath 函数所属脚本文件的数据目录相对路径
     */
    public record DungeonScriptFunction(String functionName, DungeonScriptType type, String regionId, String filePath) {
    }

    /**
     * 单个模板脚本文件的源码及其注解函数定义。
     *
     * @param filePath 脚本文件的数据目录相对路径
     * @param source 已完成语法解析的 JavaScript 源码
     * @param functions 当前脚本文件声明的注解函数列表
     */
    public record DungeonScriptFile(String filePath, Source source, List<DungeonScriptFunction> functions) {
    }

    /**
     * 地牢模板已加载的全部脚本文件定义。
     *
     * @param files 按相对路径稳定排序的脚本文件列表
     */
    public record DungeonScriptTemplate(List<DungeonScriptFile> files) {
    }

    /**
     * 匹配脚本注解行，并提取注解名称和可选的区域 ID。
     */
    private static final Pattern ANNOTATION_PATTERN = DungeonScriptType.createAnnotationPattern();

    /**
     * 匹配注解下一行的普通 JavaScript 函数定义，并提取函数名称。
     */
    private static final Pattern FUNCTION_PATTERN = Pattern.compile("^\\s*function\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\(");

    /**
     * 加载指定地牢模板目录中的全部脚本文件。
     * <p>脚本会按相对路径稳定排序，并在返回模板定义前完成语法、注解和区域引用校验。</p>
     *
     * @param templateId 地牢模板 ID
     * @param worldConfigId 模板所使用的世界配置，用于校验区域注解引用
     * @return 已加载的模板脚本定义；脚本目录不存在时返回空定义
     */
    public static DungeonScriptTemplate load(String templateId, String worldConfigId){
        WorldConfigData worldConfigData = WorldFileConfig.allWorldConfigData.get(worldConfigId);
        if(worldConfigData == null){
            MSLogger.warn("地牢模板 {} 使用了未知的世界配置", templateId, worldConfigId);
            return new DungeonScriptTemplate(List.of());
        }

        // 地牢模板脚本目录相对于服务端数据目录。
        Path scriptsPath = new File(FileUtils.getDataFolder(), "dungeon/templates/" + templateId + "/script").toPath();
        if(!Files.isDirectory(scriptsPath)) return new DungeonScriptTemplate(List.of());
        try{
            List<Path> scriptPaths;
            // 递归查找所有 JavaScript 文件，并按统一的相对路径顺序加载。
            try(var stream = Files.walk(scriptsPath)){
                scriptPaths = stream.filter(path -> Files.isRegularFile(path) && path.getFileName().toString().endsWith(".js"))
                        .sorted(Comparator.comparing(path -> scriptsPath.relativize(path).toString().replace('\\', '/')))
                        .toList();
            }
            Set<String> functionNames = new HashSet<>();
            List<DungeonScriptFile> files = new ArrayList<>();
            for(Path scriptPath : scriptPaths){
                String filePath = FileUtils.getDataFolder().toPath().relativize(scriptPath).toString().replace('\\', '/');
                try{
                    // 使用数据目录相对路径创建脚本源码，便于错误信息定位和运行时复用。
                    Source source = JavaScript.createFileSource(filePath);
                    // 只进行语法解析，不执行脚本顶层代码；顶层代码由每局运行时执行。
                    JavaScript.parse(source);
                    List<DungeonScriptFunction> functions = parseFunctions(filePath, Files.readAllLines(scriptPath), worldConfigData, functionNames);
                    files.add(new DungeonScriptFile(filePath, source, List.copyOf(functions)));
                }catch(RuntimeException | IOException exception){
                    MSLogger.error("地牢模板 {} 脚本 {} 加载失败,跳过该文件", exception, templateId, filePath);
                }
            }
            return new DungeonScriptTemplate(List.copyOf(files));
        }catch(IOException exception){

            MSLogger.error("读取地牢模板 {} 脚本目录失败,跳过全部脚本", exception, templateId);
            return new DungeonScriptTemplate(List.of());
        }
    }

    /**
     * 解析单个脚本文件中的注解函数，并检查模板范围内的函数名称唯一性。
     *
     * @param filePath 脚本文件的数据目录相对路径
     * @param lines 脚本文件的全部文本行
     * @param worldConfigData 模板所使用的世界配置
     * @param functionNames 当前模板已经登记的注解函数名称集合
     * @return 当前文件声明的脚本函数列表；文件存在重复函数名时返回 {@code null}
     */
    private static List<DungeonScriptFunction> parseFunctions(String filePath, List<String> lines, WorldConfigData worldConfigData, Set<String> functionNames){
        List<DungeonScriptFunction> functions = new ArrayList<>();
        for(int index = 0; index < lines.size(); index++){
            Matcher annotationMatcher = ANNOTATION_PATTERN.matcher(lines.get(index));
            if(!annotationMatcher.matches()) continue;
            // 注解只对紧邻的下一行生效，空行或其他代码都会使脚本定义无效。
            if(index + 1 >= lines.size()){
                MSLogger.warn("地牢脚本 {} 注解 {} 缺少紧邻函数,跳过注解", filePath, index + 1);
                continue;
            }
            Matcher functionMatcher = FUNCTION_PATTERN.matcher(lines.get(index + 1));
            if(!functionMatcher.find()){
                MSLogger.warn("地牢脚本 {} 注解 {} 必须紧邻函数定义,跳过注解", filePath, index + 1);
                continue;
            }

            // 使用枚举统一解析脚本注解名称。
            DungeonScriptType type = DungeonScriptType.parse(annotationMatcher.group(1));
            if(type == null) continue;
            String regionId = annotationMatcher.group(2);
            if(!validateRegionAnnotation(type, regionId, worldConfigData, filePath, index + 1)) continue;
            String functionName = functionMatcher.group(1);

            // 函数名称是模板内的全局标识，不能在不同脚本文件中重复。
            if(!functionNames.add(functionName)){
                MSLogger.warn("地牢模板脚本 {} 存在重复注解函数名,跳过函数 {}", filePath, functionName);
                continue;
            }
            functions.add(new DungeonScriptFunction(functionName, type, regionId, filePath));
        }
        return functions;
    }

    /**
     * 校验区域注解的区域 ID 和非区域注解的参数约束。
     *
     * @param type 脚本函数类型
     * @param regionId 注解提供的区域 ID
     * @param worldConfigData 模板所使用的世界配置
     * @param filePath 脚本文件路径
     * @param lineNumber 函数定义所在的行号
     */
    private static boolean validateRegionAnnotation(DungeonScriptType type, String regionId, WorldConfigData worldConfigData, String filePath, int lineNumber){
        boolean regionType = type == DungeonScriptType.REGION_ENTER || type == DungeonScriptType.REGION_LEAVE;
        // 区域事件必须指定区域，生命周期和实体事件不能携带区域参数。
        if(regionType && (regionId == null || regionId.isEmpty())){
            MSLogger.warn("区域脚本 {} 注解必须指定区域ID,跳过注解 {}", filePath, lineNumber);
            return false;
        }
        if(!regionType && regionId != null){
            MSLogger.warn("非区域脚本 {} 注解不能指定区域ID,跳过注解 {}", filePath, lineNumber);
            return false;
        }

        // 区域 ID 必须存在于当前地牢地图使用的世界区域配置中。
        if(regionType && !worldConfigData.getRegionDataMap().containsKey(regionId)){
            MSLogger.warn("地牢脚本 {} 引用了不存在的区域 {},跳过注解 {}", filePath, regionId, lineNumber);
            return false;
        }
        return true;
    }

}
