package org.qiuhua.server.arcartx.core.effect;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;
import org.qiuhua.server.arcartx.core.effect.data.WorldTextureBuilder;
import org.qiuhua.server.arcartx.network.packet.NetworkMessageSender;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;


public class ArcartXEffectManager {


    /**
     * 在世界中生成模型特效
     *
     * @param instance 目标世界
     * @param pos 特效位置
     * @param modelID 模型ID
     * @param modelScale 模型缩放
     * @param keepTime 保持时间
     * @param glow 是否发光
     */
    public static void spawnModelEffect(Instance instance, Pos pos, String modelID, float modelScale, int keepTime, boolean glow) {
        //获取附近128格内的所有实体
        Collection<Entity> nearbyEntities = instance.getNearbyEntities(pos, 128);
        //筛选出玩家并并行发送特效
        List<RPGPlayer> rpgPlayers = new ArrayList<>();
        for(Entity entity : nearbyEntities){
            if(entity instanceof RPGPlayer rpgPlayer){
                rpgPlayers.add(rpgPlayer);
            }
        }
        //并行流发送特效给每个玩家
        rpgPlayers.parallelStream().forEach(rpgPlayer -> NetworkMessageSender.sendModelEffect(rpgPlayer, modelID, modelScale, keepTime, glow, EffectPosition.Companion.position(pos)));
    }

    /**
     * 在实体上生成模型特效
     *
     * @param entity 目标实体
     * @param modelID 模型ID
     * @param modelScale 模型缩放
     * @param keepTime 保持时间
     * @param glow 是否发光
     * @param effectPosition 特效位置
     */
    public static void spawnModelEffect(Entity entity, String modelID, float modelScale, int keepTime, boolean glow, EffectPosition effectPosition) {
        if(entity instanceof RPGPlayer rpgPlayer){
            NetworkMessageSender.sendModelEffect(rpgPlayer, modelID, modelScale, keepTime, glow, effectPosition);
        }
        //对能看到该实体的所有玩家发送特效
        entity.getViewers().forEach(player -> {
            RPGPlayer rpgPlayer = (RPGPlayer) player;
            NetworkMessageSender.sendModelEffect(rpgPlayer, modelID, modelScale, keepTime, glow, effectPosition);
        });
    }

    /**
     * 在世界中生成带标识的模型特效
     *
     * @param instance 目标世界
     * @param identifier 特效标识符
     * @param pos 特效位置
     * @param modelID 模型ID
     * @param animation 动画名称
     * @param speed 动画速度
     * @param modelScale 模型缩放
     * @param keepTime 保持时间
     * @param glow 是否发光
     */
    public static void spawnModelEffect(Instance instance, String identifier, Pos pos, String modelID, String animation, double speed, float modelScale, int keepTime, boolean glow) {
        //获取附近128格内的所有实体
        Collection<Entity> nearbyEntities = instance.getNearbyEntities(pos, 128);
        //筛选出玩家并并行发送特效
        List<RPGPlayer> rpgPlayers = new ArrayList<>();
        for(Entity entity : nearbyEntities){
            if(entity instanceof RPGPlayer rpgPlayer){
                rpgPlayers.add(rpgPlayer);
            }
        }
        //并行流发送特效给每个玩家
        rpgPlayers.parallelStream().forEach(rpgPlayer -> NetworkMessageSender.sendModelEffect(rpgPlayer, modelID, identifier, animation, speed, modelScale, keepTime, glow, EffectPosition.Companion.position(pos)));
    }

    /**
     * 在实体位置生成命名的模型特效
     * 广播给所有可见该实体的玩家。
     *
     * @param entity         目标实体
     * @param identifier     特效唯一标识
     * @param modelID        模型 ID
     * @param animation      动画名称
     * @param speed          动画速度
     * @param modelScale     模型缩放
     * @param keepTime       保持时间（毫秒）
     * @param glow           是否发光
     * @param effectPosition 特效位置（相对实体）
     */
    public static void spawnModelEffect(Entity entity, String identifier, String modelID, String animation, double speed, float modelScale, int keepTime, boolean glow, EffectPosition effectPosition) {
        if(entity instanceof RPGPlayer rpgPlayer){
            NetworkMessageSender.sendModelEffect(rpgPlayer, modelID, identifier, animation, speed, modelScale, keepTime, glow, effectPosition);
        }
        //对能看到该实体的所有玩家
        entity.getViewers().forEach(player -> {
            RPGPlayer rpgPlayer = (RPGPlayer) player;
            NetworkMessageSender.sendModelEffect(rpgPlayer, modelID, identifier, animation, speed, modelScale, keepTime, glow, effectPosition);
        });
    }


    /**
     * 在坐标位置生成锤地裂缝特效，并发送给同一实例内附近的玩家。
     *
     * @param instance 目标实例
     * @param pos 特效位置
     * @param radius 特效半径，单位为方块
     * @param depth 特效深度
     * @param in 进入时间，单位为毫秒
     * @param keep 保持时间，单位为毫秒
     * @param out 退出时间，单位为毫秒
     * @param mode 动画类型
     */
    public static void spawnHammerCrackEffect(Instance instance, Pos pos, float radius, float depth,
                                              int in, int keep, int out, int mode) {
        if (instance == null || pos == null) {
            return;
        }
        instance.getNearbyEntities(pos, 128).stream()
                .filter(entity -> entity instanceof RPGPlayer && !entity.isRemoved())
                .map(RPGPlayer.class::cast)
                .forEach(player -> NetworkMessageSender.sendHammerCrack(
                        player, pos.blockX(), pos.blockY(), pos.blockZ(), radius, depth, in, keep, out, mode));
    }

    /**
     * 在实体位置生成锤地裂缝特效，并发送给可以看到该实体的玩家。
     *
     * @param entity 目标实体
     * @param radius 特效半径，单位为方块
     * @param depth 特效深度
     * @param in 进入时间，单位为毫秒
     * @param keep 保持时间，单位为毫秒
     * @param out 退出时间，单位为毫秒
     * @param mode 动画类型
     */
    public static void spawnHammerCrackEffect(Entity entity, float radius, float depth,
                                              int in, int keep, int out, int mode) {
        if (entity == null || entity.isRemoved()) {
            return;
        }
        entity.getViewers().stream()
                .filter(RPGPlayer.class::isInstance)
                .map(RPGPlayer.class::cast)
                .forEach(player -> NetworkMessageSender.sendHammerCrack(
                        player, entity.getPosition().blockX(), entity.getPosition().blockY(),
                        entity.getPosition().blockZ(), radius, depth, in, keep, out, mode));
    }

    /**
     * 在世界中移除模型特效
     *
     * @param instance 目标世界
     * @param identifier 特效标识符
     * @param pos 特效位置
     */
    public static void removeModelEffect(Instance instance, String identifier, Pos pos) {
        //获取附近128格内的所有实体
        Collection<Entity> nearbyEntities = instance.getNearbyEntities(pos, 128);
        //筛选出玩家并并行发送特效
        List<RPGPlayer> rpgPlayers = new ArrayList<>();
        for(Entity entity : nearbyEntities){
            if(entity instanceof RPGPlayer rpgPlayer){
                rpgPlayers.add(rpgPlayer);
            }
        }
        //并行流发送移除特效给每个玩家
        rpgPlayers.parallelStream().forEach(rpgPlayer -> NetworkMessageSender.sendRemoveModelEffect(rpgPlayer, identifier));
    }


    /**
     * 在实体上移除模型特效
     *
     * @param entity 目标实体
     * @param identifier 特效标识符
     */
    public static void removeModelEffect(Entity entity, String identifier) {
        if(entity instanceof RPGPlayer rpgPlayer){
            NetworkMessageSender.sendRemoveModelEffect(rpgPlayer, identifier);
        }
        //对能看到该实体的所有玩家发送特效
        entity.getViewers().forEach(player -> {
            RPGPlayer rpgPlayer = (RPGPlayer) player;
            NetworkMessageSender.sendRemoveModelEffect(rpgPlayer, identifier);
        });
    }

    /**
     * 在世界中生成世界纹理特效
     *
     * @param instance 目标世界
     * @param pos 特效位置
     * @param id 特效ID
     * @param worldTexture 纹理构建器
     * @param effectPosition 特效位置
     */
    public static void spawnWorldTextureEffect(Instance instance, Pos pos, String id, WorldTextureBuilder worldTexture, EffectPosition effectPosition) {
        //获取附近128格内的所有实体
        Collection<Entity> nearbyEntities = instance.getNearbyEntities(pos, 128);
        //筛选出玩家并并行发送特效
        List<RPGPlayer> rpgPlayers = new ArrayList<>();
        for(Entity entity : nearbyEntities){
            if(entity instanceof RPGPlayer rpgPlayer){
                rpgPlayers.add(rpgPlayer);
            }
        }
        //并行流发送纹理特效给每个玩家
        rpgPlayers.parallelStream().forEach(rpgPlayer ->
                NetworkMessageSender.sendWorldTexture(rpgPlayer, id, worldTexture, effectPosition)
        );
    }

    /**
     * 在实体上生成世界纹理特效
     *
     * @param entity 目标实体
     * @param id 特效ID
     * @param worldTexture 纹理构建器
     * @param effectPosition 特效位置
     */
    public static void spawnWorldTextureEffect(Entity entity, String id, WorldTextureBuilder worldTexture, EffectPosition effectPosition) {
        //对能看到该实体的所有玩家发送纹理特效
        entity.getViewers().forEach(player -> {
            RPGPlayer rpgPlayer = (RPGPlayer) player;
            NetworkMessageSender.sendWorldTexture(rpgPlayer, id, worldTexture, effectPosition);
        });
    }

}
