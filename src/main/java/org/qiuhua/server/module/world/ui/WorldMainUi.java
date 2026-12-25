package org.qiuhua.server.module.world.ui;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Chunk;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.base.entity.AbstractEntityCache;
import org.qiuhua.server.base.entity.cache.IEntityCache;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.module.furniture.entity.FurnitureModelEntity;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.world.WorldManager;
import org.qiuhua.server.module.world.config.WorldConfigData;
import org.qiuhua.server.module.world.config.WorldFileConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class WorldMainUi implements IConfig {

    private final String UI_ID = "WorldManager:Main";

    /**
     * 界面对象
     */
    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "worlds/ui.yml").exists())){
            FileUtils.saveResource("worlds/ui.yml", false);
        }
        config = FileUtils.loadFile("worlds/ui.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载世界管理界面UI | ID: {}", UI_ID);
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "worlds/ui.yml").exists())){
            FileUtils.saveResource("worlds/ui.yml", false);
        }
        config = FileUtils.loadFile("worlds/ui.yml");
        registerUi();
    }


    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);
        //回调函数 包处理
        arcartXUI.registerCallBack(CallBackType.PACKET, callData -> {
            //包头
            String identifier = callData.getIdentifier();
            //数据合集
            List<String> data = callData.getData();
            Player player = callData.getPlayer();
            if(data.isEmpty()) return;
            MSLogger.debug("{} 收到包 {} | {}", UI_ID, identifier, data);
            if(player instanceof RPGPlayer rpgPlayer){
                //玩家登入且数据加载完成后才能执行
                if(rpgPlayer.getPlayerState() != PlayerState.Ready) return;
                switch (identifier){
                    //保存当前区块
                    case "saveChunk":
                        if(data.size() == 1 && rpgPlayer.hasPermission("worldsystem.ui.saveChunk")){
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if(abstractWorldInstance != null && rpgPlayer.getInstance() == abstractWorldInstance){
                                abstractWorldInstance.saveChunkToStorage(rpgPlayer.getChunk());
                            }
                        }
                        break;
                    //删除指定世界
                    case "removeWorld":
                        if(data.size() == 1 && rpgPlayer.hasPermission("worldsystem.ui.removeWorld")){
                            WorldManager.remove(UUID.fromString(data.getFirst()));
                            open(rpgPlayer);
                        }
                        break;
                    //tp到指定位置
                    case "teleport":
                        if(data.size() == 4 && rpgPlayer.hasPermission("worldsystem.ui.teleport")){
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if(abstractWorldInstance == null) break;
                            Pos pos = new Pos(Double.parseDouble(data.get(1)), Double.parseDouble(data.get(2)), Double.parseDouble(data.get(3)));
                            if(rpgPlayer.getInstance() == abstractWorldInstance){
                                abstractWorldInstance.loadOptionalChunk(pos).thenAccept(chunk -> {
                                    if(chunk != null){
                                        rpgPlayer.teleport(pos);
                                    }
                                });
                            }else {
                                rpgPlayer.setInstance(abstractWorldInstance, pos);
                            }
                        }
                        break;
                    //切换到指定配置
                    case "switchYml":
                        if(data.size() == 1){
                            sendWorldListPacket(rpgPlayer, data.getFirst());
                        }
                        break;
                    //切换到指定世界
                    case "switchWorldInfo":
                        if(data.size() == 1){
                            sendWorldInfo(rpgPlayer, UUID.fromString(data.getFirst()));
                        }
                        break;
                    //创建一个指定世界
                    case "createWorld":
                        if(data.size() == 1 && rpgPlayer.hasPermission("worldsystem.ui.createWorld")){
                            AbstractWorldInstance abstractWorldInstance = WorldManager.createWorld(data.getFirst());
                            if(abstractWorldInstance != null){
                                sendWorldListPacket(rpgPlayer, data.getFirst());
                                sendWorldInfo(rpgPlayer, abstractWorldInstance.getUuid());
                            }
                        }
                        break;
                    //保存实体缓存
                    case "saveEntityCache":
                        if(data.size() == 1 && rpgPlayer.hasPermission("worldsystem.ui.saveEntityCache")){
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if(abstractWorldInstance != null){
                                abstractWorldInstance.getWorldConfigData().saveEntityCache();
                                sendWorldInfo(rpgPlayer, abstractWorldInstance.getUuid());
                            }
                        }
                        break;
                    //tp到实体
                    case "tpEntity":
                        if(data.size() == 2 && rpgPlayer.hasPermission("worldsystem.ui.tpEntity")){
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if(abstractWorldInstance != null){
                                UUID uuid = UUID.fromString(data.get(1));
                                Entity entity = abstractWorldInstance.getEntityByUuid(uuid);
                                if(entity != null){
                                    if(rpgPlayer.getInstance() == abstractWorldInstance){
                                        rpgPlayer.teleport(entity.getPosition());
                                    }else {
                                        rpgPlayer.setInstance(abstractWorldInstance, entity.getPosition());
                                    }
                                }
                            }
                        }
                        break;
                    //移除实体缓存
                    case "removeEntityCache":
                        if(data.size() == 2 && rpgPlayer.hasPermission("worldsystem.ui.removeEntityCache")){
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if(abstractWorldInstance == null) break;
                            String uuid = data.get(1);
                            abstractWorldInstance.getWorldConfigData().removeRecordEntity(UUID.fromString(uuid));
                            sendWorldInfo(rpgPlayer, abstractWorldInstance.getUuid());
                        }
                        break;
                    //tp到实体缓存
                    case "tpEntityCache":
                        if(data.size() == 2 && rpgPlayer.hasPermission("worldsystem.ui.tpEntityCache")){
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if (abstractWorldInstance == null) break;
                            String uuid = data.get(1);
                            //查找缓存
                            AbstractEntityCache targetCache = null;
                            Map<AbstractWorldInstance.ChunkPoint, Map<UUID, AbstractEntityCache>> cacheMap = abstractWorldInstance.getWorldConfigData().getEntityCacheMap();
                            for (Map<UUID, AbstractEntityCache> chunkCacheMap : cacheMap.values()) {
                                for (AbstractEntityCache cache : chunkCacheMap.values()) {
                                    if (cache.getUuid().toString().equals(uuid)) {
                                        targetCache = cache;
                                        break;
                                    }
                                }
                                if (targetCache != null) break;
                            }
                            //执行传送
                            if(targetCache != null) {
                                if (rpgPlayer.getInstance() == abstractWorldInstance) {
                                    rpgPlayer.teleport(targetCache.getPos());
                                } else {
                                    rpgPlayer.setInstance(abstractWorldInstance, targetCache.getPos());
                                }
                            }
                        }
                        break;
                    //tp到玩家
                    case "tpPlayer":
                        if(data.size() == 2 && rpgPlayer.hasPermission("worldsystem.ui.tpPlayer")){
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if (abstractWorldInstance == null) break;
                            String uuid = data.get(1);
                            Player player1 = abstractWorldInstance.getPlayerByUuid(UUID.fromString(uuid));
                            if(player1 != null){
                                if (rpgPlayer.getInstance() == abstractWorldInstance) {
                                    rpgPlayer.teleport(player1.getPosition());
                                } else {
                                    rpgPlayer.setInstance(abstractWorldInstance, player1.getPosition());
                                }
                            }
                        }
                        break;
                    //将玩家踢出世界
                    case "kickPlayer":
                        if(data.size() == 2 && rpgPlayer.hasPermission("worldsystem.ui.kickPlayer")){
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if (abstractWorldInstance == null) break;
                            String uuid = data.get(1);
                            Player player1 = abstractWorldInstance.getPlayerByUuid(UUID.fromString(uuid));
                            if(player1 != null){
                                abstractWorldInstance.kick((RPGPlayer) player1);
                            }
                            sendWorldInfo(rpgPlayer, abstractWorldInstance.getUuid());
                        }
                        break;
                    //记录实体
                    case "recordEntity":
                        if(data.size() == 2 && rpgPlayer.hasPermission("worldsystem.ui.recordEntity")) {
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if (abstractWorldInstance == null) break;
                            UUID uuid = UUID.fromString(data.get(1));
                            Entity entity = abstractWorldInstance.getEntityByUuid(uuid);
                            if(entity instanceof IEntityCache){
                                abstractWorldInstance.getWorldConfigData().recordEntity(entity);
                            }
                            sendWorldInfo(rpgPlayer, abstractWorldInstance.getUuid());
                        }
                        break;
                    //移除实体
                    case "removeEntity":
                        if(data.size() == 2 && rpgPlayer.hasPermission("worldsystem.ui.removeEntity")) {
                            AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(UUID.fromString(data.getFirst()));
                            if (abstractWorldInstance == null) break;
                            UUID uuid = UUID.fromString(data.get(1));
                            Entity entity = abstractWorldInstance.getEntityByUuid(uuid);
                            if (entity != null) {
                                entity.remove();
                            }
                            sendWorldInfo(rpgPlayer, abstractWorldInstance.getUuid());
                        }
                        break;
                }
            }
        });
        MSLogger.info("已注册世界管理界面UI | ID: {}", UI_ID);
    }


    /**
     * 打开界面
     * @param rpgPlayer
     */
    public static void open(RPGPlayer rpgPlayer){
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return;
        arcartXUI.open(rpgPlayer, ()->{
            sendYmlIdListPacket(rpgPlayer);
            AbstractWorldInstance abstractWorldInstance = (AbstractWorldInstance) rpgPlayer.getInstance();
            sendWorldListPacket(rpgPlayer, abstractWorldInstance.getWorldConfigData().getWorldConfigName());
            sendWorldInfo(rpgPlayer, abstractWorldInstance.getUuid());
        });
    }


    /**
     * 关闭界面
     * @param rpgPlayer
     */
    public static void close(RPGPlayer rpgPlayer){
        arcartXUI.close(rpgPlayer);
    }


    /**
     * 发送ymlId列表包
     * 数据结构
     *      List<ymlId>
     * @param rpgPlayer
     */
    public static void sendYmlIdListPacket(RPGPlayer rpgPlayer){
        List<String> packet = new ArrayList<>(WorldFileConfig.allWorldConfigData.keySet());
        arcartXUI.sendPacket(rpgPlayer, "YmlIdListPacket", packet);
    }

    /**
     * 发送世界列表id包
     * 数据结构
     *      List<worldName>
     * @param rpgPlayer
     */
    public static void sendWorldListPacket(RPGPlayer rpgPlayer, String worldConfigName){
        List<Object> packet = new ArrayList<>();
        WorldManager.allWorldInstanceMap.values().forEach(abstractWorldInstance -> {
            if(abstractWorldInstance.getWorldConfigData().getWorldConfigName().equals(worldConfigName)){
                packet.add(Map.of(
                        "dimensionName", abstractWorldInstance.getDimensionName(),
                        "uuid", abstractWorldInstance.getUuid()
                ));
            }

        });
        arcartXUI.sendPacket(rpgPlayer, "WorldListPacket", packet);
    }

    /**
     * 发送世界信息包
     * 数据结构
     * Map
     *      dimensionName
     *
     *      createTime 创建时间
     *      playerAmount 当前玩家数量
     *      playerAmountMax 最大玩家数量
     *      worldName 世界的展示名称
     *      worldType 世界类型
     *      validTime 最大有效时间
     *      isState 是否未过期
     *      uuid 世界的uuid
     *      respawnPoint 出生的坐标
     *          x
     *          y
     *          z
     *      players 玩家名称列表
     *          List<Map>
     *              name 玩家名称
     *              uuid 玩家uuid
     *      entityCache 已记录的实体缓存
     *          List<Map>
     *              name 配置id
     *              type 实体类型
     *              chunk 实体区块坐标
     *              pos 实体位置坐标
     *              uuid 实体uuid
     *      nearbyEntity 附近的实体
     *          List<Map>
     *              name 配置id
     *              type 实体类型
     *              chunk 实体区块坐标
     *              pos 实体位置坐标
     *              uuid 实体uuid
     *              isRecord 实体是否被记录
     *
     * @param rpgPlayer
     * @param uuid
     */
    public static void sendWorldInfo(RPGPlayer rpgPlayer, UUID uuid){
        Map<String, Object> packet = new HashMap<>();
        AbstractWorldInstance abstractWorldInstance = WorldManager.getWorld(uuid);
        if(abstractWorldInstance == null) return;
        WorldConfigData worldConfigData = abstractWorldInstance.getWorldConfigData();
        packet.put("dimensionName", abstractWorldInstance.getDimensionName());
        packet.put("uuid", abstractWorldInstance.getUuid());
        packet.put("worldConfigName", worldConfigData.getWorldConfigName());
        packet.put("createTime", TimeUtils.formatChinese(TimeUtils.ofTimestamp(abstractWorldInstance.getCreateTime())));
        packet.put("playerAmount", abstractWorldInstance.getPlayers().size());
        packet.put("playerAmountMax", worldConfigData.getPlayerMaxAmount());
        packet.put("worldName", worldConfigData.getWorldName());
        packet.put("worldType", worldConfigData.getWorldType());
        Integer validTime = worldConfigData.getValidTime();
        if(validTime == -1){
            packet.put("validTime", "无限制");
        }else {
            //展示的过期时间要额外+1分钟 因为世界卸载是1分钟检查一次
            //本次检查发现过期后 下一次检查才会卸载
            packet.put("validTime", TimeUtils.formatChinese(TimeUtils.ofTimestamp(abstractWorldInstance.getCreateTime() + (worldConfigData.getValidTime() * 1000))));
        }
        packet.put("isState", abstractWorldInstance.getWorldState());
        Map<String, Object> respawnPointMap = new HashMap<>();

        respawnPointMap.put("x", worldConfigData.getRespawnPoint().x());
        respawnPointMap.put("y", worldConfigData.getRespawnPoint().y());
        respawnPointMap.put("z", worldConfigData.getRespawnPoint().z());
        packet.put("respawnPoint", respawnPointMap);
        List<Player> players = abstractWorldInstance.getPlayers().stream().toList();
        List<Map<String, Object>> playerInfo = new ArrayList<>();
        players.forEach(player -> {
            Map<String, Object> map = new HashMap<>();
            map.put("name", player.getUsername());
            map.put("uuid", player.getUuid());
            playerInfo.add(map);
        });
        packet.put("players", playerInfo);

        //处理已保存的实体
        List<Map<String, Object>> entityCache = new ArrayList<>();
        worldConfigData.getEntityCacheMap().forEach((chunkPoint, abstractEntityCaches) -> {
            abstractEntityCaches.values().forEach(abstractEntityCache -> {
                Map<String, Object> map = new HashMap<>();
                map.put("name", abstractEntityCache.getEntityConfigId());
                map.put("type", abstractEntityCache.getEntityCacheType());
                map.put("chunk", chunkPoint.toString());
                map.put("pos", abstractEntityCache.getPos());
                map.put("uuid", abstractEntityCache.getUuid());
                entityCache.add(map);
            });
        });
        packet.put("entityCache", entityCache);

        //处理附近的实体
        List<Map<String, Object>> nearbyEntity = new ArrayList<>();
        //只有玩家在当前世界才发送
        if(rpgPlayer.getInstance() == abstractWorldInstance){
            List<Entity> entityList = abstractWorldInstance.getNearbyEntities(rpgPlayer.getPosition(), 16).stream().toList();
            entityList.forEach(entity -> {
                if(entity instanceof Player) return;

                Map<String, Object> map = new HashMap<>();
                map.put("name", "未知");
                map.put("type", entity.getEntityType().key());
                Chunk chunk = entity.getChunk();
                map.put("chunk", new AbstractWorldInstance.ChunkPoint(chunk.getChunkX(), chunk.getChunkZ()).toString());
                map.put("pos", entity.getPosition());
                map.put("uuid", entity.getUuid());
                map.put("isRecord", worldConfigData.isRecord(entity));

                if(entity instanceof FurnitureModelEntity furnitureModelEntity){
                    map.put("name", furnitureModelEntity.getFurniture().getId());
                    map.put("type", "Furniture");
                }else if (entity instanceof AbstractMonsterEntity monsterEntity){
                    map.put("name", monsterEntity.getMonsterId());
                    map.put("type", monsterEntity.getMonsterConfig().getMonsterType().toString());
                }
                nearbyEntity.add(map);
            });
        }
        packet.put("nearbyEntity", nearbyEntity);

        arcartXUI.sendPacket(rpgPlayer, "WorldInfoPacket", packet);
    }



}
