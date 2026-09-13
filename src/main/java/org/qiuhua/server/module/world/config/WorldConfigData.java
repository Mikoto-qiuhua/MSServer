package org.qiuhua.server.module.world.config;

import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Chunk;
import org.qiuhua.server.base.entity.AbstractEntityCache;
import org.qiuhua.server.base.entity.cache.IEntityCache;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.utils.StringUtils;
import org.qiuhua.server.module.world.WorldManager;
import org.qiuhua.server.module.world.WorldType;
import org.qiuhua.server.module.world.region.RegionData;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.base.entity.cache.gson.EntityCacheSerializer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;


public class WorldConfigData {

    @Getter
    private final String path;

    /**
     * 这个世界的展示名称
     */
    @Getter
    private final String worldName;

    /**
     * 使用的世界加载器类型
     */
    @Getter
    private final WorldType worldType;


    /**
     * 是否自动加载
     * 启用后 开服的时候会加载一个世界
     */
    @Getter
    private final boolean autoLoad;

    /**
     * 世界的重生点位
     * 格式 x,y,z,yaw,pitch
     */
    @Getter
    private final Pos respawnPoint;

    /**
     * 自动加入的最大玩家上限
     * 通过邀请等加入则不受限制
     */
    @Getter
    private final Integer playerMaxAmount;

    /**
     * 世界的有效时间，当世界超过这个时间后会被列入待清理列表
     * -1则无限制 单位是秒
     */
    @Getter
    private final Integer validTime;



    /**
     * 自动卸载非玩家区块的时间
     * 到达这个时间后就会检查一次这个世界的情况
     * -1等于不卸载 单位是秒
     */
    @Getter
    private final Integer chuck_autoUnload;

    /**
     * 区块的有效时间 超过这个时间才会被列入卸载列表
     */
    @Getter
    private final Integer chuck_validTime;

    /**
     * 区域数据
     */
    @Getter
    private final Map<String, RegionData> regionDataMap = new HashMap<>();

    /**
     * 每个区块存储的实体列表
     */
    @Getter
    private final Map<AbstractWorldInstance.ChunkPoint, Map<UUID, AbstractEntityCache>> entityCacheMap = new HashMap<>();

    /**
     * 配置名称
     */
    @Getter
    private final String worldConfigName;

    public WorldConfigData(String path, String worldConfigName){
        WorldType worldType;
        this.worldConfigName = worldConfigName;
        this.path = path;

        YamlConfiguration config = FileUtils.loadFile(path + "/settings.yml");

        worldName = config.getString("WorldName");
        try {
            worldType = WorldType.valueOf(config.getString("WorldType"));
        } catch (IllegalArgumentException e) {
            worldType = WorldType.DEFAULT;
        }

        this.worldType = worldType;
        autoLoad = config.getBoolean("AutoLoad", false);
        respawnPoint = StringUtils.parsePosition(config.getString("RespawnPoint", ""));
        playerMaxAmount = config.getInt("PlayerMaxAmount");
        validTime = config.getInt("ValidTime", 3600);

        chuck_autoUnload = config.getInt("Chuck.autoUnload", 60);
        chuck_validTime = config.getInt("Chuck.validTime",600);


        //从单独的文件加载区域数据
        if((new File(FileUtils.getDataFolder() , path + "/region.yml").exists())){
            YamlConfiguration region = FileUtils.loadFile(path + "/region.yml");
            for(String key : region.getKeys(false)){
                ConfigurationSection section = region.getConfigurationSection(key);
                RegionData regionData = new RegionData(key, section);
                regionDataMap.put(key, regionData);
            }
        }else {
            MSLogger.debug("世界 {} 未拥有region.yml配置", path);
        }

        //从单独的文件加载实体缓存
        if((new File(FileUtils.getDataFolder() , path + "/entities.json").exists())){
            entityCacheMap.putAll(EntityCacheSerializer.loadEntityCache(new File(path + "/entities.json")));
        }else {
            MSLogger.debug("世界 {} 未拥有entities.json配置", path);
        }

        //如果开启了自动加载 则直接创建一个世界
        if(autoLoad){
            WorldManager.createWorld(this);
        }
    }


    /**
     * 获取总共有多少个实体缓存
     * @return
     */
    public int getEntityCacheSize(){
        return entityCacheMap.values().stream()
                .mapToInt(Map::size)
                .sum();
    }


    /**
     * 保存实体缓存数据
     */
    public void saveEntityCache(){
        EntityCacheSerializer.saveEntityCache(entityCacheMap, new File(path + "/entities.json"));
    }


    /**
     * 实体是否被记录
     * @param entity
     * @return
     */
    public boolean isRecord(Entity entity){
        //只有可缓存的实体才需要检查
        if(!(entity instanceof IEntityCache)){
            return false;
        }

        Chunk chunk = entity.getChunk();
        if (chunk == null) return false;

        AbstractWorldInstance.ChunkPoint chunkPoint = new AbstractWorldInstance.ChunkPoint(chunk.getChunkX(), chunk.getChunkZ());
        Map<UUID, AbstractEntityCache> chunkCache = entityCacheMap.get(chunkPoint);

        return chunkCache != null && chunkCache.containsKey(entity.getUuid());
    }



    /**
     * 记录实体到缓存
     * @param entity 要缓存的实体（必须实现 IEntityCache）
     * @return true 如果添加成功，false 如果实体不可缓存
     */
    public void recordEntity(Entity entity) {
        if(entity instanceof IEntityCache entityCache) {
            Chunk chunk = entity.getChunk();
            if(chunk == null) return;

            AbstractWorldInstance.ChunkPoint chunkPoint =
                    new AbstractWorldInstance.ChunkPoint(chunk.getChunkX(), chunk.getChunkZ());

            // 获取或创建该chunk的实体Map
            Map<UUID, AbstractEntityCache> entityMap = entityCacheMap.computeIfAbsent(
                    chunkPoint,
                    k -> new ConcurrentHashMap<>()
            );

            AbstractEntityCache cache = entityCache.getEntityCache();
            if(cache == null){
                MSLogger.warn("实体 {} 未配置 getEntityCache 方法的返回值");
                return;
            }
            entityMap.put(entity.getUuid(), entityCache.getEntityCache());
            MSLogger.debug("世界配置 {} 成功保存实体 {},当前数量 {}", worldConfigName, entity.getUuid(), getEntityCacheSize());
        }
    }





    /**
     * 移除记录的实体
     * @param entity
     */
    public void removeRecordEntity(Entity entity){
        if(entity instanceof IEntityCache){
            Chunk chunk = entity.getChunk();
            if(chunk == null) return;
            AbstractWorldInstance.ChunkPoint chunkPoint = new AbstractWorldInstance.ChunkPoint(chunk.getChunkX(), chunk.getChunkZ());
            Map<UUID, AbstractEntityCache> entityMap = entityCacheMap.get(chunkPoint);
            if (entityMap == null) return;
            //移除实体
            entityMap.remove(entity.getUuid());
            //如果该chunk的Map为空则清理
            if(entityMap.isEmpty()) {
                entityCacheMap.remove(chunkPoint);
            }
            MSLogger.debug("世界配置 {} 成功移除实体 {},当前数量 {}", worldConfigName, entity.getUuid(), getEntityCacheSize());
        }
    }

    /**
     * 移除记录的实体
     * @param uuid
     */
    public void removeRecordEntity(UUID uuid){
        // 遍历所有chunk
        Iterator<Map.Entry<AbstractWorldInstance.ChunkPoint, Map<UUID, AbstractEntityCache>>> chunkIterator = entityCacheMap.entrySet().iterator();

        while (chunkIterator.hasNext()) {
            Map.Entry<AbstractWorldInstance.ChunkPoint, Map<UUID, AbstractEntityCache>> chunkEntry = chunkIterator.next();
            Map<UUID, AbstractEntityCache> entityMap = chunkEntry.getValue();

            //如果找到并移除了实体
            if(entityMap.remove(uuid) != null) {
                //如果该chunk的Map变为空，则移除这个chunk的条目
                if(entityMap.isEmpty()) {
                    chunkIterator.remove();
                }
                MSLogger.debug("世界配置 {} 成功移除实体 {} 剩余 {}", worldConfigName, uuid, getEntityCacheSize());
                return;
            }
        }
    }


}
