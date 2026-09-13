package org.qiuhua.server.module.dungeon.ui;

import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.BasePacket;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.dungeon.template.DungeonTemplate;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.event.DungeonTaskUpdateEvent;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DungeonMainHUD implements IConfig {

    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;

    private static final String UI_ID = "Dungeon:HUD";



    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "dungeon/ui/hud.yml").exists())){
            FileUtils.saveResource("dungeon/ui/hud.yml", false);
        }
        config = FileUtils.loadFile("dungeon/ui/hud.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载地牢主要HUD | ID: " + UI_ID);
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "dungeon/ui/hud.yml").exists())){
            FileUtils.saveResource("dungeon/ui/hud.yml", false);
        }
        config = FileUtils.loadFile("dungeon/ui/hud.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        registerUi();
    }


    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);

        MSLogger.info("已注册地牢主要HUD | ID: " + UI_ID);
    }



    public static void open(RPGPlayer rpgPlayer){
        arcartXUI.open(rpgPlayer, ()->{
            sendDungeonStatePacket(rpgPlayer);
            sendDungeonTaskInfoPacket(rpgPlayer);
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
     * 给地牢内的玩家发送地牢状态
     * Map
     *      time 当前剩余时间
     * @param dungeonWorldInstance
     */
    public static void sendDungeonStatePacket(DungeonWorldInstance dungeonWorldInstance){
        if(dungeonWorldInstance.getPlayers().isEmpty()){
            return;
        }
        Map<String, Object> packet = new HashMap<>();
        packet.put("time", dungeonWorldInstance.getWorldTimeLeft());
        dungeonWorldInstance.getPlayers().forEach(player -> {
            if(player.getInstance() == dungeonWorldInstance){
                arcartXUI.sendPacket((RPGPlayer) player, new BasePacket(200, "DungeonStatePacket", packet));
            }
        });
    }

    /**
     * 给指定玩家发送地牢的剩余时间
     * Map
     *      time 当前剩余时间
     * @param rpgPlayer
     */
    public static void sendDungeonStatePacket(RPGPlayer rpgPlayer){
        if(rpgPlayer.getInstance() instanceof  DungeonWorldInstance dungeonWorldInstance){
            Map<String, Object> packet = new HashMap<>();
            packet.put("time", dungeonWorldInstance.getWorldTimeLeft());
            if(rpgPlayer.getInstance() == dungeonWorldInstance){
                arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "DungeonStatePacket", packet));
            }
        }
    }


    /**
     * 给地牢全部玩家发送任务信息
     * List
     *      Map
     *          id 任务的名称
     *          description 任务的描述
     *          optional 是否是可选任务
     *          depend 前置任务列表
     * @param dungeonWorldInstance
     */
    public static void sendDungeonTaskInfoPacket(DungeonWorldInstance dungeonWorldInstance){
        DungeonTemplate dungeonTemplate = dungeonWorldInstance.getDungeonTemplate();
        if(dungeonTemplate == null || dungeonWorldInstance.getDungeonQuestRecord() == null) return;
        List<Map<String, Object>> taskInfoList = new ArrayList<>();
        //获取任务列表
        dungeonTemplate.getTaskMap().forEach((taskId, task)->{
            Map<String, Object> map = new HashMap<>();
            map.put("id", taskId);
            map.put("description", task.getDescription(dungeonWorldInstance.getDungeonQuestRecord()));
            map.put("optional", task.isOptional());
            map.put("depend", task.getDepend());
            taskInfoList.add(map);
        });

        dungeonWorldInstance.getPlayers().forEach(player -> {
            if(player.getInstance() == dungeonWorldInstance){
                arcartXUI.sendPacket((RPGPlayer) player, new BasePacket(200, "DungeonTaskInfoPacket", taskInfoList));
            }
        });
    }

    /**
     * 给指定玩家发送地牢任务信息
     * List
     *      Map
     *          id 任务的名称
     *          description 任务的描述
     *          optional 是否是可选任务
     *          depend 前置任务列表
     * @param rpgPlayer
     */
    public static void sendDungeonTaskInfoPacket(RPGPlayer rpgPlayer){
        if(rpgPlayer.getInstance() instanceof  DungeonWorldInstance dungeonWorldInstance){
            DungeonTemplate dungeonTemplate = dungeonWorldInstance.getDungeonTemplate();
            if(dungeonTemplate == null || dungeonWorldInstance.getDungeonQuestRecord() == null) return;

            List<Map<String, Object>> taskInfoList = new ArrayList<>();
            //获取任务列表
            dungeonTemplate.getTaskMap().forEach((taskId, task)->{
                Map<String, Object> map = new HashMap<>();
                map.put("id", taskId);
                map.put("description", task.getDescription(dungeonWorldInstance.getDungeonQuestRecord()));
                map.put("optional", task.isOptional());
                map.put("depend", task.getDepend());
                taskInfoList.add(map);
            });
            arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "DungeonTaskInfoPacket", taskInfoList));
        }
    }






}
