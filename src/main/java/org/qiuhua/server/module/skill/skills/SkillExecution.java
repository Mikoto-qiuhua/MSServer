package org.qiuhua.server.module.skill.skills;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.timer.Task;
import org.qiuhua.server.base.skill.ISkillMechanic;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 管理单个技能组的执行流程
 */
public class SkillExecution {

    /**
     * 技能唯一id
     */
    @Getter
    private final UUID executionId;

    /**
     * 技能元数据
     */
    @Getter
    private final SkillMetadata metadata;

    /**
     * 技能机制列表
     */
    private final List<ISkillMechanic> mechanics;

    /**
     * 当前执行到第几个机制
     */
    private int currentIndex = 0;

    /**
     * 当前技能是否被取消，被取消的情况下 延迟和持续技能都要结束
     */
    @Getter
    private boolean cancelled = false;

    /**
     * 技能是否处于暂停状态
     */
    @Getter
    private boolean paused = false;

    /**
     * 技能被取消时的回调
     */
    private Consumer<SkillExecution> onCancel;

    private final Set<Task> tasks = ConcurrentHashMap.newKeySet();

    private final Entity caster;

    public SkillExecution(SkillMetadata metadata, List<ISkillMechanic> mechanics) {
        this.executionId = UUID.randomUUID();
        this.metadata = metadata;
        this.mechanics = mechanics;
        this.caster = metadata.getCaster();
    }


    /**
     * 开始按顺序执行 mechanics 列表中的每个机制
     */
    public void start() {
        executeNext();
    }

    /**
     * 执行下一个机制
     */
    private void executeNext() {

        //已死亡不执行一下一个
        if(caster.isRemoved() || (caster instanceof LivingEntity livingEntity && livingEntity.isDead())) return;


        //技能已取消，不再执行后续机制
        if(cancelled){
            return;
        }

        //所有机制都执行完毕
        if(currentIndex >= mechanics.size()){
            return;
        }

        //取出下一个机制，索引自增
        ISkillMechanic mechanic = mechanics.get(currentIndex);
        currentIndex++;
        //执行机制
        //注意：如果机制内部调用了 pause()，执行到这里会暂停
        //后续的机制需要等待 resume() 后才能继续
        mechanic.execute(this);

        //只有 DelayMechanic 会调用 pause() 暂停流程
        if (!paused && !cancelled) {
            executeNext();
        }
    }


    /**
     * 暂停整个技能流程
     *
     * @return 成功从运行状态切换为暂停状态时返回 true
     */
    public synchronized boolean pause() {
        if (cancelled || paused) {
            return false;
        }
        this.paused = true;
        return true;
    }

    /**
     * 恢复整个技能流程
     */
    public synchronized void resume() {
        //技能已取消，不恢复执行
        if(cancelled || !paused){
            return;
        }

        this.paused = false;
        //继续执行下一个机制
        executeNext();
    }

    public synchronized void cancel() {
        //已经取消过，避免重复处理
        if(cancelled){
            return;
        }

        cancelled = true;

        for (Task task : tasks) {
            task.cancel();
        }
        tasks.clear();

        //通知当前机制被取消（索引减1是因为已经自增过了）
        //注意：currentIndex 指向的是下一个要执行的机制
        //当前正在执行的机制是 currentIndex - 1
        if(currentIndex - 1 >= 0 && currentIndex - 1 < mechanics.size()){
            mechanics.get(currentIndex - 1).onCancelled(this);
        }

        //触发取消回调
        if(onCancel != null){
            onCancel.accept(this);
        }
    }

    /**
     * 设置技能被取消时的回调
     *
     * @param callback 取消时执行的回调，参数为当前执行实例
     * @return this（用于链式调用）
     */
    public SkillExecution onCancel(Consumer<SkillExecution> callback) {
        this.onCancel = callback;
        return this;
    }

    public synchronized void registerTask(Task task) {
        // 任务创建与取消可能并发发生，已取消的执行不再接收新任务。
        if (cancelled) {
            task.cancel();
            return;
        }
        tasks.add(task);
    }

    public synchronized void unregisterTask(Task task) {
        tasks.remove(task);
    }


}
