package org.qiuhua.server.arcartx.core.entity.data;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.arcartx.network.NetworkMessageSender;
import org.qiuhua.server.module.monster.entity.NPCEntity;
import org.qiuhua.server.module.monster.entity.TrainingDummies;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.*;

public class ArcartXEntity {

    /**
     * 实体对象
     */
    @Getter
    private final Entity entity;

    /**
     * uuid
     */
    @Getter
    private final UUID uuid;

    /**
     * 套用的模型
     */
    @Getter
    @Nullable
    private String model;


    /**
     * 模型的缩放大小
     */
    @Setter
    @Getter
    private double scale = 1;

    /**
     * 实体尺寸（宽度,高度）
     */
    @Getter
    private Vec size = new Vec(0, 0);

    /**
     * 隐藏的骨骼集合
     */
    @Getter
    private final Set<String> hideBone = new HashSet<>();

    /**
     * 默认状态映射（状态名 -> 状态值）
     */
    @Getter
    private final Map<String, String> defaultState = new HashMap<>();

    /**
     * 是否显示名称
     */
    @Getter
    private boolean displayName = true;

    /**
     * 发光颜色 [R, G, B]
     */
    @Getter
    private int[] glowColor;

    /**
     * 是否启用发光效果
     */
    @Getter
    private boolean glowEnable = false;

    /**
     * 是否隐藏碰撞箱
     */
    @Getter
    private boolean hideHitBox = false;


    /**
     * 构造函数
     * @param entity 原始实体对象
     */
    public ArcartXEntity(Entity entity) {
        this.entity = entity;
        this.uuid = entity.getUuid();
    }

    /**
     * 设置实体模型（不重置）
     * @param modelID 模型ID
     * @param scale 缩放比例
     */
    public void setModel(String modelID, double scale) {
        //参数检查
        this.model = modelID;
        this.scale = scale;
        //对所有能看到该实体的玩家执行操作
        if(entity instanceof RPGPlayer rpgPlayer){
            NetworkMessageSender.setEntityModel(rpgPlayer, uuid, modelID, scale);
        }
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.setEntityModel(rpgPlayerViewer, uuid, modelID, scale);
        });
    }

    public void setModel(String modelID){
        this.model = modelID;
    }


    /**
     * 设置实体模型（可选择是否重置）
     * @param modelID 模型ID
     * @param scale 缩放比例
     * @param reset 是否重置
     */
    public void setModel(String modelID, double scale, boolean reset) {
        this.model = modelID;
        this.scale = scale;
        //对所有能看到该实体的玩家执行操作
        if(entity instanceof RPGPlayer rpgPlayer){
            NetworkMessageSender.setEntityModel(rpgPlayer, uuid, modelID, scale, reset);
        }
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.setEntityModel(rpgPlayerViewer, uuid, modelID, scale, reset);
        });
    }

    /**
     * 移除实体模型
     */
    public void removeModel() {
        if(model != null && model.isEmpty()) return;
        this.model = "";
        this.scale = 1.0;
        //对所有能看到该实体的玩家执行操作
        if(entity instanceof RPGPlayer rpgPlayer){
            NetworkMessageSender.setEntityModel(rpgPlayer, uuid, "", scale);
        }
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.setEntityModel(rpgPlayerViewer, uuid, "", scale);
        });
    }

    /**
     * 设置实体尺寸
     * @param width 宽度
     * @param height 高度
     */
    public void setSize(double width, double height) {
        this.size = new Vec(width, height);
        //对所有能看到该实体的玩家执行操作
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendEntitySize(rpgPlayerViewer, uuid, width, height);
        });
    }

    /**
     * 设置骨骼隐藏状态
     * @param bone 骨骼名称
     * @param hide 是否隐藏
     */
    public void setHideBone(String bone, boolean hide) {
        if (hide) {
            this.hideBone.add(bone);
        } else {
            this.hideBone.remove(bone);
        }
        //对所有能看到该实体的玩家执行操作
        if(entity instanceof RPGPlayer rpgPlayer){
            NetworkMessageSender.sendEntityHideBone(rpgPlayer, uuid, bone, hide);
        }
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendEntityHideBone(rpgPlayerViewer, uuid, bone, hide);
        });
    }

    /**
     * 设置默认状态
     * @param state 状态名称
     * @param name 状态值
     */
    public void setDefaultState(String state, String name) {
        this.defaultState.put(state, name);
        //对所有能看到该实体的玩家执行操作
        if(entity instanceof RPGPlayer rpgPlayer){
            NetworkMessageSender.sendEntityDefaultAnimationState(rpgPlayer, uuid, state, name);
        }
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendEntityDefaultAnimationState(rpgPlayerViewer, uuid, state, name);
        });
    }

    /**
     * 设置是否显示名称
     * @param displayName 是否显示名称
     */
    public void setDisplayName(boolean displayName) {
        this.displayName = displayName;
        //对所有能看到该实体的玩家执行操作
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendHideName(rpgPlayerViewer, uuid, displayName);
        });
    }

    /**
     * 设置发光颜色
     * @param r 红色分量 (0-255)
     * @param g 绿色分量 (0-255)
     * @param b 蓝色分量 (0-255)
     */
    public void setGlowColor(int r, int g, int b) {
        this.glowColor = new int[]{r, g, b};
        //对所有能看到该实体的玩家执行操作
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendPlayerGlowColor(rpgPlayerViewer, uuid, r, g, b);
        });
    }

    /**
     * 启用发光效果
     */
    public void enableGlow() {
        this.glowEnable = true;
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendEntityGlowEnable(rpgPlayerViewer, uuid);
        });
    }

    /**
     * 禁用发光效果
     */
    public void disableGlow() {
        this.glowEnable = false;
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendEntityGlowDisable(rpgPlayerViewer, uuid);
        });
    }

    /**
     * 播放动画
     * @param animation 动画名称
     * @param speed 播放速度
     * @param transitionTime 过渡时间 tick
     * @param keepTime 保持时间 tick
     */
    public void playAnimation(String animation, double speed, int transitionTime, long keepTime) {
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendEntityAnimation(rpgPlayerViewer, uuid, animation, speed, transitionTime, keepTime);
        });
    }

    /**
     * 播放音效
     * @param resourcePath 资源路径
     * @param soundCategory 音效类别
     * @param distOrRoll 距离或衰减
     * @param pitch 音调
     * @param keepTime 保持时间
     */
    public void playSound(String resourcePath, String soundCategory, int distOrRoll, double pitch, int keepTime) {
        if(entity instanceof RPGPlayer rpgPlayer){
            NetworkMessageSender.sendPlayEntitySound(rpgPlayer, resourcePath, uuid.toString(), soundCategory, distOrRoll, pitch, keepTime, null);
        }
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendPlayEntitySound(rpgPlayerViewer, resourcePath, uuid.toString(), soundCategory, distOrRoll, pitch, keepTime, null);
        });
    }

    /**
     * 设置是否隐藏碰撞箱
     * @param hide 是否隐藏碰撞箱
     */
    public void setHideHitBox(boolean hide) {
        this.hideHitBox = hide;
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.setEntityHitBoxHide(rpgPlayerViewer, uuid, hide);
        });
    }

    /**
     * 广播伤害显示给所有观察者
     * @param damageDisplayConfigId 伤害显示配置ID
     * @param damage 伤害值
     */
    public void broadcastDamageDisplay(String damageDisplayConfigId, double damage, Point startPoint) {
        double x = startPoint.x();
        double y = startPoint.y();
        double z = startPoint.z();
        entity.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendDamageDisplay(rpgPlayerViewer, damageDisplayConfigId, x, y, z, damage);
        });

    }

    /**
     * 发送伤害显示给指定玩家列表
     * @param damageDisplayConfigId 伤害显示配置ID
     * @param damage 伤害值
     * @param players 玩家列表
     */
    public void sendDamageDisplayToPlayers(String damageDisplayConfigId, double damage, Point startPoint, List<? extends Player> players) {
        double x = startPoint.x();
        double y = startPoint.y();
        double z = startPoint.z();
        players.forEach(player -> {
            RPGPlayer rpgPlayer = (RPGPlayer) player;
            NetworkMessageSender.sendDamageDisplay(rpgPlayer, damageDisplayConfigId, x, y, z, damage);
        });
    }

    /**
     * 开始被指定玩家观察
     * 当玩家开始观察此实体时调用,同步所有状态
     * @param target 观察者玩家
     */
    public void startSeenBy(RPGPlayer target) {

        //如果是npc实体 则发送ady实体加入包
        if(entity.getEntityType() == EntityType.MANNEQUIN){
            NetworkMessageSender.sendAdyeshachJoin(target, uuid);
        }

        //设置实体模型；子类可覆盖以发送完整状态
        sendModelOnStartSeenBy(target);
        //设置实体大小
        if(this.size != null && this.size.x() > 0.0 && this.size.z() > 0.0){
            double width = this.size.x();
            double height = this.size.z();
            NetworkMessageSender.sendEntitySize(target, uuid, width, height);
        }
        //隐藏指定的骨骼
        for(String boneName : this.hideBone){
            NetworkMessageSender.sendEntityHideBone(target, uuid, boneName, true);
        }
        //设置默认动画状态
        for(Map.Entry<String, String> entry : this.defaultState.entrySet()){
            String state = entry.getKey();
            String name = entry.getValue();
            NetworkMessageSender.sendEntityDefaultAnimationState(target, uuid, state, name);
        }
        //设置发光颜色
        if(this.glowColor != null && this.glowColor.length >= 3 && target != entity) {
            NetworkMessageSender.sendPlayerGlowColor(target, uuid, this.glowColor[0], this.glowColor[1], this.glowColor[2]);
        }
        //启用发光效果
        if(this.glowEnable && target != entity){
            NetworkMessageSender.sendEntityGlowEnable(target, uuid);
        }
        //隐藏显示名称
        if(!this.displayName){
            NetworkMessageSender.sendHideName(target, uuid, true);
        }
        //隐藏碰撞箱
        if(this.hideHitBox){
            NetworkMessageSender.setEntityHitBoxHide(target, uuid, true);
        }

    }

    /**
     * 新观察者进入视野时发送模型；普通实体保持“仅有模型时发送”，玩家实体可覆盖为完整状态刷新。
     *
     * @param target 观察者玩家
     */
    protected void sendModelOnStartSeenBy(RPGPlayer target) {
        if(model != null && !model.isEmpty()){
            NetworkMessageSender.setEntityModel(target, uuid, model, scale);
        }
    }

    public void syncSize(){
        entity.setBoundingBox(size.x(), size.z(), size.x());
    }


}
