/*
 *     This file is part of TRIGGER by @catkillsreality.
 *
 *     TRIGGER is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 *     TRIGGER is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License along with TRIGGER. If not, see <https://www.gnu.org/licenses/>.
 */

package org.qiuhua.server.module.world.region;

import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.util.RGBLike;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.event.entity.EntitySpawnEvent;
import net.minestom.server.event.entity.EntityTeleportEvent;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.event.player.PlayerTickEvent;
import net.minestom.server.timer.TaskSchedule;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.base.config.ServerConfig;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.region.event.RegionEvent;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;


/**
 * A utility class for managing a collection of triggers.
 * Standalone use of the {@link RegionTrigger} class is not recommended since it does not contain any event hooks.
 */
public class RegionTriggerManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(RegionTriggerManager.class);
    private final List<RegionTrigger> regionTriggers;
    /**
     *  Get the combined total triangle count of all registered triggers.
     *
     * @return Combined total triangle count of all registered triggers.
     */
    @Getter
    private int totalTriangles = 0;
    /**
     *  Get if this instance is in debug mode.
     *
     * @return true if in debug mode, false if not.
     */
    @Getter
    private boolean debug = ServerConfig.server_logLevel.equals("DEBUG");
    private final AbstractWorldInstance worldInstance;

    /**
     * The default constructor
     * @param worldInstance
     */
    public RegionTriggerManager(AbstractWorldInstance worldInstance) {
        this.worldInstance = worldInstance;
        this.regionTriggers = new ArrayList<>();

        if (debug) {
            MSLogger.debug("世界 {} 已启用区域碰撞框渲染", worldInstance.getDimensionName());
            worldInstance.scheduler().buildTask(()->{
                worldInstance.getPlayers().forEach(player -> {
                    if(player instanceof RPGPlayer rpgPlayer && rpgPlayer.isAdmin()){
                        regionTriggers.forEach(trigger -> {
                            trigger.render(rpgPlayer);
                        });
                    }
                });
            }).repeat(TaskSchedule.tick(2)).delay(TaskSchedule.tick(20)).schedule();
        }

    }

    /**
     * 根据区域几何创建一个不绑定世界实例的触发器。
     *
     * @param anchors 区域顶点
     * @param position 区域原点
     * @param uuid 触发器标识
     * @param name 触发器名称
     * @param color 调试渲染颜色
     * @param triggeredCallback 触发回调
     * @return 新建的区域触发器
     */
    public static RegionTrigger createTrigger(List<Vec> anchors, Vec position, UUID uuid, Component name, String regionId, RGBLike color, Consumer<RegionTriggeredCallback> triggeredCallback) {
        if (!RegionTrigger.validatePoints(anchors)) LOGGER.warn("Detected very close points for {}, collision and/or rendering may break due to numerical instability, use at your own risk", PlainTextComponentSerializer.plainText().serialize(name));

        /*---------------< EXTRUDE 2D INTO 3D >---------------*/
        // since 2D shapes projected onto 3D directly would be infinitely thin, extruding them slightly allows for good collision detection.
        if (RegionTrigger.arePointsCoplanar(anchors)) {


            double thickness = 0.1;
            List<Vec> extrudedPoints = new ArrayList<>();
            Vec origin = anchors.get(0);

            // Calculate normal of the plane
            Vec edge1 = anchors.get(1).sub(origin);
            Vec edge2 = anchors.get(2).sub(origin);
            Vec normal = edge1.cross(edge2).normalize();

            for (Vec point : anchors) {
                extrudedPoints.add(point.add(normal.mul(thickness / 2)));
                extrudedPoints.add(point.sub(normal.mul(thickness / 2)));
            }

            anchors = List.copyOf(extrudedPoints);
        }

        return new RegionTrigger(anchors, position, uuid, name, regionId, color, triggeredCallback);
    }

    /**
     * 将运行时触发器注册到当前世界实例。
     *
     * @param regionTrigger 要注册的触发器
     * @return 已注册的触发器
     */
    public RegionTrigger register(RegionTrigger regionTrigger) {
        if (debug) {
            DecimalFormat df = new DecimalFormat("###.###");
            LOGGER.info("Hull computation of {} took {}ms", PlainTextComponentSerializer.plainText().serialize(regionTrigger.getName()), df.format(regionTrigger.getLastComputationTime()));
        }
        regionTriggers.add(regionTrigger);
        totalTriangles += regionTrigger.getTriangles().size();
        return regionTrigger;
    }

    /**
     * The main movement event hook that glues the underlying collision logic together.
     * @param event The {@link PlayerMoveEvent}.
     */
    public void playerMoveEvent(PlayerMoveEvent event) {
        final Player player = event.getPlayer();
        final Pos oldPos = player.getPosition();
        final Pos newPos = event.getNewPosition();

        List<Vec> previousPoints = RegionTrigger.getHitboxPoints(oldPos, player);
        List<Vec> currentPoints = RegionTrigger.getHitboxPoints(newPos, player);

        for (RegionTrigger regionTrigger : regionTriggers) {
            // skip expensive checks if the player is nowhere near that trigger
            final double checkRadius = regionTrigger.getCheckRadius();
            if (regionTrigger.getPosition().distanceSquared(oldPos) > checkRadius * checkRadius) {
                continue;
            } else if (regionTrigger.getPosition().distanceSquared(newPos) > checkRadius * checkRadius) {
                continue;
            }

            boolean wasInside = regionTrigger.contains(previousPoints);
            boolean isInside = regionTrigger.contains(currentPoints);

            if (!wasInside && isInside) {
                publishEnter(player, regionTrigger, newPos);
            } else if (wasInside && !isInside) {
                publishLeave(player, regionTrigger, newPos);
            }
        }
    }

    /**
     * The main teleport event hook that glues the underlying collision logic together.
     * @param event The {@link EntityTeleportEvent}.
     */
    public void entityTeleportEvent(EntityTeleportEvent event) {
        if (event.getEntity() instanceof Player player) {
            final Pos oldPos = player.getPosition();
            final Pos newPos = event.getNewPosition();

            List<Vec> previousPoints = RegionTrigger.getHitboxPoints(oldPos, player);
            List<Vec> currentPoints = RegionTrigger.getHitboxPoints(newPos, player);

            for (RegionTrigger regionTrigger : regionTriggers) {
                // skip expensive checks if the player is nowhere near that trigger
                final double checkRadius = regionTrigger.getCheckRadius();
                if (regionTrigger.getPosition().distanceSquared(oldPos) > checkRadius * checkRadius) {
                    continue;
                } else if (regionTrigger.getPosition().distanceSquared(newPos) > checkRadius * checkRadius) {
                    continue;
                }

                boolean wasInside = regionTrigger.contains(previousPoints);
                boolean isInside = regionTrigger.contains(currentPoints);

                if (!wasInside && isInside) {
                    publishEnter(player, regionTrigger, newPos);
                } else if (wasInside && !isInside) {
                    publishLeave(player, regionTrigger, newPos);
                }
            }
        }
    }

    /**
     * The main spawn event hook that glues the underlying collision logic together.
     * @param event The {@link EntitySpawnEvent}.
     */
    public void playerSpawnEvent(PlayerSpawnEvent event) {
        Player player = event.getEntity();
        final Pos spawnPos = player.getPosition();

        List<Vec> currentPoints = RegionTrigger.getHitboxPoints(spawnPos, player);

        for (RegionTrigger regionTrigger : regionTriggers) {
            // skip expensive checks if the player is nowhere near that trigger
            final double checkRadius = regionTrigger.getCheckRadius();
            if (regionTrigger.getPosition().distanceSquared(spawnPos) > checkRadius * checkRadius) {
                continue;
            }

            boolean isInside = regionTrigger.contains(currentPoints);

            // The player either spawns inside or not inside
            if (isInside) {
                publishEnter(player, regionTrigger, spawnPos);
            }
        }
    }

    /**
     * Tick event hook to make sure trigger tick callback still fires if player is standing still
     * @param event The {@link PlayerTickEvent}
     */
    public void playerTickEvent(PlayerTickEvent event) {
        final Player player = event.getPlayer();
        final Pos pos = player.getPosition();

        List<Vec> currentPoints = RegionTrigger.getHitboxPoints(pos, player);

        for (RegionTrigger regionTrigger : regionTriggers) {
            if(regionTrigger.getTriggeredCallback() == null) continue;

            // skip expensive checks if the player is nowhere near that trigger
            final double checkRadius = regionTrigger.getCheckRadius();
            if (regionTrigger.getPosition().distanceSquared(pos) > checkRadius * checkRadius) {
                continue;
            }

            boolean isInside = regionTrigger.contains(currentPoints);

            if (isInside) {
                regionTrigger.getTriggeredCallback().accept(new RegionTriggeredCallback(player, regionTrigger, RegionTriggeredCallback.Type.TICK));
            }
        }
    }

    /**
     * 发布玩家进入区域事件并执行当前触发器的进入回调。
     *
     * @param player 进入区域的玩家
     * @param regionTrigger 被进入的区域触发器
     * @param position 玩家进入后的位置
     */
    private void publishEnter(Player player, RegionTrigger regionTrigger, Pos position) {
        if(!(player instanceof RPGPlayer rpgPlayer)) return;
        MinecraftServer.getGlobalEventHandler().call(new RegionEvent.Enter(rpgPlayer, worldInstance, regionTrigger, position));
        Consumer<RegionTriggeredCallback> callback = regionTrigger.getTriggeredCallback();
        if(callback != null) callback.accept(new RegionTriggeredCallback(player, regionTrigger, RegionTriggeredCallback.Type.ENTERED));
    }

    /**
     * 发布玩家离开区域事件并执行当前触发器的离开回调。
     *
     * @param player 离开区域的玩家
     * @param regionTrigger 被离开的区域触发器
     * @param position 玩家离开后的位置
     */
    private void publishLeave(Player player, RegionTrigger regionTrigger, Pos position) {
        if(!(player instanceof RPGPlayer rpgPlayer)) return;
        MinecraftServer.getGlobalEventHandler().call(new RegionEvent.Leave(rpgPlayer, worldInstance, regionTrigger, position));
        Consumer<RegionTriggeredCallback> callback = regionTrigger.getTriggeredCallback();
        if(callback != null) callback.accept(new RegionTriggeredCallback(player, regionTrigger, RegionTriggeredCallback.Type.EXITED));
    }

    /**
     * Remove a trigger from {@link RegionTriggerManager#regionTriggers}.
     * @param regionTrigger The trigger to remove.
     * @return True if the trigger was removed, false if it does not exist.
     */
    public boolean remove(RegionTrigger regionTrigger) {
        if (!regionTriggers.contains(regionTrigger)) return false;
        regionTriggers.remove(regionTrigger);
        totalTriangles -= regionTrigger.getTriangles().size();
        return true;
    }

    /**
     * 清空当前世界实例的全部运行时触发器。
     */
    public void close(){
        regionTriggers.clear();
        totalTriangles = 0;
    }

    /**
     * Add an existing trigger to {@link RegionTriggerManager#regionTriggers}.
     * @param regionTrigger The trigger to add.
     */
    public void add(RegionTrigger regionTrigger) {
        regionTriggers.add(regionTrigger);
    }

    /**
     * Check if the list of {@link RegionTriggerManager#regionTriggers triggers} contains a trigger.
     * @param regionTrigger The trigger to check containment for.
     * @return true if {@link RegionTriggerManager#regionTriggers triggers} contains the trigger, false if not.
     */
    public boolean contains(RegionTrigger regionTrigger) {
        return regionTriggers.contains(regionTrigger);
    }

    /**
     * Iterate over all registered triggers.
     * @param trigger The consumer.
     */
    public void forEach(Consumer<RegionTrigger> trigger) {
        regionTriggers.forEach(trigger);
    }

    /**
     * Get an unmodifiable copy of the list containing all triggers of this manager.
     * @return An unmodifiable copy of the list containing all triggers of this manager.
     */
    public List<RegionTrigger> getTriggers() {
        return List.copyOf(regionTriggers);
    }

}
