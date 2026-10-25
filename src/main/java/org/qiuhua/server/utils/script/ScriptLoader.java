package org.qiuhua.server.utils.script;

import lombok.Getter;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;

/**
 * 扫描脚本目录、解析 {@link ScriptFile} 并按 {@link ScriptType} 建立入口索引的加载器。
 *
 * <p>加载器保存可复用的源码和入口定义，不创建 GraalVM Context。每个运行时应根据这些定义创建自己的 Context，
 * 从而让脚本状态归属于对应的运行时作用域。</p>
 */
public class ScriptLoader {


    /**
     * 要扫描的脚本目录路径，通常相对于服务器数据目录。
     */
    private final String scriptFolderPath;

    /**
     * 成功加载的脚本文件，按相对路径字典序排列。
     */
    @Getter
    private final List<ScriptFile> scriptFileList = new ArrayList<>();


    /** 按脚本类型缓存的入口定义；每项同时保留其来源文件和函数定义。 */
    private final EnumMap<ScriptType, List<ScriptFunctionEntry>> functionsByType = new EnumMap<>(ScriptType.class);

    /**
     * 创建加载器并立即扫描指定目录。
     *
     * <p>目录不存在时加载器保持为空；目录遍历失败或单个脚本无法解析时会记录日志并跳过相应内容。</p>
     *
     * @param scriptFolderPath 脚本目录路径，通常相对于服务器数据目录
     */
    public ScriptLoader(String scriptFolderPath) {
        this.scriptFolderPath = scriptFolderPath;
        loadScripList();
    }

    /**
     * 递归扫描脚本目录并构建脚本文件列表和按类型索引。
     *
     * <p>只加载扩展名大小写完全匹配 {@code .js} 的普通文件，并按规范化后的相对路径排序。无法构造的单个脚本会被跳过；
     * 目录遍历发生 I/O 错误时则跳过整个目录。</p>
     */
    private void loadScripList(){
        Path scriptFolderPath = new File(FileUtils.getDataFolder(), this.scriptFolderPath).toPath();
        if(!Files.isDirectory(scriptFolderPath)) return;

        List<Path> scriptPaths;
        //递归查找所有 JavaScript 文件，并按统一的相对路径顺序加载。
        try(var stream = Files.walk(scriptFolderPath)){
            scriptPaths = stream.filter(path -> Files.isRegularFile(path) && path.getFileName().toString().endsWith(".js"))
                    .sorted(Comparator.comparing(path -> scriptFolderPath.relativize(path).toString().replace('\\', '/')))
                    .toList();
        } catch (IOException e) {
            MSLogger.error("读取 {} 脚本目录失败,跳过全部脚本", e, scriptFolderPath);
            return;
        }

        for(Path scriptPath : scriptPaths){
            String filePath = FileUtils.getDataFolder().toPath().relativize(scriptPath).toString().replace('\\', '/');
            try{
                ScriptFile scriptFile = new ScriptFile(filePath);

                for(ScriptFile.ScriptFunction function : scriptFile.getFunctions().values()) {
                    if(function.type() == null) {
                        continue;
                    }
                    functionsByType.computeIfAbsent(function.type(), key -> new ArrayList<>()).add(new ScriptFunctionEntry(scriptFile, function));
                }

                scriptFileList.add(scriptFile);
            }catch (IllegalArgumentException e){
                MSLogger.error("脚本 {} 加载失败,跳过该文件", e, filePath);
            }
        }

    }


    /**
     * 汇总所有已识别的脚本入口。
     *
     * <p>返回新建列表，不会暴露或修改按类型保存的列表；顺序按 {@link ScriptType} 枚举顺序及各类型的加载顺序排列。</p>
     *
     * @return 当前加载器中全部有效类型的入口定义
     */
    public List<ScriptFunctionEntry> getAllFunctionEntries() {
        List<ScriptFunctionEntry> scriptFunctionEntries = new ArrayList<>();
        functionsByType.values().forEach(scriptFunctionEntries::addAll);
        return scriptFunctionEntries;
    }


    /**
     * 获取指定脚本类型的入口定义。
     *
     * <p>类型没有入口时返回空列表。存在入口时返回加载器内部的缓存列表，调用方应将其视为只读。</p>
     *
     * @param type 要查找的脚本类型
     * @return 对应类型的入口列表；没有入口时为空
     */
    public List<ScriptFunctionEntry> getFunctions(ScriptType type) {
        return functionsByType.getOrDefault(type, List.of());
    }


    /** 一个已解析的脚本入口，以及包含该入口的源文件。 */
    public record ScriptFunctionEntry(ScriptFile scriptFile, ScriptFile.ScriptFunction function){

    }






}
