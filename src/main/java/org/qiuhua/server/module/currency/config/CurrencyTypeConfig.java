package org.qiuhua.server.module.currency.config;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.currency.CurrencyDefinition;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class CurrencyTypeConfig implements IConfig {

    public static final Map<String, CurrencyDefinition> definitions = new HashMap<>();

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        definitions.clear();
        if(!new File(FileUtils.getDataFolder(), "currency/currency.yml").exists()) {
            FileUtils.saveResource("currency/currency.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("currency/currency.yml");
        for(String key : config.getKeys(false)) {
            CurrencyDefinition currencyDefinition = new CurrencyDefinition(key, config.getConfigurationSection(key));
            definitions.put(key, currencyDefinition);
        }

        MSLogger.info("加载货币配置 {} 个", definitions.size());
    }

}
