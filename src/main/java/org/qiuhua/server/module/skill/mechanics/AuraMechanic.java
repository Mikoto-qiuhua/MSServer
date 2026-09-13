package org.qiuhua.server.module.skill.mechanics;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.placeholder.PlaceholderBoolean;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 光环技能机制：给目标施加一个持续期内周期性触发技能组的光环。
 * <p>
 * 每次技能执行时在机制内构建一个光环效果。
 * 继承 AbstractSkillMechanic 而非 AbstractBuffEffect，光环效果以匿名子类内联构建，
 * 与 ProjectileMechanic 内联构建抛射物的方式一致。除布尔值以外所有参数均支持占位符解析
 * （如 &lt;caster.xxx&gt;、&lt;skill.xxx&gt;）。
 * </p>
 */
public class AuraMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    // ==================== 光环基础参数 ====================

    /**
     * 光环名，作为目标存储与叠加键，必填。
     */
    @ConfigField(value = "auraName", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String auraName = "";

    /**
     * 光环持续tick数，支持占位符；小于0按0处理。
     */
    @ConfigField(value = "dur", defaultValue = "200")
    @Getter @Setter
    @Accessors(chain = true)
    private String duration = "200";

    /**
     * 光环触发间隔tick数，支持占位符；小于1按1处理。
     */
    @ConfigField(value = "interval", defaultValue = "1")
    @Getter @Setter
    @Accessors(chain = true)
    private String interval = "1";

    /**
     * 光环最大层数，支持占位符；小于1按1处理。
     */
    @ConfigField(value = "maxStacks", defaultValue = "1")
    @Getter @Setter
    @Accessors(chain = true)
    private String maxStacks = "1";

    /**
     * 叠加后是否刷新剩余时长，支持占位符。
     */
    @ConfigField(value = "rd", defaultValue = "true")
    @Getter @Setter
    @Accessors(chain = true)
    private String refreshDuration = "true";

    /**
     * 是否从光环挂载时开始累计 onTick 间隔；为 true 时首次触发需等待完整 interval 个 tick。
     */
    @ConfigField(value = "intervalFromStart", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean intervalFromStart = false;

    // ==================== 回调技能 ====================

    /**
     * 挂载时触发的技能组名或行内技能列表。
     */
    @ConfigField(value = "onStart", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onStart = "";

    /**
     * 每间隔触发的技能组名或行内技能列表。
     */
    @ConfigField(value = "onTick", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onTick = "";

    /**
     * 结束时触发的技能组名或行内技能列表。
     */
    @ConfigField(value = "onEnd", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onEnd = "";

    /**
     * 挂载回调的行内技能组，无行内列表时为null，执行时按命名技能组解析。
     */
    private SkillGroup onStartInlineSkillGroup;
    private SkillGroup onTickInlineSkillGroup;
    private SkillGroup onEndInlineSkillGroup;

    /**
     * 光环持续tick数占位符。
     */
    private PlaceholderInt durationPlaceholder;

    /**
     * 光环触发间隔tick数占位符。
     */
    private PlaceholderInt intervalPlaceholder;

    /**
     * 光环最大层数占位符。
     */
    private PlaceholderInt maxStacksPlaceholder;

    /**
     * 叠加后是否刷新时长占位符。
     */
    private PlaceholderBoolean refreshDurationPlaceholder;

    /**
     * 在字段映射完成后解析回调行内技能组并初始化占位符。
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        durationPlaceholder = PlaceholderManager.intValue(duration, 200);
        intervalPlaceholder = PlaceholderManager.intValue(interval, 1);
        maxStacksPlaceholder = PlaceholderManager.intValue(maxStacks, 1);
        refreshDurationPlaceholder = PlaceholderManager.booleanValue(refreshDuration, true);
        onStartInlineSkillGroup = parseInlineSkillGroup(onStart, "onStart", "aura");
        onTickInlineSkillGroup = parseInlineSkillGroup(onTick, "onTick", "aura");
        onEndInlineSkillGroup = parseInlineSkillGroup(onEnd, "onEnd", "aura");
    }

    // ==================== 技能释放逻辑 ====================

    /**
     * 当整个技能被取消时调用。
     * <p>光环会自行完成生命周期，无需额外处理。</p>
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 对实体释放光环。
     * <p>目标必须实现 {@link IBuffEffect}，以光环名为键挂载内联构建的光环效果。</p>
     * @param execution 技能执行实例
     * @param entity 目标实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        if(!(entity instanceof IBuffEffect holder)) return;
        if(auraName == null || auraName.isEmpty()) return;
        SkillMetadata metadata = execution.getMetadata();
        AbstractBuffEffect aura = buildAura(metadata, entity);
        holder.applyBuffEffect(auraName, aura);
    }

    /**
     * 构建光环效果实例。
     * <p>
     * 每次技能执行时创建一个新的 AbstractBuffEffect 匿名子类，
     * 将回调技能组与施法者绑定到该实例上。挂载、间隔与结束分别触发
     * onStart / onTick / onEnd 回调，目标始终为光环持有者本身。
     * </p>
     * @param skillMetadata 技能元数据，用于获取施法者
     * @param target 光环持有者
     * @return 配置完成的光环效果
     */
    private AbstractBuffEffect buildAura(SkillMetadata skillMetadata, Entity target) {
        AbstractBuffEffect aura = new AbstractBuffEffect(target, auraName, durationPlaceholder.get(skillMetadata, target)) {

            /**
             * 挂载时触发挂载技能组，目标为光环持有者。
             */
            @Override
            protected void onStart() {
                if(onStart.isEmpty()) return;
                SkillGroup skillGroup = onStartInlineSkillGroup;
                if(skillGroup == null) {
                    skillGroup = SkillManager.skillGroupMap.get(onStart);
                }
                if(skillGroup == null){
                    MSLogger.warn("aura 回调 onStart 引用了不存在的技能组: {}", onStart);
                    return;
                }
                skillGroup.execute(new SkillMetadata(skillMetadata).setOriginPos(target.getPosition()).setAura(this));
            }

            /**
             * 坐标原点为当前位置
             * 其他继承
             */
            @Override
            protected void onEnd() {
                if(onEnd.isEmpty()) return;
                SkillGroup skillGroup = onEndInlineSkillGroup;
                if(skillGroup == null) {
                    skillGroup = SkillManager.skillGroupMap.get(onEnd);
                }
                if(skillGroup == null){
                    MSLogger.warn("aura 回调 onEnd 引用了不存在的技能组: {}", onEnd);
                    return;
                }
                skillGroup.execute(new SkillMetadata(skillMetadata).setOriginPos(target.getPosition()).setAura(this));
            }

            /**
             * 坐标原点为当前位置，其他继承。
             * @param tick 当前存活tick数
             */
            @Override
            protected void onTick(int tick) {
                if(onTick.isEmpty()) return;
                SkillGroup skillGroup = onTickInlineSkillGroup;
                if(skillGroup == null) {
                    skillGroup = SkillManager.skillGroupMap.get(onTick);
                }
                if(skillGroup == null){
                    MSLogger.warn("aura 回调 onTick 引用了不存在的技能组: {}", onTick);
                    return;
                }
                skillGroup.execute(new SkillMetadata(skillMetadata).setOriginPos(target.getPosition()).setAura(this));
            }
        };

        aura.setInterval(intervalPlaceholder.get(skillMetadata, target));
        aura.setIntervalFromStart(intervalFromStart);
        aura.setMaxStacks(maxStacksPlaceholder.get(skillMetadata, target));
        aura.setRefreshDuration(refreshDurationPlaceholder.get(skillMetadata, target));
        return aura;
    }
}
