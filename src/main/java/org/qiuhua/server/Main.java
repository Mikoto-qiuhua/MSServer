package org.qiuhua.server;


import lombok.Getter;

import net.minestom.server.Auth;
import net.minestom.server.MinecraftServer;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.AbstractInventory;
import org.qiuhua.server.arcartx.ArcartX;
import org.qiuhua.server.base.command.ServerCommand;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.buff.BuffManager;
import org.qiuhua.server.module.dungeon.DungeonManager;
import org.qiuhua.server.module.combat.CombatManager;
import org.qiuhua.server.module.furniture.FurnitureManager;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.monster.MonsterManager;
import org.qiuhua.server.module.party.PartyManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.quest.QuestManager;
import org.qiuhua.server.module.relic.RelicManager;
import org.qiuhua.server.base.config.ServerConfig;
import org.qiuhua.server.module.conversation.ConversationManager;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.itemspace.ItemSpaceManager;
import org.qiuhua.server.module.login.LoginManager;
import org.qiuhua.server.module.player.RPGPlayerProvider;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.module.world.WorldManager;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.scheduler.SchedulerManager;

public class Main {

    @Getter
    private static Main instance;

    public static void main(String[] args) {
        //初始化配置
        ConfigManager.loadConfig("server", "config", new ServerConfig());
        ServerConfig.serverFlag.forEach((key, value) -> {
            System.setProperty("minestom." + key, value);
        });
        MSLogger.setLogLevel(ServerConfig.server_logLevel);
        new Main().start();
    }

    public void start(){
        instance = this;
        MSLogger.info("╔══════════════════════════════════╗");
        MSLogger.info("║             Server               ║");
        MSLogger.info("║            Minestom              ║");
        MSLogger.info("╚══════════════════════════════════╝");
        MinecraftServer server;
        if(ServerConfig.server_onlineMode){
            server = MinecraftServer.init(new Auth.Online());
            MSLogger.warn("正版验证启用中");
        }else {
            server = MinecraftServer.init();
            MSLogger.warn("正版验证未启用");
        }
        MinecraftServer.getConnectionManager().setPlayerProvider(new RPGPlayerProvider()); //修改player对象
        MinecraftServer.setCompressionThreshold(ServerConfig.server_compressionThreshold);
        new ServerCommand();
        PlaceholderManager.init();
        loadBaseListener();

        ArcartX.init();

        SchedulerManager.init();
        AttributeManager.init();
        ItemManager.init();
        CombatManager.init();
        LoginManager.init();
        ItemSpaceManager.init();
        ConversationManager.init();
        FurnitureManager.init();
        MonsterManager.init();
        WorldManager.init();
        QuestManager.init();
        SkillManager.init();
        RelicManager.init();
        PartyManager.init();
        DungeonManager.init();
        BuffManager.init();

        DatabaseManager.init();
        server.start(ServerConfig.server_ip, ServerConfig.server_port);
        MSLogger.info("服务器启动完成！ {}:{}", ServerConfig.server_ip, ServerConfig.server_port);
        MSLogger.info("当前管理员列表 {}", ServerConfig.adminList);
    }

    /**
     * 这个操作必须在主线程中执行
     */
    public void stop(){
        MinecraftServer.getSchedulerManager().buildTask(()->{
            MSLogger.info("服务器关闭中");
            DatabaseManager.shutdown();
            JavaScript.shutdown();
            SchedulerManager.shutdown();
            MinecraftServer.stopCleanly();
            MSLogger.info("服务器关闭完成");
            System.exit(0);
        }).schedule();
    }



    /**
     * 加载一些零散功能的监听器 和 临时的监听器
     */
    private void loadBaseListener(){
        GlobalEventHandler globalEventHandler = MinecraftServer.getGlobalEventHandler();

        //登入成功后套基础玩家模型用于测试
//        globalEventHandler.addListener(LoginSuccessfulEvent.class, event -> {
//            RPGPlayer rpgPlayer = event.getPlayer();
//            ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();
//            arcartXPlayer.setModel("player/base", 1);
//            arcartXPlayer.setController("玩家基础控制器");
//        });

        //槽位ID提示
        globalEventHandler.addListener(InventoryPreClickEvent.class, event -> {
            AbstractInventory abstractInventory = event.getInventory();
            RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
            MSLogger.debug(rpgPlayer,"点击了 {} 的槽位 {}", abstractInventory, event.getSlot());
        });

    }


}
