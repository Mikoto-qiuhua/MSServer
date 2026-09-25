package org.qiuhua.server.module.skill.mechanics.entity;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.arcartx.core.effect.ArcartXEffectManager;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 在实体或坐标目标位置播放带唯一标识的 ArcartX 模型特效。
 */
public class ModelEffectMechanic extends AbstractSkillMechanic<ISelector>
        implements ITargetedEntitySkill, ITargetedPosSkill {

    /**
     * 模型 ID。
     */
    @ConfigField(value = "modelID", defaultValue = "")
    private String modelId = "";

    /**
     * 特效唯一标识，用于客户端后续移除该特效。
     */
    @ConfigField(value = "identifier", defaultValue = "")
    private String identifier = "";

    /**
     * 模型播放的动画名称。
     */
    @ConfigField(value = "animation", defaultValue = "")
    private String animation = "";

    /**
     * 动画播放速度，支持占位符。
     */
    @ConfigField(value = "speed", defaultValue = "1")
    private String speed = "1";

    /**
     * 模型缩放倍率，支持占位符。
     */
    @ConfigField(value = "scale", defaultValue = "1")
    private String scale = "1";

    /**
     * 特效保持时间，单位为毫秒，支持占位符。
     */
    @ConfigField(value = "keepTime", defaultValue = "1000")
    private String keepTime = "1000";

    /**
     * 是否启用模型发光效果。
     */
    @ConfigField(value = "glow", defaultValue = "false")
    private boolean glow;

    /**
     * 实体目标模式下是否同步实体俯仰角。
     */
    @ConfigField(value = "followPitch", defaultValue = "false")
    private boolean followPitch;

    /**
     * 实体目标模式下是否同步实体偏航角。
     */
    @ConfigField(value = "followYaw", defaultValue = "false")
    private boolean followYaw;

    private PlaceholderDouble speedPlaceholder;
    private PlaceholderDouble scalePlaceholder;
    private PlaceholderInt keepTimePlaceholder;

    /**
     * 初始化模型特效的占位符参数。
     *
     * @param config 当前技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        speedPlaceholder = PlaceholderManager.doubleValue(speed, 1.0);
        scalePlaceholder = PlaceholderManager.doubleValue(scale, 1.0);
        keepTimePlaceholder = PlaceholderManager.intValue(keepTime, 0);
    }

    /**
     * 模型特效不持有需要取消的服务端资源。
     *
     * @param execution 被取消的技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 将模型特效绑定到实体目标，并发送给该实体的观察者。
     *
     * @param execution 当前技能执行实例
     * @param entity    实体目标
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        EffectPosition effectPosition = EffectPosition.Companion.followEntity(entity, 0.0, 0.0, 0.0, 0.0f, 0.0f, 0.0f, followPitch, followYaw);
        double speedValue = speedPlaceholder.get(execution.getMetadata(), entity);
        float scaleValue = scalePlaceholder.get(execution.getMetadata(), entity).floatValue();
        int keepTimeValue = keepTimePlaceholder.get(execution.getMetadata(), entity);
        ArcartXEffectManager.spawnModelEffect(entity, identifier, modelId, animation, speedValue, scaleValue, keepTimeValue, glow, effectPosition);
    }

    /**
     * 在坐标目标位置播放模型特效，并发送给同一实例内附近的玩家。
     *
     * @param execution 当前技能执行实例
     * @param position  坐标目标
     */
    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        Entity caster = execution.getMetadata().getCaster();
        double speedValue = speedPlaceholder.get(execution.getMetadata(), null);
        float scaleValue = scalePlaceholder.get(execution.getMetadata(), null).floatValue();
        int keepTimeValue = keepTimePlaceholder.get(execution.getMetadata(), null);
        ArcartXEffectManager.spawnModelEffect(caster.getInstance(), identifier, position, modelId, animation, speedValue, scaleValue, keepTimeValue, glow);
    }



}
