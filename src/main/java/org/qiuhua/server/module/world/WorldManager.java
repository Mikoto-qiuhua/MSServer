package org.qiuhua.server.module.world;


import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.module.world.command.WorldCommand;
import org.qiuhua.server.module.world.config.WorldConfigData;
import org.qiuhua.server.module.world.config.WorldFileConfig;
import org.qiuhua.server.module.world.instance.LOBBYWorldInstance;
import org.qiuhua.server.module.world.region.RegionTriggerRouter;
import org.qiuhua.server.module.world.ui.WorldMainUi;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class WorldManager {

    public final static ConcurrentHashMap<UUID, AbstractWorldInstance> allWorldInstanceMap = new ConcurrentHashMap<>();


    public static void init(){
        ConfigManager.loadConfig("world", "ui", new WorldMainUi());
        ConfigManager.loadConfig("world", "worlds", new WorldFileConfig());
        RegionTriggerRouter.init();
        new WorldCommand();
    }

    /**
     * 创建一个世界
     * @param worldConfigName
     */
    @Nullable
    public static AbstractWorldInstance createWorld(String worldConfigName){
        WorldConfigData worldConfigData = WorldFileConfig.allWorldConfigData.get(worldConfigName);
        if(worldConfigData == null){
            MSLogger.warn("未知的世界配置名称 {}", worldConfigName);
            return null;
        }
        return createWorld(worldConfigData);
    }

    @Nullable
    public static AbstractWorldInstance createWorld(WorldConfigData worldConfigData){
        WorldType worldType = worldConfigData.getWorldType();
        AbstractWorldInstance abstractWorldInstance = null;
        switch (worldType){
            case LOBBY -> abstractWorldInstance = new LOBBYWorldInstance(worldConfigData);
            case DUNGEON -> abstractWorldInstance = new DungeonWorldInstance(worldConfigData);
        }

        if(abstractWorldInstance == null){
            MSLogger.warn("暂未支持的世界类型 {}", worldType.toString());
            return null;
        }
        MinecraftServer.getInstanceManager().registerInstance(abstractWorldInstance);
        allWorldInstanceMap.put(abstractWorldInstance.getUuid(), abstractWorldInstance);
        MSLogger.debug("成功创建世界 {}", abstractWorldInstance.getDimensionName());
        return abstractWorldInstance;
    }


    /**
     * 获取世界配置
     * @param instance
     * @return
     */
    @Nullable
    public static WorldConfigData getWorldConfig(Instance instance){
        if(instance instanceof AbstractWorldInstance worldInstance){
            return worldInstance.getWorldConfigData();
        }
        return null;
    }



    /**
     * 删除一个世界
     * @param uuid
     */
    public static void remove(UUID uuid){
        AbstractWorldInstance abstractWorldInstance = allWorldInstanceMap.get(uuid);
        if(abstractWorldInstance != null){
            abstractWorldInstance.remove();
        }
    }



    /**
     * 获取一个指定UUID的世界对象
     * @param uuid
     * @return
     */
    @Nullable
    public static AbstractWorldInstance getWorld(UUID uuid){
        return allWorldInstanceMap.get(uuid);
    }

    /**
     * 获取一个空闲的世界
     * 没有空的就会创建一个新的
     * @return
     */
    @Nullable
    public static AbstractWorldInstance getIdleWorld(String worldConfigName){
        WorldConfigData worldConfigData = WorldFileConfig.allWorldConfigData.get(worldConfigName);
        if(worldConfigData == null){
            MSLogger.warn("未知的世界配置名称 {} 获取失败", worldConfigName);
            return null;
        }
        for(AbstractWorldInstance abstractWorldInstance : allWorldInstanceMap.values()){
            int playerAmount = abstractWorldInstance.getPlayers().size();
            if(abstractWorldInstance.getWorldState() == WorldState.ACTIVE && abstractWorldInstance.getWorldConfigData() == worldConfigData && playerAmount < worldConfigData.getPlayerMaxAmount()){
                return abstractWorldInstance;
            }
        }
        MSLogger.debug("未找到空闲世界,创建新世界 {}", worldConfigName);
        return createWorld(worldConfigData);
    }

    /**
     * 获取一个空闲的世界
     * 没有空的就会创建一个新的
     * @return
     */
    @Nullable
    public static AbstractWorldInstance getIdleWorld(WorldType worldType){
        for(Map.Entry<String, WorldConfigData> entry : WorldFileConfig.allWorldConfigData.entrySet()){
            WorldConfigData worldConfigData = entry.getValue();
            if(worldConfigData.getWorldType() == worldType){
                AbstractWorldInstance abstractWorldInstance = getIdleWorld(entry.getKey());
                if(abstractWorldInstance != null){
                    return abstractWorldInstance;
                }
            }
        }
        return null;
    }


}
