package org.qiuhua.server.module.player.ui;

import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerGameModeChangeEvent;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.BasePacket;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.event.PlayerEquipEvent;
import org.qiuhua.server.module.player.event.PlayerMagicEvent;
import org.qiuhua.server.module.player.slot.SkillSlot;
import org.qiuhua.server.module.skill.event.CastSkillEvent;
import org.qiuhua.server.module.skill.event.SkillCooldownChangedEvent;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlayerMainHUD implements IConfig {

    private final String UI_ID = "Player:Hud";

    /**
     * 界面对象
     */
    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;



    public PlayerMainHUD() {
        //魔力值发生变化时请求合并发送HUD
        EventListenerRegistry.MONITOR.addListener(PlayerMagicEvent.Changed.class, event -> {
            event.getPlayer().requestMagicHudUpdate();
        });
//        //玩家游戏模式切换时发送游戏模式改变的数据包
//        EventListenerRegistry.MONITOR.addListener(PlayerGameModeChangeEvent.class, event -> {
//            if(event.isCancelled()) return;
//            sendGameModeChangePacket((RPGPlayer) event.getPlayer(), event.getNewGameMode());
//        });
        //玩家更新技能槽位时发送技能槽位信息包
        EventListenerRegistry.MONITOR.addListener(PlayerEquipEvent.Changed.class, event -> {
            sendSkillSlotDataPacket(event.getPlayer());
        });
        //监听技能释放 给玩家发送技能冷却
        EventListenerRegistry.MONITOR.addListener(SkillCooldownChangedEvent.class, event -> {
            if(event.getEntity() instanceof RPGPlayer rpgPlayer) {
                sendSkillCoolDownsPacket(rpgPlayer, event.getSkillGroup().getSkillId(), event.getSkillCoolDown());
            }
        });
    }


    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "player/ui/hud.yml").exists())){
            FileUtils.saveResource("player/ui/hud.yml", false);
        }
        config = FileUtils.loadFile("player/ui/hud.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载主要HUD | ID: {}", UI_ID);

    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "player/ui/hud.yml").exists())){
            FileUtils.saveResource("player/ui/hud.yml", false);
        }
        config = FileUtils.loadFile("player/ui/hud.yml");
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
                //玩家没登入前不能执行
                if(!rpgPlayer.getLoginData().isLoginSuccessful()) return;
                switch (identifier){

                }
            }
        });

        MSLogger.info("已注册主要HUD | ID: {}", UI_ID);
    }


    /**
     * 打开界面
     * @param rpgPlayer
     */
    public static void open(RPGPlayer rpgPlayer){
        //玩家没登入前不能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful()) return;
        arcartXUI.open(rpgPlayer, () -> sendMagicPacket(rpgPlayer));
    }

    /**
     * 发送当前魔力值快照。
     * @param rpgPlayer 接收数据的玩家
     */
    public static void sendMagicPacket(RPGPlayer rpgPlayer){
        Map<String, Object> packet = new HashMap<>();
        packet.put("magic", rpgPlayer.getMagic());
        packet.put("maxMagic", rpgPlayer.getMaxMagic());
        packet.put("restoreMagic", rpgPlayer.getRestoreMagic());
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "MagicPacket", packet));
    }

    /**
     * 发送一个顶部消息通知
     * @param rpgPlayer 接收消息的玩家
     * @param second 持续的秒数
     * @param message 消息内容
     */
    public static void sendTopMessagePacket(RPGPlayer rpgPlayer, int second, String message){
        Map<String, Object> packet = new HashMap<>();
        packet.put("second", second);
        packet.put("message", message);
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "TopMessagePacket", packet));
    }

    /**
     * 发送动作栏消息报
     * @param rpgPlayer 接收消息的玩家
     * @param second 持续的秒数
     * @param message 消息内容
     */
    public static void sendActionBarMessagePacket(RPGPlayer rpgPlayer, int second, String message){
        Map<String, Object> packet = new HashMap<>();
        packet.put("second", second);
        packet.put("message", message);
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "ActionBarMessagePacket", packet));
    }


    /**
     * 发送玩家游戏模式改变的包
     * @param rpgPlayer
     * @param gameMode
     */
    public static void sendGameModeChangePacket(RPGPlayer rpgPlayer, GameMode gameMode){
        Map<String, Object> packet = new HashMap<>();
        packet.put("mode", gameMode);
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "GameModeChangePacket", packet));
    }

    /**
     * 玩家的全部技能槽位数据包
     *      Map
     *          skillSlotId 技能槽位id
     *              Map
     *                  skillId 技能名称
     *                  meta 技能物品的 meta内容
     * @param rpgPlayer
     */
    public static void sendSkillSlotDataPacket(RPGPlayer rpgPlayer){
        Map<String, Object> packet = new HashMap<>();
        List<AbstractSlotData> slotDataList = rpgPlayer.getSlotDataMap().values().stream().toList();
        slotDataList.forEach(slotData -> {
           if(slotData instanceof SkillSlot skillSlot){
               Map<String, Object> data = new HashMap<>();
               if(skillSlot.getItemStack().isAir()){
                   data.put("skillId", "");
                   data.put("meta", Map.of());
               }else {
                   data.put("skillId", skillSlot.getSkillData().getSkillId());
                   data.put("meta", skillSlot.getSkillData().getMeta());
               }
               packet.put(skillSlot.getSlotDefinition().getSlotId(), data);
           }
        });
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "SkillSlotDataPacket", packet));
    }

    /**
     * 给玩家发送指定槽位的技能冷却
     *      List
     *          Map
     *              skillSlotId 技能槽位id
     *              coolDown 技能冷却时间
     * @param rpgPlayer
     * @param skillId
     * @param coolDown
     */
    public static void sendSkillCoolDownsPacket(RPGPlayer rpgPlayer, String skillId, double coolDown){
        List<Object> packet = new ArrayList<>();
        List<AbstractSlotData> slotDataList = rpgPlayer.getSlotDataMap().values().stream().toList();
        slotDataList.forEach(slotData -> {
            if(slotData instanceof SkillSlot skillSlot && skillSlot.getSkillData() != null && skillSlot.getSkillData().getSkillId().equals(skillId)) {
                Map<String, Object> data = new HashMap<>();
                data.put("skillSlotId", skillSlot.getSlotDefinition().getSlotId());
                data.put("coolDown", coolDown);
                packet.add(data);
            }
        });
        if(packet.isEmpty()) return;
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "SkillCoolDownsPacket", packet));
    }


}
