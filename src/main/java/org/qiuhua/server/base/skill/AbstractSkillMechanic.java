package org.qiuhua.server.base.skill;

import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.base.skill.selector.IPosSelector;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.skill.config.ConditionExpression;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.ConditionFactory;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.config.SkillLineParser;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillFailureType;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public abstract class AbstractSkillMechanic<T extends ISelector> implements ISkillMechanic {


    protected static final Random random = ThreadLocalRandom.current();

    /**
     * 同一 tick 内同步执行的最大次数，防止异常配置阻塞主线程。
     */
    private static final int MAX_SYNCHRONOUS_REPEAT_COUNT = 100;

    /**
     * 重复执行次数，支持占位符
     */
    @ConfigField(value = "repeat", defaultValue = "0")
    @Setter @Accessors(chain = true)
    protected String repeat = "0";

    /**
     * 重复执行的间隔，支持占位符
     */
    @ConfigField(value = "repeati", defaultValue = "0")
    @Setter @Accessors(chain = true)
    protected String repeatInterval = "0";


    /**
     * 延迟时间（ticks），支持占位符
     */
    @ConfigField(value = "delay", defaultValue = "0")
    @Setter @Accessors(chain = true)
    protected String delayTicks = "0";

    /**
     * 当前机制轮次的触发概率，取值范围为 0 到 1，支持占位符；每轮统一判定，结果对全部目标生效。
     */
    @ConfigField(value = "chance", defaultValue = "1")
    @Setter @Accessors(chain = true)
    protected String chance = "1";

    /**
     * 延迟时间（ticks）
     */
    protected PlaceholderInt delayPlaceholder;

    /**
     * 重复执行次数，支持占位符
     */
    protected PlaceholderInt repeatPlaceholder;

    /**
     * 重复执行的间隔，支持占位符
     */
    protected PlaceholderInt repeatIntervalPlaceholder;

    /**
     * 单个目标效果的触发概率，支持占位符。
     */
    protected PlaceholderDouble chancePlaceholder;


    /**
     * 目标选择器
     */
    @Setter @Accessors(chain = true)
    @Nullable
    protected T selector;

    /**
     * 单行条件表达式树（支持取反和组合）
     * <p>
     * 该机制执行前需要评估的条件表达式，全部满足才执行。
     * 条件存储在机制内部而非 SkillExecution 中，封装性更好。
     * 通过 SkillMechanicFactory.buildMechanic() 自动构建并注入。
     * </p>
     */
    @Setter @Accessors(chain = true)
    private ConditionExpression conditionExpression;

    /**
     * 仅在指定失败类型下执行，未指定时始终执行。
     */
    private SkillFailureType failureType;

    /**
     * 设置失败类型过滤器。
     *
     * @param failureType 失败类型；为空时不进行过滤
     */
    public void setFailureType(SkillFailureType failureType) {
        this.failureType = failureType;
    }

    /**
     * 带选择器的构造函数
     *
     * @param selector 目标选择器，可为 null
     */
    public AbstractSkillMechanic(@Nullable T selector) {
        this.selector = selector;
    }

    /**
     * 无参构造函数，供 ConfigMapper 反射使用
     */
    public AbstractSkillMechanic() {
        this.selector = null;
    }

    /**
     * 在配置字段映射完成后加载机制持有的技能组。
     * 或者初始化占位符
     */
    public void init(SkillConfig config) {
        delayPlaceholder = PlaceholderManager.intValue(delayTicks, 0);
        repeatIntervalPlaceholder = PlaceholderManager.intValue(repeatInterval, 0);
        repeatPlaceholder = PlaceholderManager.intValue(repeat, 0);
        chancePlaceholder = PlaceholderManager.doubleValue(chance, 1.0);
    }

    /**
     * 解析机制回调参数中的行内技能组。
     * <p>供各机制统一复用，避免在 Aura、Totem、Projectile 等机制中重复实现。</p>
     *
     * @param value        回调参数值，可能是行内技能列表或命名技能组名
     * @param key          回调参数键，用于错误信息定位
     * @param mechanicName 机制名称，用于行内技能组的标识与错误提示
     * @return 仅当前机制持有的行内技能组；命名技能或空值返回 null
     */
    protected static SkillGroup parseInlineSkillGroup(String value, String key, String mechanicName) {
        if (value == null || value.isEmpty()) {
            return null;
        }

        List<ISkillMechanic> mechanics = SkillLineParser.parseInlineMechanics(value);
        if (mechanics != null) {
            return new SkillGroup("<inline-" + mechanicName + "-" + key + ">", mechanics);
        }
        if (value.trim().startsWith("[") || value.trim().endsWith("]")) {
            throw new IllegalArgumentException(mechanicName + "回调 " + key + " 的行内技能列表格式错误: " + value);
        }
        return null;
    }

    @Override
    public final void execute(SkillExecution execution) {
        // 所有机制都从这里进入，子类只能实现具体效果，不能绕过通用调度。
        if (execution.isCancelled()) {
            return;
        }
        SkillFailureType currentFailureType = execution.getMetadata().getFailureType();
        if (failureType != null && failureType != currentFailureType) {
            return;
        }
        if (isSequenceControlMechanic()) {
            executeSequenceControl(execution);
            return;
        }

        int delay = delayPlaceholder.get(execution.getMetadata(), null);
        int repeatInterval = getRepeatInterval(execution);
        int repeatCount = getRepeatCount(execution, repeatInterval);
        // 基础机制始终执行一次，repeat 只表示基础执行后的额外释放次数。
        if (repeatCount <= 0) {
            scheduleOnce(execution, delay);
            return;
        }
        // 未设置循环间隔时，基础效果与额外效果在 delay 到期后的同一 tick 内完成。
        if (repeatInterval <= 0) {
            scheduleSynchronousRepeats(execution, delay, repeatCount);
            return;
        }
        scheduleOnce(execution, delay);
        // 设置循环间隔时，首个额外效果需要等待 repeati tick。
        scheduleRepeats(execution, delay, repeatInterval, repeatCount);
    }

    /**
     * 判断当前机制是否负责控制技能组的顺序推进。
     *
     * @return 顺序控制机制返回 true
     */
    protected boolean isSequenceControlMechanic() {
        return false;
    }

    /**
     * 执行会暂停技能组顺序的控制机制。
     *
     * @param execution 技能执行实例
     */
    protected void executeSequenceControl(SkillExecution execution) {
    }

    /**
     * 执行基础机制效果；正数 delay 仅影响本次基础执行。
     *
     * @param execution 技能执行实例
     * @param delay 基础效果延迟 tick 数
     */
    private void scheduleOnce(SkillExecution execution, int delay) {
        if (delay <= 0) {
            executeIteration(execution);
            return;
        }
        Task[] taskReference = new Task[1];
        Task task = execution.getMetadata().getCaster().scheduler().buildTask(() -> {
            executeIteration(execution);
            execution.unregisterTask(taskReference[0]);
        })
                .delay(TaskSchedule.tick(delay)).schedule();
        taskReference[0] = task;
        execution.registerTask(task);
    }

    /**
     * 在基础机制延迟完成后，于同一 tick 内完成额外循环释放。
     *
     * @param execution 技能执行实例
     * @param delay 基础效果延迟 tick 数
     * @param repeatCount 额外释放次数
     */
    private void scheduleSynchronousRepeats(SkillExecution execution, int delay, int repeatCount) {
        Runnable runnable = () -> {
            executeIteration(execution);
            for (int iteration = 0; iteration < repeatCount && !execution.isCancelled(); iteration++) {
                executeIteration(execution);
            }
        };
        if (delay <= 0) {
            runnable.run();
            return;
        }
        Task[] taskReference = new Task[1];
        Task task = execution.getMetadata().getCaster().scheduler().buildTask(() -> {
            runnable.run();
            execution.unregisterTask(taskReference[0]);
        })
                .delay(TaskSchedule.tick(delay)).schedule();
        taskReference[0] = task;
        execution.registerTask(task);
    }

    /**
     * 在基础机制延迟完成后，以固定间隔执行额外循环释放。
     *
     * @param execution 技能执行实例
     * @param delay 基础效果延迟 tick 数
     * @param repeatInterval 循环间隔 tick 数
     * @param repeatCount 额外释放次数
     */
    private void scheduleRepeats(SkillExecution execution, int delay, int repeatInterval, int repeatCount) {
        AtomicInteger iteration = new AtomicInteger();
        Task[] taskReference = new Task[1];
        int firstRepeatDelay = Math.max(0, delay) + repeatInterval;
        Task task = execution.getMetadata().getCaster().scheduler().buildTask(() -> {
            // 任务回调与取消可能竞态，执行效果前必须再次检查执行状态。
            if (execution.isCancelled() || iteration.incrementAndGet() > repeatCount) {
                cancelTask(taskReference[0]);
                execution.unregisterTask(taskReference[0]);
                return;
            }
            executeIteration(execution);
            if (iteration.get() >= repeatCount) {
                cancelTask(taskReference[0]);
                execution.unregisterTask(taskReference[0]);
            }
        }).delay(TaskSchedule.tick(firstRepeatDelay)).repeat(TaskSchedule.tick(repeatInterval)).schedule();
        taskReference[0] = task;
        execution.registerTask(task);
    }

    /**
     * 执行单轮效果，并在任务取消与回调并发时阻止副作用。
     *
     * @param execution 技能执行实例
     */
    private void executeIteration(SkillExecution execution) {
        // 延迟任务被取消的同时可能已经进入回调，因此这里再做一次最终保护。
        if (!execution.isCancelled() && shouldTrigger(execution.getMetadata())) {
            executeTargets(execution);
        }
    }

    /**
     * 取消已创建的 Minestom 调度任务。
     *
     * @param task 调度任务，可为 null
     */
    private void cancelTask(Task task) {
        if (task != null) {
            task.cancel();
        }
    }

    /**
     * 解析额外循环次数。
     *
     * @param execution 技能执行实例
     * @param repeatInterval 循环间隔 tick 数
     * @return 非负的额外循环次数
     */
    private int getRepeatCount(SkillExecution execution, int repeatInterval) {
        int value = repeatPlaceholder.get(execution.getMetadata(), null);
        if (value < 0) {
            MSLogger.warn("技能机制 repeat 参数不能为负数: {}", value);
            return 0;
        }
        if (value > MAX_SYNCHRONOUS_REPEAT_COUNT && repeatInterval <= 0) {
            MSLogger.warn("技能机制同步 repeat 参数超过上限 {}: {}", MAX_SYNCHRONOUS_REPEAT_COUNT, value);
            return MAX_SYNCHRONOUS_REPEAT_COUNT;
        }
        return value;
    }

    /**
     * 解析额外循环释放的间隔。
     *
     * @param execution 技能执行实例
     * @return 非负的循环间隔 tick 数
     */
    private int getRepeatInterval(SkillExecution execution) {
        int value = repeatIntervalPlaceholder.get(execution.getMetadata(), null);
        if (value < 0) {
            MSLogger.warn("技能机制 repeati 参数不能为负数: {}", value);
            return 0;
        }
        return value;
    }

    /**
     * 执行目标选择和处理
     * <p>
     * 目标解析优先级：
     * <ol>
     *   <li>指定了选择器 → 使用选择器选出目标</li>
     *   <li>未指定选择器 → 继承技能组元数据中的目标列表</li>
     * </ol>
     * 对于逐目标机制（Message、Stun 等），每个目标单独调用 castAtEntity。
     * 对于批量机制（SkillMechanic 等），应重写本方法自行处理。
     * </p>
     */
    protected void executeTargets(SkillExecution execution) {
        //检查单行条件
        if (!checkConditions(execution.getMetadata().getCaster(), execution.getMetadata())) {
            return;
        }

        //选择目标实体列表
        List<Entity> entityTargets = selectEntityTargets(execution);
        //选择目标位置列表
        List<Pos> posTargets = selectPosTargets(execution);

        //对实体目标逐个执行
        if (!entityTargets.isEmpty() && this instanceof ITargetedEntitySkill targetedEntitySkill) {
            entityTargets.forEach(entity -> targetedEntitySkill.castAtEntity(execution, entity));
            return;
        }

        //对位置目标逐个执行
        if (!posTargets.isEmpty() && this instanceof ITargetedPosSkill targetedPosSkill) {
            posTargets.forEach(pos -> targetedPosSkill.castAtLocation(execution, pos));
        }
    }

    /**
     * 判断当前机制轮次是否通过触发概率。
     *
     * @param metadata 当前技能元数据
     * @return 当前机制轮次应执行效果时为 true
     */
    private boolean shouldTrigger(SkillMetadata metadata) {
        double value = chancePlaceholder.get(metadata, null);
        if(!Double.isFinite(value)) {
            MSLogger.warn("技能机制 chance 参数不是有限数值: {}", value);
            return false;
        }
        double chanceValue = Math.clamp(value, 0.0, 1.0);
        if(chanceValue != value) {
            MSLogger.warn("技能机制 chance 参数超出范围 [0, 1]: {}", value);
        }
        return chanceValue >= 1.0 || chanceValue > 0.0 && ThreadLocalRandom.current().nextDouble() < chanceValue;
    }

    /**
     * 选择实体目标列表
     * <p>
     * 目标来源优先级：
     * <ol>
     *   <li>指定了实体选择器（IEntitySelector）→ 使用选择器选出目标</li>
     *   <li>指定了非实体选择器（如 IPosSelector）→ 返回空列表，避免与位置选择器冲突</li>
     *   <li>未指定选择器 → 继承技能组元数据中的目标列表</li>
     * </ol>
     * 子类可重写此方法实现批量目标处理（如 SkillMechanic 需要将所有目标一次性传入内层技能组）。
     * </p>
     *
     * @param execution 技能执行实例
     * @return 实体目标列表，不会返回 null
     */
    protected List<Entity> selectEntityTargets(SkillExecution execution) {
        if (selector instanceof IEntitySelector entitySelector) {
            return entitySelector.selectEntities(execution.getMetadata());
        }
        //指定了选择器但不是实体选择器（如位置选择器），不继承父级实体目标
        //原因：用户明确指定了选择器类型，应只使用该选择器选出的目标类型
        if (selector != null) {
            return List.of();
        }
        //未指定选择器时继承技能组的目标列表
        List<Entity> targets = execution.getMetadata().getTargets();
        return targets != null ? targets : List.of();
    }

    /**
     * 选择位置目标列表
     * <p>
     * 目标来源优先级：
     * <ol>
     *   <li>指定了位置选择器（IPosSelector）→ 使用选择器选出目标</li>
     *   <li>指定了非位置选择器（如 IEntitySelector）→ 返回空列表，避免与实体选择器冲突</li>
     *   <li>未指定选择器 → 继承技能组元数据中的位置目标列表</li>
     * </ol>
     * </p>
     *
     * @param execution 技能执行实例
     * @return 位置目标列表，不会返回 null
     */
    protected List<Pos> selectPosTargets(SkillExecution execution) {
        if (selector instanceof IPosSelector posSelector) {
            return posSelector.selectPos(execution.getMetadata());
        }
        //指定了选择器但不是位置选择器（如实体选择器），不继承父级位置目标
        //原因：用户明确指定了选择器类型，应只使用该选择器选出的目标类型
        if (selector != null) {
            return List.of();
        }
        //未指定选择器时继承技能组的位置目标列表
        List<Pos> poss = execution.getMetadata().getPoss();
        return poss != null ? poss : List.of();
    }

    /**
     * 检查单行条件表达式是否满足
     * <p>
     * 在 executeTargets() 遍历目标前调用，也可由重写了 execute() 的子类手动调用。
     * 条件表达式为空时返回 true（无条件直接通过）。
     * </p>
     *
     * @param entity 检查的实体（通常为施法者）
     * @param metadata 技能元数据
     * @return true 表示条件满足，false 表示不满足
     */
    protected boolean checkConditions(Entity entity, SkillMetadata metadata) {
        return ConditionFactory.evaluateExpression(entity, conditionExpression, metadata);
    }







}
