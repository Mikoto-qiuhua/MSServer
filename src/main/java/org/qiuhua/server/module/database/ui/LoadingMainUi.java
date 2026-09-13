package org.qiuhua.server.module.database.ui;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;

public class LoadingMainUi implements IConfig {


    /**
     * 界面对象
     */
    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;

    private static final String UI_ID = "Database:Loading";

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "database/ui.yml").exists())){
            FileUtils.saveResource("database/ui.yml", false);
        }
        config = FileUtils.loadFile("database/ui.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载数据加载界面UI | ID: " + UI_ID);

    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "database/ui.yml").exists())){
            FileUtils.saveResource("database/ui.yml", false);
        }
        config = FileUtils.loadFile("database/ui.yml");
        registerUi();
    }


    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);
        MSLogger.info("已注册数据加载界面UI | ID: " + UI_ID);
    }


    /**
     * 打开界面
     * @param rpgPlayer
     */
    public static void open(RPGPlayer rpgPlayer){
        arcartXUI.open(rpgPlayer, ()->{

        });
    }

    /**
     * 关闭界面
     * @param rpgPlayer
     */
    public static void close(RPGPlayer rpgPlayer){
        arcartXUI.close(rpgPlayer);
    }







}
