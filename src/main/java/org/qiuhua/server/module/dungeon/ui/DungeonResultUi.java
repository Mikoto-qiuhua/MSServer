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
import org.qiuhua.server.module.player.PlayerState;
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
                if(rpgPlayer.getPlayerState() != PlayerState.Ready) return;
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




    /**
     * 为玩家打开指定地牢历史记录。
     * @param rpgPlayer 查看记录的玩家
     * @param dungeonStats 地牢记录
     */
    public static void open(RPGPlayer rpgPlayer, DungeonStats dungeonStats){
        Map<String, Object> packet = createBasePacket(dungeonStats);
        addPlayerPacketData(packet, rpgPlayer, dungeonStats);
        arcartXUI.open(rpgPlayer, () ->{
            sendDungeonResultPacket(rpgPlayer, dungeonStats, true);
        });
    }

    /**
     * 发送结算数据给玩家
     * 用来作为查看历史地牢数据用的
     *
     * Map
     *      playback 是否是查看回放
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
     * @param dungeonStats
     * @param playback 是否是回看模式
     */
    public static void sendDungeonResultPacket(RPGPlayer rpgPlayer, DungeonStats dungeonStats, boolean playback){
        Map<String, Object> packet = createBasePacket(dungeonStats);
        packet.put("playback", playback);
        addPlayerPacketData(packet, rpgPlayer, dungeonStats);
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "DungeonResultPacket", packet));
    }

    private static Map<String, Object> createBasePacket(DungeonStats dungeonStats){
        Map<String, Object> packet = new HashMap<>();
        packet.put("playback", false);
        packet.put("uuid", dungeonStats.getUuid());
        packet.put("startTime", TimeUtils.format(TimeUtils.ofTimestamp(dungeonStats.getStartTime()), TimeUtils.CN_DATETIME_PATTERN));
        packet.put("finishTime", TimeUtils.format(TimeUtils.ofTimestamp(dungeonStats.getFinishTime()), TimeUtils.CN_DATETIME_PATTERN));
        packet.put("time", TimeUtils.formatChineseDuration(dungeonStats.getFinishTime() - dungeonStats.getStartTime()));
        packet.put("result", dungeonStats.getDungeonResult());
        packet.put("templateId", dungeonStats.getTemplateId());
        packet.put("themeId", dungeonStats.getThemeId());
        packet.put("depth", dungeonStats.getDepth());
        packet.put("dungeonStats", dungeonStats.getTeamStatsSnapshot());

        List<Map<String, Object>> participatingPlayer = new ArrayList<>();
        dungeonStats.getParticipatingPlayerMap().forEach((uuid, playerStats) -> {
            Map<String, Object> player = new HashMap<>();
            player.put("uuid", uuid);
            player.put("name", playerStats.username());
            player.put("online", playerStats.online());
            participatingPlayer.add(player);
        });
        packet.put("participatingPlayer", participatingPlayer);
        return packet;
    }

    private static void addPlayerPacketData(Map<String, Object> packet, RPGPlayer player, DungeonStats dungeonStats){
        packet.put("playerStats", dungeonStats.getPlayerStatsSnapshot(player.getUuid()));
        List<String> itemNames = new ArrayList<>();
        for(ItemStack item : dungeonStats.getPlayerItemStats(player.getUuid())){
            if(item == null || item.isAir()) continue;
            itemNames.add(ItemSerializer.serialize(item));
        }
        packet.put("playerItems", itemNames);
    }



    public static void open(DungeonWorldInstance dungeonWorldInstance){
        DungeonStats dungeonStats = dungeonWorldInstance.getDungeonStats();
        if(dungeonStats == null) return;
        Set<Player> rpgPlayers = dungeonWorldInstance.getPlayers();
        Map<String, Object> basePacket = createBasePacket(dungeonStats);

        rpgPlayers.forEach((player)->{
            RPGPlayer rpgPlayer = (RPGPlayer)player;
            Map<String, Object> packet = new HashMap<>(basePacket);
            addPlayerPacketData(packet, rpgPlayer, dungeonStats);
            arcartXUI.open(rpgPlayer, ()->{
                arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "DungeonResultPacket", packet));
            });
        });
    }

}
