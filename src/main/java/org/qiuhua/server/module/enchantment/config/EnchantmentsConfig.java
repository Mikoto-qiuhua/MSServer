package org.qiuhua.server.module.enchantment.config;

import net.minestom.server.MinecraftServer;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.enchantment.EnchantmentDefinition;
import org.qiuhua.server.module.enchantment.EnchantmentManager;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;

public class EnchantmentsConfig implements IConfig {


    /**
     * 重载配置
     */
    @Override
    public void reload() {
        MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(EnchantmentManager::updateEnchantment);
        load();
        MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(EnchantmentManager::updateEnchantment);
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        EnchantmentManager.enchantments.clear();
        //如果文件夹不在 才生成
        if(!(new File(FileUtils.getDataFolder() , "enchantment").exists())){
            FileUtils.saveResource("enchantment/enchantments.yml", false);
            FileUtils.saveResource("enchantment/script/示例附魔脚本.js", false);
        }
        YamlConfiguration config = FileUtils.loadFile("enchantment/enchantments.yml");
        for(String enchantmentId : config.getKeys(false)) {
            EnchantmentDefinition enchantmentDefinition = new EnchantmentDefinition(enchantmentId, config.getConfigurationSection(enchantmentId));
            EnchantmentManager.enchantments.put(enchantmentId, enchantmentDefinition);
        }
        MSLogger.info("加载附魔 {} 个",  EnchantmentManager.enchantments.size());
    }

}
