package org.qiuhua.server.module.world.region;

import net.minestom.server.entity.Entity;
import net.minestom.server.event.entity.EntityTeleportEvent;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.event.player.PlayerTickEvent;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.base.world.AbstractWorldInstance;

/**
 * 将全局玩家和实体事件路由到所属世界实例的区域触发器管理器。
 */
public final class RegionTriggerRouter {



    /**
     * 注册全局唯一的区域原始事件监听器。
     * 必须在 MinecraftServer 初始化后、创建任何世界实例前调用；重复调用不会重复注册监听器。
     */
    public static void init(){
        EventListenerRegistry.NORMAL.addListener(PlayerMoveEvent.class, RegionTriggerRouter::onPlayerMoveEvent);
        EventListenerRegistry.NORMAL.addListener(EntityTeleportEvent.class, RegionTriggerRouter::onEntityTeleportEvent);
        EventListenerRegistry.NORMAL.addListener(PlayerSpawnEvent.class, RegionTriggerRouter::onPlayerSpawnEvent);
        EventListenerRegistry.NORMAL.addListener(PlayerTickEvent.class, RegionTriggerRouter::onPlayerTickEvent);
    }


    /**
     * 将玩家移动事件路由到玩家当前实例的区域管理器。
     *
     * @param event 玩家移动事件
     */
    private static void onPlayerMoveEvent(PlayerMoveEvent event) {
        RegionTriggerManager regionTriggerManager = getManager(event.getPlayer());
        if(regionTriggerManager == null) return;
        regionTriggerManager.playerMoveEvent(event);
    }

    /**
     * 将实体传送事件路由到实体当前实例的区域管理器。
     *
     * @param event 实体传送事件
     */
    private static void onEntityTeleportEvent(EntityTeleportEvent event) {
        RegionTriggerManager regionTriggerManager = getManager(event.getEntity());
        if(regionTriggerManager == null) return;
        regionTriggerManager.entityTeleportEvent(event);
    }

    /**
     * 将玩家出生事件路由到玩家当前实例的区域管理器。
     *
     * @param event 玩家出生事件
     */
    private static void onPlayerSpawnEvent(PlayerSpawnEvent event) {
        RegionTriggerManager regionTriggerManager = getManager(event.getPlayer());
        if(regionTriggerManager == null) return;
        regionTriggerManager.playerSpawnEvent(event);
    }

    /**
     * 将玩家 Tick 事件路由到玩家当前实例的区域管理器。
     *
     * @param event 玩家 Tick 事件
     */
    private static void onPlayerTickEvent(PlayerTickEvent event) {
        RegionTriggerManager regionTriggerManager = getManager(event.getPlayer());
        if(regionTriggerManager == null) return;
        regionTriggerManager.playerTickEvent(event);
    }

    /**
     * 根据实体当前所在的世界实例获取区域管理器。
     *
     * @param entity 要查询的实体
     * @return 所属世界实例的区域管理器；非项目世界实例时返回 {@code null}
     */
    private static RegionTriggerManager getManager(Entity entity) {
        if(entity.getInstance() instanceof AbstractWorldInstance worldInstance) return worldInstance.getRegionTriggerManager();
        return null;
    }
}
