package org.qiuhua.server.module.itemlib.config;

import java.io.File;
import java.util.Map;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.ui.ItemMainUi;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

/**
 * 物品定义目录加载器。
 */
public class ItemsFileConfig implements IConfig {

    /**
     * 重载物品定义配置。
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 释放示例文件并加载物品定义配置。
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "itemlib/items").exists())){
            FileUtils.saveResource("itemlib/items/example.yml", false);
        }
        ItemManager.items.clear();
        ItemMainUi.items.clear();
        Map<String, YamlConfiguration> configurations = FileUtils.loadFiles("itemlib/items");
        configurations.forEach(this::loadConfiguration);
        MSLogger.info("物品库物品加载 {} 个", ItemManager.items.size());
    }

    private void loadConfiguration(String fileId,
                                   YamlConfiguration configuration) {
        for (String id : configuration.getKeys(false)) {
            if (ItemManager.items.containsKey(id)) {
                MSLogger.warn("物品库物品ID {} 重复,本次将越过该配置读取", id);
                continue;
            }
            ConfigurationSection section = configuration.getConfigurationSection(id);
            if (section == null) {
                MSLogger.warn("物品库物ID {} 的配置节点无效", id);
                continue;
            }
            try {
                ItemDefinition definition = new ItemDefinition(id, section);
                definition.setDefaultItemStack(ItemManager.compileDefaultItem(definition));
                ItemManager.items.put(id, definition);
                ItemMainUi.addItemData(definition);

            } catch (RuntimeException exception) {
                MSLogger.error("物品库物品 {} 编译失败", exception, id);
            }
        }
    }




}
