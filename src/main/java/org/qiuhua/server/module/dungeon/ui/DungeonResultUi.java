package org.qiuhua.server.module.dungeon.ui;

import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.BasePacket;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.dungeon.DungeonResult;
import org.qiuhua.server.module.dungeon.DungeonState;
import org.qiuhua.server.module.dungeon.DungeonStats;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.time.LocalDateTime;
import java.util.*;

public class DungeonResultUi implements IConfig {

    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;

    private static final String UI_ID = "Dungeon:Result";

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "dungeon/ui/result.yml").exists())){
            FileUtils.saveResource("dungeon/ui/result.yml", false);
        }
        config = FileUtils.loadFile("dungeon/ui/result.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载地牢结算UI | ID: " + UI_ID);
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "dungeon/ui/result.yml").exists())){
            FileUtils.saveResource("dungeon/ui/result.yml", false);
        }
        config = FileUtils.loadFile("dungeon/ui/result.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        registerUi();
    }

    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);

        arcartXUI.registerCallBack(CallBackType.PACKET, callData->{
            String identifier = callData.getIdentifier();
            List<String> data = callData.getData();
            Player player = callData.getPlayer();
            if(data.isEmpty()) return;
            MSLogger.debug("{} 收到包 {} | {}", UI_ID, identifier, data);
            if(player instanceof RPGPlayer rpgPlayer){
                //玩家没登入前不能执行
                if(!rpgPlayer.getLoginData().isLoginSuccessful()) return;
                switch (identifier){
                    case "leave":
                        if(rpgPlayer.getInstance() instanceof DungeonWorldInstance dungeonWorldInstance && dungeonWorldInstance.getDungeonState() == DungeonState.FINISHED){
                            dungeonWorldInstance.kick(rpgPlayer);
                        }
                        break;
                }
            }
        });
        MSLogger.info("已注册地牢结算UI | ID: " + UI_ID);
    }



    public static void open(RPGPlayer rpgPlayer){
        arcartXUI.open(rpgPlayer, ()->{
        });
    }

    /**
     * 发送结算数据给玩家
     * 用来作为查看历史地牢数据用的
     *
     * Map
     *      uuid 当前对局uuid
     *      startTime 开始的时间
     *      finishTime 结束的时间
     *      time 总耗时
     *      result 结束类型
     *      templateId 地牢模版id
     *      themeId 主题id
     *      depth 本次通关深度
     *      dungeonStats 整个地牢的统计
     *          Map<数据key, 数字类结果>
     *      participatingPlayer 每个玩家参与情况
     *          Map
     *              name 玩家名称
     *              uuid 玩家uuid
     *              online 是否在线
     *      playerStats 当前玩家的个人统计 只有对应的玩家才会有这个数据
     *          Map<数据key, 数字类结果>
     *
     *
     *
     * @param rpgPlayer
     */
    public static void sendDungeonResultPacket(RPGPlayer rpgPlayer, DungeonStats dungeonStats){
        Map<String, Object> packet = new HashMap<>();
        //先收集全局数据
        packet.put("uuid", dungeonStats.getUuid());
        packet.put("startTime", TimeUtils.format(TimeUtils.ofTimestamp(dungeonStats.getStartTime()), TimeUtils.CN_DATETIME_PATTERN));
        packet.put("finishTime", TimeUtils.format(TimeUtils.ofTimestamp(dungeonStats.getFinishTime()), TimeUtils.CN_DATETIME_PATTERN));
        long time = dungeonStats.getFinishTime()-dungeonStats.getStartTime();
        packet.put("time", TimeUtils.formatChineseDuration(time));
        packet.put("result", dungeonStats.getDungeonResult());
        packet.put("templateId", dungeonStats.getTemplateId());
        packet.put("themeId", dungeonStats.getThemeId());
        packet.put("depth", dungeonStats.getDepth());
        packet.put("dungeonStats", dungeonStats.getTeamStatsSnapshot());

        //处理每个玩家的参与情况
        List<Map<String, Object>> participatingPlayer = new ArrayList<>();
        dungeonStats.getParticipatingPlayerMap().forEach((k,v)->{
           Map<String, Object> map = new HashMap<>();
           map.put("uuid", k);
           map.put("name", v.username());
           map.put("online", v.online());
           participatingPlayer.add(map);
        });
        packet.put("participatingPlayer", participatingPlayer);

        //玩家个人总结
        packet.put("playerStats", dungeonStats.getPlayerStatsSnapshot(rpgPlayer.getUuid()));
        //玩家获取的物品列表
        List<ItemStack> items = dungeonStats.getPlayerItemStats(rpgPlayer.getUuid());
        List<String> itemNames = new ArrayList<>();
        items.forEach((item)->{
            if(item == null || item.isAir()) return;
            itemNames.add(ItemSerializer.serialize(item));
        });
        packet.put("playerItems", itemNames);

        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "DungeonResultPacket", packet));
    }



    public static void open(DungeonWorldInstance dungeonWorldInstance){
        DungeonStats dungeonStats = dungeonWorldInstance.getDungeonStats();
        if(dungeonStats == null) return;
        Set<Player> rpgPlayers = dungeonWorldInstance.getPlayers();

        Map<String, Object> packet = new HashMap<>();
        //先收集全局数据
        packet.put("uuid", dungeonStats.getUuid());
        packet.put("startTime", TimeUtils.format(TimeUtils.ofTimestamp(dungeonStats.getStartTime()), TimeUtils.CN_DATETIME_PATTERN));
        packet.put("finishTime", TimeUtils.format(TimeUtils.ofTimestamp(dungeonStats.getFinishTime()), TimeUtils.CN_DATETIME_PATTERN));
        long time = dungeonStats.getFinishTime()-dungeonStats.getStartTime();
        packet.put("time", TimeUtils.formatChineseDuration(time));
        packet.put("result", dungeonStats.getDungeonResult());
        packet.put("templateId", dungeonStats.getTemplateId());
        packet.put("themeId", dungeonStats.getThemeId());
        packet.put("depth", dungeonStats.getDepth());
        packet.put("dungeonStats", dungeonStats.getTeamStatsSnapshot());

        //处理每个玩家的参与情况
        List<Map<String, Object>> participatingPlayer = new ArrayList<>();
        dungeonStats.getParticipatingPlayerMap().forEach((k,v)->{
            Map<String, Object> map = new HashMap<>();
            map.put("uuid", k);
            map.put("name", v.username());
            map.put("online", v.online());
            participatingPlayer.add(map);
        });
        packet.put("participatingPlayer", participatingPlayer);

        rpgPlayers.forEach((player)->{
            RPGPlayer rpgPlayer = (RPGPlayer)player;
            Map<String, Object> packetCopy = new HashMap<>(packet);

            //玩家个人总结
            packetCopy.put("playerStats", dungeonStats.getPlayerStatsSnapshot(rpgPlayer.getUuid()));
            //玩家获取的物品列表
            List<ItemStack> items = dungeonStats.getPlayerItemStats(rpgPlayer.getUuid());
            List<String> itemNames = new ArrayList<>();
            items.forEach((item)->{
                if(item == null || item.isAir()) return;
                itemNames.add(ItemSerializer.serialize(item));
            });
            packetCopy.put("playerItems", itemNames);
            arcartXUI.open(rpgPlayer, ()->{
                arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "DungeonResultPacket", packetCopy));
            });
        });
    }


    private static DungeonStats createDungeonStats(RPGPlayer rpgPlayer) {
        long finishTime = System.currentTimeMillis();
        long startTime = finishTime - 18 * 60 * 1000L - 37 * 1000L;
        UUID playerId = rpgPlayer.getUuid();
        UUID teammateId = UUID.randomUUID();
        UUID offlinePlayerId = UUID.randomUUID();

        Map<String, Long> teamStats = new LinkedHashMap<>();
        teamStats.put("score", 12860L);
        teamStats.put("kill:total", 47L);
        teamStats.put("kill:zombie", 18L);
        teamStats.put("kill:skeleton", 12L);
        teamStats.put("kill:spider", 9L);
        teamStats.put("kill:elite_guardian", 8L);
        teamStats.put("gather:arcane_crystal", 36L);
        teamStats.put("gather:shadow_herb", 24L);
        teamStats.put("exp", 4860L);
        teamStats.put("damage_dealt", 186420L);
        teamStats.put("damage_taken", 42380L);

        Map<UUID, Map<String, Long>> playerStats = new LinkedHashMap<>();
        Map<String, Long> currentPlayerStats = new LinkedHashMap<>();
        currentPlayerStats.put("score", 5240L);
        currentPlayerStats.put("kill:total", 21L);
        currentPlayerStats.put("kill:zombie", 8L);
        currentPlayerStats.put("kill:skeleton", 5L);
        currentPlayerStats.put("kill:spider", 4L);
        currentPlayerStats.put("kill:elite_guardian", 4L);
        currentPlayerStats.put("gather:arcane_crystal", 16L);
        currentPlayerStats.put("gather:shadow_herb", 8L);
        currentPlayerStats.put("exp", 1920L);
        currentPlayerStats.put("damage_dealt", 82460L);
        currentPlayerStats.put("damage_taken", 16800L);
        playerStats.put(playerId, currentPlayerStats);

        Map<String, Long> teammateStats = new LinkedHashMap<>();
        teammateStats.put("score", 4680L);
        teammateStats.put("kill:total", 17L);
        teammateStats.put("kill:zombie", 6L);
        teammateStats.put("kill:skeleton", 5L);
        teammateStats.put("kill:spider", 3L);
        teammateStats.put("kill:elite_guardian", 3L);
        teammateStats.put("gather:arcane_crystal", 12L);
        teammateStats.put("gather:shadow_herb", 10L);
        teammateStats.put("exp", 1640L);
        teammateStats.put("damage_dealt", 64120L);
        teammateStats.put("damage_taken", 13700L);
        playerStats.put(teammateId, teammateStats);

        Map<String, Long> offlinePlayerStats = new LinkedHashMap<>();
        offlinePlayerStats.put("score", 2940L);
        offlinePlayerStats.put("kill:total", 9L);
        offlinePlayerStats.put("kill:zombie", 4L);
        offlinePlayerStats.put("kill:skeleton", 2L);
        offlinePlayerStats.put("kill:spider", 2L);
        offlinePlayerStats.put("kill:elite_guardian", 1L);
        offlinePlayerStats.put("gather:arcane_crystal", 8L);
        offlinePlayerStats.put("gather:shadow_herb", 6L);
        offlinePlayerStats.put("exp", 1300L);
        offlinePlayerStats.put("damage_dealt", 39840L);
        offlinePlayerStats.put("damage_taken", 11880L);
        playerStats.put(offlinePlayerId, offlinePlayerStats);

        Map<UUID, DungeonStats.PlayerStats> participatingPlayers = new LinkedHashMap<>();
        participatingPlayers.put(playerId, new DungeonStats.PlayerStats(rpgPlayer.getUsername(), true));
        participatingPlayers.put(teammateId, new DungeonStats.PlayerStats("DungeonHealer", true));
        participatingPlayers.put(offlinePlayerId, new DungeonStats.PlayerStats("OfflineRanger", false));

        Map<UUID, List<ItemStack>> playerItemStats = new LinkedHashMap<>();
        playerItemStats.put(playerId, List.of(
                ItemStack.of(Material.DIAMOND, 3),
                ItemStack.of(Material.GOLD_INGOT, 12)));
        playerItemStats.put(teammateId, List.of(
                ItemStack.of(Material.EMERALD, 5),
                ItemStack.of(Material.IRON_INGOT, 24)));
        playerItemStats.put(offlinePlayerId, java.util.List.of(
                ItemStack.of(Material.AMETHYST_SHARD, 8)));

        return new DungeonStats(
                UUID.randomUUID(),
                "ashen_crypt",
                "forgotten_realm",
                7,
                startTime,
                finishTime,
                DungeonResult.SUCCESS,
                teamStats,
                playerStats,
                participatingPlayers,
                playerItemStats);

    }


}
