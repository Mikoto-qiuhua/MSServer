package org.qiuhua.server.module.database.listener;

import net.minestom.server.event.player.PlayerDisconnectEvent;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.database.cache.CacheManager;
import org.qiuhua.server.module.database.config.DatabaseConfig;
import org.qiuhua.server.module.database.ui.LoadingMainUi;
import org.qiuhua.server.module.login.event.LoginSuccessfulEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.transaction.AssetTransactionManager;
import org.qiuhua.server.module.transaction.Status;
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
        //玩家下线后不再受理新的资产事务，并让等待中的请求按入队顺序失败结束
        AssetTransactionManager.closeSession(rpgPlayer, Status.PLAYER_OFFLINE);
        if(!rpgPlayer.isDataLoadingComplete() || !rpgPlayer.getLoginData().isLoginSuccessful()) return;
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
        LoadingMainUi.open(rpgPlayer);

        SchedulerManager.scheduleDelayed(DatabaseConfig.loadDelay, () -> {
            if(!rpgPlayer.isOnline()) return;
            CacheManager cacheManager = DatabaseManager.getCacheManager();
            DatabaseManager.loadAllData(rpgPlayer).thenAccept(v -> {
                rpgPlayer.scheduler().scheduleNextTick(() -> {
                    if(!rpgPlayer.isOnline()) return;
                    rpgPlayer.setDataLoadingComplete(true);
                    LoadingMainUi.close(rpgPlayer);
                });
                if(cacheManager.isRedisEnabled())
                    MSLogger.info(rpgPlayer, "数据加载完成 Redis {}", AbstractDataModule.getHitRateStats());
                else
                    MSLogger.info(rpgPlayer, "数据加载完成");
            }).exceptionally(ex -> {
                MSLogger.error(rpgPlayer, "数据加载失败", ex);
                rpgPlayer.scheduler().scheduleNextTick(() -> rpgPlayer.kick("数据加载失败"));
                return null;
            });
        });
    }
}
