package org.qiuhua.server.base.buff;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.meta.IMeta;

import java.util.HashMap;
import java.util.Map;

public abstract class AbstractBuffEffect implements IMeta {

    /**
     * buff的目标（持有者）实体
     */
    protected final Entity source;

    /**
     * buff的唯一标识，作为实体 buffEffects Map 中的键，也是属性源前缀与叠加身份
     */
    @Getter
    protected final String id;

    /**
     * buff初始持续tick数
     */
    @Getter
    protected final int duration;

    /**
     * buff剩余持续tick数，随每次 update 递减
     */
    @Getter @Setter
    protected int remainingTicks;

    /**
     * buff当前层数
     */
    @Getter @Setter
    protected int stacks = 1;

    /**
     * buff的刷新间隔（tick）
     */
    @Getter @Setter
    protected int interval = 1;

    /**
     * 是否从效果挂载时开始累计 onTick 间隔；为 true 时首次触发需等待完整 interval 个 tick。
     */
    @Getter @Setter
    private boolean intervalFromStart = false;

    /**
     * intervalFromStart 模式下已经累计的 tick 数。
     */
    private long intervalElapsedTicks = 0;

    /**
     * buff的最大层数
     */
    @Getter @Setter
    protected int maxStacks = 1;

    /**
     * buff叠加后是否刷新剩余时长
     */
    @Getter @Setter
    protected boolean refreshDuration = true;

    /**
     * 是否持久化到数据库，仅属性Buff使用，Aura不持久化
     */
    @Getter @Setter
    protected boolean persist = false;

    public AbstractBuffEffect(Entity source, String id, int duration) {
        this.source = source;
        this.id = id;
        this.duration = duration;
        this.remainingTicks = duration;
    }

    /**
     * buff开始时执行，用于初始化效果并应用属性源或触发首段技能
     */
    protected abstract void onStart();

    /**
     * buff停止时执行，用于回收效果、移除属性源或触发末段技能
     */
    protected abstract void onEnd();

    /**
     * 每个 interval 周期执行一次
     * @param ticks 当前剩余tick数
     */
    protected abstract void onTick(int ticks);

    /**
     * 层数变化回调，子类可重写以刷新自身的加成
     */
    protected void onStacksChanged() {
    }

    /**
     * 每tick由实体统一驱动：递减剩余时长、按间隔触发 tick、到期触发 stop。
     * @return 存活返回 true，到期停止后返回 false
     */
    public boolean update() {
        if(--remainingTicks <= 0){
            onEnd();
            return false;
        }
        if(shouldTriggerTick()){
            onTick(remainingTicks);
        }
        return true;
    }

    /**
     * 按当前首次间隔配置判断是否触发 onTick。
     *
     * @return 当前 tick 应触发回调时为 true
     */
    private boolean shouldTriggerTick() {
        int tickInterval = Math.max(1, interval);
        if (!intervalFromStart) {
            return interval == 1 || remainingTicks % tickInterval == 0;
        }
        if (++intervalElapsedTicks < tickInterval) {
            return false;
        }
        intervalElapsedTicks = 0;
        return true;
    }

    @Getter
    private final Map<String, Object> meta = new HashMap<>();
}