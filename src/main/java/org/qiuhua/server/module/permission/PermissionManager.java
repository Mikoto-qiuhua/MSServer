package org.qiuhua.server.module.permission;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.timer.TaskSchedule;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.permission.command.PermissionCommand;
import org.qiuhua.server.module.permission.config.GroupConfig;
import org.qiuhua.server.module.permission.data.PermissionData;
import org.qiuhua.server.module.permission.database.PermissionDataModule;
import org.qiuhua.server.module.permission.model.Node;
import org.qiuhua.server.module.permission.model.PermissionGroup;
import org.qiuhua.server.module.permission.model.PermissionUser;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;


public final class PermissionManager {

    /**
     * 名称到组对象的索引
     */
    public static final Map<String, PermissionGroup> groups = new ConcurrentHashMap<>();


    public static void init() {
        ConfigManager.loadConfig("permission", "groups", new GroupConfig());
        new PermissionCommand();
        DatabaseManager.register(new PermissionDataModule());
        SchedulerManager.scheduleTimer(60, 60, PermissionManager::cleanupExpired);


    }


    /**
     * 获取当前组定义
     * @return 按名称查询组的函数
     */
    public static Function<String, PermissionGroup> groupSource() {
        return groups::get;
    }


    /**
     * 修改玩家权限。
     *
     * @param rpgPlayer 玩家
     * @param action 修改动作
     * @return 修改完成 future
     */
    public static CompletableFuture<Void> modifyUser(RPGPlayer rpgPlayer, Consumer<PermissionUser> action) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        rpgPlayer.scheduler().scheduleNextTick(() -> {
            try {
                PermissionUser user = rpgPlayer.getPermissionUser();
                action.accept(user);
                user.recalculate(groupSource());
                future.complete(null);
            } catch (Throwable throwable) {
                future.completeExceptionally(throwable);
            }
        });
        return future;

    }

    /**
     * 清理在线玩家身上已过期的临时节点。
     *
     * <p>只修改内存数据，落库由现有的定时保存与下线保存完成。</p>
     */
    private static void cleanupExpired() {
        for(Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            if(player instanceof RPGPlayer rpgPlayer) {
                rpgPlayer.scheduler().scheduleNextTick(() -> {
                    PermissionUser user = rpgPlayer.getPermissionUser();
                    boolean changed = false;
                    for(Node node : user.data().toCollection()){
                        if (!node.hasExpired()) continue;
                        user.data().remove(node);
                        changed = true;
                    }
                    if(changed){
                        user.recalculate(groupSource());
                        MSLogger.debug(rpgPlayer, "清理过期权限节点");
                    }
                });
            }
        }
    }

}
