package org.qiuhua.server.module.attribute.config;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class AttributeConfig implements IConfig {

    public static Map<String, VanillaAttributeConfig> vanillaAttributeConfigMap = new HashMap<>();


    @Override
    public void reload() {
        load();
    }

    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "attribute/config.yml").exists())){
            FileUtils.saveResource("attribute/config.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("attribute/config.yml");
        ConfigurationSection vanillaSection = config.getConfigurationSection("vanilla");
        for (String key : vanillaSection.getKeys(false)){
            vanillaAttributeConfigMap.put(key, new VanillaAttributeConfig(vanillaSection.getConfigurationSection(key), key));
        }

    }



    public static class VanillaAttributeConfig{

        /**
         * 属性值公式
         */
        private final PlaceholderDouble valuePlaceholder;

        /**
         * 是否关闭原版属性
         * true=开启 false=关闭
         */
        @Getter
        private final Boolean vanilla;

        /**
         * 原版的属性id
         */
        @Getter
        private final String attributeId;


        public VanillaAttributeConfig(ConfigurationSection config, String attributeId){
            this.valuePlaceholder = PlaceholderManager.doubleValue(
                    config.getString("value", "0"), 0.0);
            this.vanilla = config.getBoolean("vanilla",false);
            this.attributeId = attributeId;
        }

        /**
         * 计算结果
         * @param caster 施法者
         * @param variables 占位符变量
         * @return
         */
        public Double total(Entity caster, Map<String, Object> variables){
            return valuePlaceholder.get(caster, null, variables);
        }
    }

}
