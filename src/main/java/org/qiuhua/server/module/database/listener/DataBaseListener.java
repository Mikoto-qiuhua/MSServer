package org.qiuhua.server.module.database.listener;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.database.cache.CacheManager;
import org.qiuhua.server.module.database.config.DatabaseConfig;
import org.qiuhua.server.module.database.event.DataLoadCompleteEvent;
import org.qiuhua.server.module.database.ui.LoadingMainUi;
import org.qiuhua.server.module.login.event.LoginSuccessfulEvent;
import org.qiuhua.server.module.permission.command.PermissionCommand;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;

/**
 * 数据库框架的事件监听器，负责玩家数据加载与保存。
 */
public class DataBaseListener extends AbstractListener {

    /**
     * 玩家离开服务器时保存数据。
     * 仅对数据加载完成且已成功登入的玩家执行保存。
     * @param event 断开连接事件
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onPlayerDisconnectEvent(PlayerDisconnectEvent event) {
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return;
        DatabaseManager.saveAllData(rpgPlayer).thenAccept(v -> {
            MSLogger.info(rpgPlayer, "数据保存完成");
        }).exceptionally(ex -> {
            MSLogger.error(rpgPlayer, "玩家断开时保存数据失败", ex);
            return null;
        });
    }

    /**
     * 登入成功后延迟加载所有模块数据。
     * @param event 登入成功事件
     */
    @EventListener(priority = EventPriority.LOWEST)
    public void onLoginSuccessfulEvent(LoginSuccessfulEvent event) {
        RPGPlayer rpgPlayer = event.getPlayer();
        //将玩家状态修改为开始加载数据
        rpgPlayer.setPlayerState(PlayerState.LoadingPlayerData);
        LoadingMainUi.open(rpgPlayer);
        SchedulerManager.scheduleDelayed(DatabaseConfig.loadDelay, () -> {
            if(!rpgPlayer.isOnline() || rpgPlayer.getPlayerState() != PlayerState.LoadingPlayerData) return;
            CacheManager cacheManager = DatabaseManager.getCacheManager();
            DatabaseManager.loadAllData(rpgPlayer).thenAccept(v -> {
                if(cacheManager.isRedisEnabled()){
                    MSLogger.info(rpgPlayer, "数据加载完成 Redis {}", AbstractDataModule.getHitRateStats());
                } else{
                    MSLogger.info(rpgPlayer, "数据加载完成");
                }
                rpgPlayer.scheduler().scheduleNextTick(() -> {
                    if(!rpgPlayer.isOnline()) return;
                    MinecraftServer.getGlobalEventHandler().call(new DataLoadCompleteEvent(rpgPlayer));
                });
            }).exceptionally(ex -> {
                MSLogger.error(rpgPlayer, "数据加载失败", ex);
                rpgPlayer.scheduler().scheduleNextTick(() -> rpgPlayer.kick("数据加载失败"));
                return null;
            });
        });
    }


    /**
     * 玩家数据加载完成
     * 关闭加载界面
     * 为玩家设置状态为数据加载完成
     * @param event
     */
    @EventListener(priority = EventPriority.LOWEST)
    public void onDataLoadCompleteEvent(DataLoadCompleteEvent event) {
        RPGPlayer player = event.getPlayer();
        player.setPlayerState(PlayerState.Ready);
        player.refreshCommands();
        LoadingMainUi.close(player);
    }
}
