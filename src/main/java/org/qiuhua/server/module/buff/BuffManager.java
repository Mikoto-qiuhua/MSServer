package org.qiuhua.server.module.buff;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.module.buff.command.BuffCommand;
import org.qiuhua.server.module.buff.database.BuffDataModule;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.List;

/**
 * 常规Buff管理器（静态类）：对外提供挂载/停止/移除能力，并持有Buff持久化模块 BuffDataModule。
 */
public class BuffManager {

    /**
     * 注册常规Buff持久化数据模块，由服务器启动流程调用。
     */
    public static void init() {
        new BuffCommand();
        DatabaseManager.register(new BuffDataModule());
    }

    /**
     * 给实体挂载一个属性Buff。
     * @param entity 目标实体
     * @param buffId buff标识
     * @param duration 持续tick
     * @param attributes 属性表
     * @param maxStacks 最大层数
     * @param interval 刷新间隔
     * @param refreshDuration 叠加后是否刷新时长
     * @param persist 是否持久化
     */
    public static void addAttributeBuff(Entity entity, String buffId, int duration, List<String> attributes, int maxStacks, int interval, boolean refreshDuration, boolean persist) {
        if(entity instanceof RPGPlayer player && player.getPlayerState() != PlayerState.Ready) return;
        if(!(entity instanceof IBuffEffect holder)) return;
        AttributeBuffEffect buff = new AttributeBuffEffect(entity, buffId, duration, attributes, maxStacks, interval, refreshDuration, persist);
        holder.applyBuffEffect(buffId, buff);
    }

    /**
     * 从实体移除指定buff，不触发buff的onEnd回调。
     * @param entity 目标实体
     * @param buffId buff标识
     */
    public static void removeBuff(Entity entity, String buffId) {
        if(entity instanceof IBuffEffect holder) holder.removeBuffEffect(buffId);
    }

    /**
     * 停止实体上的指定buff，并触发buff的onEnd回调。
     * @param entity 目标实体
     * @param buffId buff标识
     */
    public static void stopBuff(Entity entity, String buffId) {
        if(entity instanceof IBuffEffect holder) holder.stopBuffEffect(buffId);
    }

    /**
     * 判断实体是否持有指定buff。
     * @param entity 目标实体
     * @param buffId buff标识
     * @return 存在返回true
     */
    public static boolean hasBuff(Entity entity, String buffId) {
        return entity instanceof IBuffEffect holder && holder.hasBuffEffect(buffId);
    }
}