package org.qiuhua.server.module.skill.skills;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.attribute.IAttribute;
import org.qiuhua.server.base.skill.ISkillMechanic;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.base.skill.selector.IPosSelector;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.config.ConditionExpression;
import org.qiuhua.server.module.skill.event.CastSkillEvent;
import org.qiuhua.server.module.skill.event.SkillCooldownChangedEvent;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SkillGroup {

    /**
     * 技能id
     */
    @Getter
    @NotNull
    private final String skillId;

    /**
     * 这个技能的冷却列表
     */
    private final ConcurrentHashMap<Entity, Long> cooldowns = new ConcurrentHashMap<>();

    /**
     * 技能的全局冷却
     */
    private static final ConcurrentHashMap<Entity, Long> globalCooldowns = new ConcurrentHashMap<>();

    /**
     * 是否启用了全局冷却
     */
    @Setter @Getter @Accessors(chain = true)
    private boolean offGCd = false;

    /**
     * 技能的冷却时间
     */
    @Setter @Getter @Accessors(chain = true)
    private PlaceholderDouble cooldown;

    /**
     * 蓝量消耗，支持占位符。
     */
    @Setter @Getter @Accessors(chain = true)
    private PlaceholderDouble magic;


    /**
     * 全部技能机制
     */
    @Setter @Getter @Accessors(chain = true)
    private List<ISkillMechanic> mechanics;

    /**
     * Cancel 技能机制列表
     * 技能被取消时执行，例如播放粒子效果、发送消息等
     */
    @Setter @Getter @Accessors(chain = true)
    private List<ISkillMechanic> cancelMechanics = new ArrayList<>();

    /**
     * Fail 技能机制列表
     * 技能组条件不通过时执行，例如发送失败提示消息
     */
    @Setter @Getter @Accessors(chain = true)
    private List<ISkillMechanic> failMechanics = new ArrayList<>();

    /**
     * 目标条件表达式
     */
    @Setter @Getter @Accessors(chain = true)
    private ConditionExpression targetConditionExpression;

    /**
     * 触发者条件表达式
     */
    @Setter @Getter @Accessors(chain = true)
    private ConditionExpression triggerConditionExpression;

    /**
     * 施法者条件表达式。
     */
    @Setter @Getter @Accessors(chain = true)
    private ConditionExpression conditionExpression;

    public SkillGroup(@NotNull String skillId, List<ISkillMechanic> mechanics) {
        this.skillId = skillId;
        this.mechanics = mechanics;
    }

    /**
     * 写入失败原因及附加诊断数据。
     *
     * @param metadata 技能元数据
     * @param failureType 失败类型
     * @param details 附加诊断数据
     */
    private void setFailure(SkillMetadata metadata, SkillFailureType failureType, Map<String, ?> details) {
        metadata.setFailureType(failureType);
        metadata.getMeta().put("fail_type", failureType.name().toLowerCase());
        details.forEach((key, value) -> metadata.getMeta().put(key, value));
    }

    /**
     * 使用当前失败类型执行 Fail 技能机制。
     *
     * @param metadata 技能元数据
     */
    private void executeFailMechanics(SkillMetadata metadata) {
        if(failMechanics.isEmpty()) return;
        SkillExecution execution = new SkillExecution(metadata, failMechanics);
        execution.start();
    }

    /**
     * 执行这个技能
     * <p>
     * 条件检查逻辑
     * <ul>
     *   <li>施法者条件：整体判断，不通过则全部走 failMechanics</li>
     *   <li>触发者条件（triggerConditionExpression）：整体判断，不通过则全部走 failMechanics</li>
     *   <li>目标条件（targetConditionExpression）：逐目标过滤，不通过的目标从列表中移除</li>
     *   <li>过滤后目标列表为空：视为释放失败，走 failMechanics，不消耗冷却和蓝量</li>
     * </ul>
     * 目标条件是逐目标过滤的——5个目标中3个满足条件，则只有这3个会执行技能机制，
     * 不满足的2个不会执行任何操作。如果全部目标都不满足条件，则整个技能视为释放失败。
     * </p>
     *
     * @param skillMetadata 技能元数据 全部动态数据都从此处获取
     * @return 是否成功释放
     */
    public boolean execute(SkillMetadata skillMetadata) {
        Entity casterEntity = skillMetadata.getCaster();

        if(casterEntity instanceof RPGPlayer player && player.getPlayerState() != PlayerState.Ready){
            setFailure(skillMetadata, SkillFailureType.PLAYER_NOT_READY, Map.of());
            return false;
        }

        if(casterEntity.isRemoved() || (casterEntity instanceof LivingEntity livingEntity && livingEntity.isDead())) return false;

        //启用了全局冷却 并且未冷却才触发
        if(offGCd && isGlobalCooldown(casterEntity)){
            double globalCooldown = getGlobalCooldown(casterEntity);
            setFailure(skillMetadata, SkillFailureType.GLOBAL_COOLDOWN, Map.of("cooldown", globalCooldown, "cooldown_remaining", globalCooldown));
            executeFailMechanics(skillMetadata);
            return false;
        }

        if(isCooldown(casterEntity)){
            double skillCooldown = getCooldown(casterEntity);
            setFailure(skillMetadata, SkillFailureType.COOLDOWN, Map.of("cooldown", skillCooldown, "cooldown_remaining", skillCooldown));
            executeFailMechanics(skillMetadata);
            return false;
        }

        //根技能才能触发事件
        if(!skillMetadata.isChildSkill()){
            CastSkillEvent.Pre castSkillPreEvent = new CastSkillEvent.Pre(this, casterEntity, skillMetadata);
            MinecraftServer.getGlobalEventHandler().call(castSkillPreEvent);
            if(castSkillPreEvent.isCancelled()) return false;
        }

        if(conditionExpression != null && !conditionExpression.evaluate(skillMetadata.getCaster(), skillMetadata)) {
            setFailure(skillMetadata, SkillFailureType.CONDITION, Map.of());
            executeFailMechanics(skillMetadata);
            return false;
        }
        if(triggerConditionExpression != null && !triggerConditionExpression.evaluate(skillMetadata.getTrigger(), skillMetadata)) {
            setFailure(skillMetadata, SkillFailureType.TRIGGER_CONDITION, Map.of());
            executeFailMechanics(skillMetadata);
            return false;
        }
        if(targetConditionExpression != null) {
            if(!skillMetadata.getTargets().isEmpty()) skillMetadata.setTargets(skillMetadata.getTargets().stream()
                    .filter(target -> targetConditionExpression.evaluate(target, skillMetadata)).toList());
            if(!skillMetadata.getPoss().isEmpty()) skillMetadata.setPoss(skillMetadata.getPoss().stream()
                    .filter(position -> targetConditionExpression.evaluate(position, skillMetadata)).toList());
        }
        if(skillMetadata.getTargets().isEmpty() && skillMetadata.getPoss().isEmpty()) {
            setFailure(skillMetadata, SkillFailureType.NO_TARGET, Map.of());
            executeFailMechanics(skillMetadata);
            return false;
        }
        double finalMagic = 0;
        if(magic != null) {
            finalMagic = magic.get(skillMetadata, null);
        }
        if(casterEntity instanceof RPGPlayer rpgPlayer && finalMagic != 0 && !rpgPlayer.reduceMagic(finalMagic)) {
            double magicCurrent = rpgPlayer.getMagic();
            setFailure(skillMetadata, SkillFailureType.INSUFFICIENT_MAGIC, Map.of("magic_missing", Math.max(0.0, finalMagic - magicCurrent), "magic_required", finalMagic, "magic_current", magicCurrent));
            executeFailMechanics(skillMetadata);
            return false;
        }

        Double finalCooldown = null;
        if(cooldown != null) {
            finalCooldown = cooldown.get(skillMetadata, null);
        }
        setCooldown(casterEntity, finalCooldown);

        List<ISkillMechanic> mechanics = this.mechanics;
        SkillExecution skillExecution = new SkillExecution(skillMetadata, mechanics);
        // 当技能被取消时，执行 cancel 机制列表
        // 这里则使用原始 meta 执行 cancel 机制列表
        if (!cancelMechanics.isEmpty()) {
            skillExecution.onCancel(execution -> {
                SkillExecution cancelSkillExecution = new SkillExecution(execution.getMetadata(), cancelMechanics);
                cancelSkillExecution.start();
            });
        }
        skillExecution.start();

        if(!skillMetadata.isChildSkill()){
            CastSkillEvent.Post castSkillPostEvent = new CastSkillEvent.Post(this, casterEntity, skillMetadata);
            MinecraftServer.getGlobalEventHandler().call(castSkillPostEvent);
        }
        return true;
    }



    public boolean execute(Entity caster, Entity trigger, ISelector selector){
        SkillMetadata skillMetadata = new SkillMetadata(caster, trigger);
        if(selector instanceof IPosSelector posSelector){
            skillMetadata.setPoss(posSelector.selectPos(skillMetadata));
        }else if(selector instanceof IEntitySelector entitySelector){
            skillMetadata.setTargets(entitySelector.selectEntities(skillMetadata));
        }
        return this.execute(skillMetadata);
    }


    /**
     * 检查这个技能是否在冷却
     *
     * @param casterEntity 施法者
     * @return
     */
    public boolean isCooldown(Entity casterEntity){
        return getCooldown(casterEntity) > 0.0F;
    }

    /**
     * 获取技能冷却时间 (秒)
     * @param casterEntity
     * @return
     */
    public double getCooldown(Entity casterEntity) {
        long time = TimeUtils.systemTimestamp();
        long last = cooldowns.getOrDefault(casterEntity, 0L);
        return time >= last ? 0.0 : (last - time) / 1000.0;
    }

    /**
     * 设置技能的冷却时间 (秒)
     * @param casterEntity
     * @param cooldown 单位秒
     */
    public void setCooldown(Entity casterEntity, @Nullable Double cooldown) {
        if(cooldown == null) return;
        if (cooldown > 0.0) {
            cooldowns.put(casterEntity, (long) (TimeUtils.systemTimestamp() + cooldown * 1000));
        } else {
            cooldowns.remove(casterEntity);
        }
        SkillCooldownChangedEvent skillCooldownChangedEvent = new SkillCooldownChangedEvent(casterEntity, this, cooldown);
        MinecraftServer.getGlobalEventHandler().call(skillCooldownChangedEvent);
    }


    /**
     * 设置全局冷却 (秒)
     * @param casterEntity
     * @param cooldown
     */
    public static void setGlobalCooldown(Entity casterEntity, double cooldown){
        if (cooldown > 0.0) {
            globalCooldowns.put(casterEntity, (long) (TimeUtils.systemTimestamp() + cooldown * 1000.0));
        } else {
            globalCooldowns.remove(casterEntity);
        }
    }

    /**
     * 获取全局冷却时间 (秒)
     * @param casterEntity
     * @return
     */
    public static double getGlobalCooldown(Entity casterEntity) {
        long time = TimeUtils.systemTimestamp();
        long last = globalCooldowns.getOrDefault(casterEntity, 0L);
        return time >= last ? 0.0 : (last - time) / 1000.0;
    }

    /**
     * 是否处于全局冷却中
     * @param casterEntity
     * @return
     */
    public static boolean isGlobalCooldown(Entity casterEntity){
        return getGlobalCooldown(casterEntity) > 0.0F;
    }


}
