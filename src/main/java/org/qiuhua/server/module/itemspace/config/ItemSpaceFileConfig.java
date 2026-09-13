package org.qiuhua.server.module.itemspace.config;

import net.minestom.server.MinecraftServer;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class ItemSpaceFileConfig implements IConfig {

    public final static Map<String, ItemSpaceConfigData> allItemSpaceConfig = new HashMap<>();

    @Override
    public void reload() {
        load();
    }

    @Override
    public void load(){
        allItemSpaceConfig.clear();
        //如果文件夹不在 才生成
        if (!(new File(FileUtils.getDataFolder() , "itemspace/spaces/示例空间.yml").exists())){
            FileUtils.saveResource("itemspace/spaces/示例空间.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("itemspace/spaces");
        map.forEach((key, config) -> {
            if(allItemSpaceConfig.containsKey(key)){
                MSLogger.warn("出现了重名的空间配置 {},本次将越过该配置读取", key);
                return;
            }
            ItemSpaceConfigData itemSpaceConfigData = new ItemSpaceConfigData(key, config);
            allItemSpaceConfig.put(key, itemSpaceConfigData);
        });
        MSLogger.info("加载物品空间 {} 个", map.size());
    }


    /**
     * 更新玩家数据
     * 将未知的空间移除
     */
    private void updatePlayerData(){
        MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(player -> {
            RPGPlayer rpgPlayer = (RPGPlayer) player;
            List<UUID> removeList = new ArrayList<>();
            rpgPlayer.getItemSpaceMap().values().forEach(itemSpaceData -> {
                if(!allItemSpaceConfig.containsKey(itemSpaceData.getItemSpaceConfigData().getId())){
                    removeList.add(itemSpaceData.getSpaceUUID());
                    MSLogger.warn(rpgPlayer, "{} 物品空间出现了未知的配置ID {}", itemSpaceData.getSpaceUUID(), itemSpaceData.getItemSpaceConfigData().getId());
                }
            });

        });

    }







}
