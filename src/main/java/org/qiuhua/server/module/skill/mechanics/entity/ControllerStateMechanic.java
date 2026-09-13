package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.entity.Entity;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ControllerStateMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    /**
     * 玩家当前的状态清理延迟任务；同一玩家只保留最新任务。
     */
    private final ConcurrentHashMap<UUID, Task> pendingStateTasks = new ConcurrentHashMap<>();

    /**
     * 控制器名称
     */
    @ConfigField(value = "controller", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String controller = "";

    /**
     * 状态名称
     */
    @ConfigField(value = "state", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String state = "";

    /**
     * 动画的播放速度。
     */
    @ConfigField(value = "spd", defaultValue = "1")
    @Getter @Setter @Accessors(chain = true)
    private String speed = "1";

    /**
     * 打断移动的时间 毫秒
     */
    @ConfigField(value = "moveBreak", defaultValue = "-1")
    @Getter @Setter @Accessors(chain = true)
    private String moveBreak = "-1";

    /**
     * 状态保持时间，单位为 tick；大于 0 时到期后将状态切换为 empty，支持占位符。
     */
    @ConfigField(value = "keepTime", defaultValue = "0")
    @Getter @Setter @Accessors(chain = true)
    private String keepTime = "0";

    private PlaceholderDouble speedPlaceholder;

    private PlaceholderInt moveBreakPlaceholder;

    private PlaceholderInt keepTimePlaceholder;

    @Override
    public void init(SkillConfig config) {
        super.init(config);
        speedPlaceholder = PlaceholderManager.doubleValue(speed, 1.0);
        moveBreakPlaceholder = PlaceholderManager.intValue(moveBreak, -1);
        keepTimePlaceholder = PlaceholderManager.intValue(keepTime, 0);
    }



    /**
     * 当整个技能被取消时调用
     * 机制可以在此清理资源
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
        synchronized (pendingStateTasks) {
            pendingStateTasks.values().forEach(Task::cancel);
            pendingStateTasks.clear();
        }
    }

    /**
     * 对实体释放
     *
     * @param skillExecution 技能执行实例
     * @param entity 实体目标
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        if(controller.isEmpty() || state.isEmpty()) return;
        if(entity instanceof RPGPlayer rpgPlayer){
            double speedValue = speedPlaceholder.get(skillExecution.getMetadata(), entity);
            int moveBreakValue = moveBreakPlaceholder.get(skillExecution.getMetadata(), entity);
            int keepTimeValue = keepTimePlaceholder.get(skillExecution.getMetadata(), entity);
            ArcartXPlayer arcartXEntity = rpgPlayer.getArcartXEntity();
            arcartXEntity.setState(controller, state, speedValue, moveBreakValue);
            if(keepTimeValue > 0){
                UUID playerId = rpgPlayer.getUuid();
                synchronized (pendingStateTasks) {
                    Task oldTask = pendingStateTasks.remove(playerId);
                    if(oldTask != null) oldTask.cancel();

                    Task[] taskReference = new Task[1];
                    Task task = rpgPlayer.scheduler().buildTask(() -> {
                        synchronized (pendingStateTasks) {
                            if(pendingStateTasks.remove(playerId, taskReference[0])) {
                                arcartXEntity.setState(controller, "empty", speedValue, -1);
                            }
                        }
                    }).delay(TaskSchedule.tick(keepTimeValue)).schedule();
                    taskReference[0] = task;
                    pendingStateTasks.put(playerId, task);
                }
            }
        }
    }
}
