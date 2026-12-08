package org.qiuhua.server.base.buff;

import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.concurrent.ConcurrentHashMap;

public interface IBuffEffect {

    /**
     * 获取实体持有的全部buff，Map键为buff标识，同键即叠加
     * @return buff映射
     */
    ConcurrentHashMap<String, AbstractBuffEffect> getBuffEffects();

    /**
     * 每tick由实体驱动所有buff更新，并移除已到期的buff
     */
    default void tickBuffEffects() {
        getBuffEffects().entrySet().removeIf(entry -> !entry.getValue().update());
    }

    /**
     * 应用一个buff：不存在则挂载并触发start；存在则按刷新规则叠加层数并触发onStacksChanged。
     * @param buffId buff标识
     * @param buff buff实例
     */
    default void applyBuffEffect(String buffId, AbstractBuffEffect buff) {
        AbstractBuffEffect existed = getBuffEffects().get(buffId);
        if(existed == null){
            getBuffEffects().put(buffId, buff);
            buff.onStart();
            return;
        }
        //同名叠加层数，不重新触发start
        int newStacks = Math.min(existed.maxStacks, existed.stacks + 1);
        boolean changed = existed.stacks != newStacks;
        existed.stacks = newStacks;
        if(existed.refreshDuration){
            existed.remainingTicks = existed.duration;
        }
        if(changed){
            existed.onStacksChanged();
        }
    }

    /**
     * 移除指定buff，不触发onEnd。
     * @param buffId buff标识
     */
    default void removeBuffEffect(String buffId) {
        if(this instanceof RPGPlayer player && player.getPlayerState() != PlayerState.Ready) return;
        getBuffEffects().remove(buffId);
    }

    /**
     * 停止指定buff并触发onEnd。
     * @param buffId buff标识
     */
    default void stopBuffEffect(String buffId) {
        if(this instanceof RPGPlayer player && player.getPlayerState() != PlayerState.Ready) return;
        AbstractBuffEffect stopped = getBuffEffects().remove(buffId);
        if(stopped != null){
            stopped.onEnd();
        }
    }

    /**
     * 判断实体是否持有指定buff。
     * @param buffId buff标识
     * @return 存在返回true
     */
    default boolean hasBuffEffect(String buffId) {
        return getBuffEffects().containsKey(buffId);
    }
}