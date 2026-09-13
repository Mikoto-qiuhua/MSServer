package org.qiuhua.server.module.itemlib.config;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

/**
 * 全局节点目录加载器。
 */
public class GlobalSectionsFileConfig implements IConfig {

    /**
     * 重载全局节点配置。
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 释放示例文件并加载全局节点配置。
     */
    @Override
    public void load() {
        //如果文件夹不在 才生成
        if (!(new File(FileUtils.getDataFolder() , "itemlib/globalsections").exists())){
            FileUtils.saveResource("itemlib/globalsections/example.yml", false);
        }
        ItemManager.globalSections.clear();
        Map<String, YamlConfiguration> configurations = FileUtils.loadFiles("itemlib/globalsections");
        configurations.forEach(this::loadConfiguration);
        MSLogger.info("物品库全局节点配置加载 {} 个", ItemManager.globalSections.size());
 
    }

    private void loadConfiguration(String fileId, YamlConfiguration configuration) {
        for (String id : configuration.getKeys(false)) {
            if ("attributes".equals(id) || "skill".equals(id) || id.startsWith("skill.")) {
                MSLogger.warn("物品库全局节点 {} 为保留节点", id);
                continue;
            }
            if (ItemManager.globalSections.containsKey(id)) {
                MSLogger.warn("物品库全局节点ID {} 重复", id);
                continue;
            }
            try {
                ItemManager.globalSections.put(id, compileNodeDefinition(id, configuration.get(id)));
            } catch (RuntimeException exception) {
                MSLogger.error("物品库全局节点 {} 编译失败", exception, id);
            }
        }
    }

    private NodeDefinition compileNodeDefinition(String id, Object value) {
        if (value instanceof ConfigurationSection section) {
            String type = section.getString("type", null);
            if (type == null || type.isEmpty()) {
                throw new IllegalArgumentException("缺少 type");
            }
            return new NodeDefinition(id, type, copySection(section));
        }
        return new NodeDefinition(id, null, Map.of("value", copyValue(value)));
    }

    private Map<String, Object> copySection(ConfigurationSection section) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            result.put(key, copyValue(section.get(key)));
        }
        return result;
    }

    private Object copyValue(Object value) {
        if (value instanceof ConfigurationSection section) {
            return copySection(section);
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, nestedValue) -> result.put(String.valueOf(key), copyValue(nestedValue)));
            return Map.copyOf(result);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(this::copyValue).toList();
        }
        return value;
    }
}
