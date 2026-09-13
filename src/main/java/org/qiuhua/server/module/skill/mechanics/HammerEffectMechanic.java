package org.qiuhua.server.module.skill.mechanics;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.arcartx.core.effect.ArcartXEffectManager;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 在实体或坐标目标位置播放 ArcartX 锤地裂缝特效。
 */
public class HammerEffectMechanic extends AbstractSkillMechanic<ISelector>
        implements ITargetedEntitySkill, ITargetedPosSkill {

    /**
     * 特效半径，单位为方块。
     */
    @ConfigField(value = "radius", defaultValue = "3.0")
    private float radius = 3.0f;

    /**
     * 特效深度，单位由客户端锤地特效协议解释。
     */
    @ConfigField(value = "depth", defaultValue = "0.3")
    private float depth = 0.3f;

    /**
     * 特效进入时间，单位为毫秒。
     */
    @ConfigField(value = "in", defaultValue = "10")
    private int in = 10;

    /**
     * 特效保持时间，单位为毫秒。
     */
    @ConfigField(value = "keep", defaultValue = "40")
    private int keep = 40;

    /**
     * 特效退出时间，单位为毫秒。
     */
    @ConfigField(value = "out", defaultValue = "20")
    private int out = 20;

    /**
     * 特效动画类型，只支持 0、1、2。
     */
    @ConfigField(value = "mode", defaultValue = "0")
    private int mode = 0;

    /**
     * 初始化锤地特效参数。专属参数由 ConfigMapper 直接映射，不进行占位符解析。
     *
     * @param config 技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
    }

    /**
     * 在实体目标位置播放锤地特效，并同步给该实体的观察者。
     *
     * @param execution 当前技能执行实例
     * @param entity    实体目标
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        if (entity == null || entity.isRemoved() || entity.getInstance() == null) {
            return;
        }
        play(execution, entity, entity.getPosition());
    }

    /**
     * 在坐标目标位置播放锤地特效，并同步给同一实例附近的玩家。
     *
     * @param execution 当前技能执行实例
     * @param position  坐标目标
     */
    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        Entity caster = execution.getMetadata().getCaster();
        if (caster == null || caster.getInstance() == null || position == null) {
            return;
        }
        play(execution, null, position);
    }

    /**
     * 锤地特效不持有需要取消的服务端资源。
     *
     * @param execution 被取消的技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    private void play(SkillExecution execution, Entity target, Pos position) {
        if (target != null) {
            ArcartXEffectManager.spawnHammerCrackEffect(target, radius, depth, in, keep, out, mode);
            return;
        }
        ArcartXEffectManager.spawnHammerCrackEffect(
                execution.getMetadata().getCaster().getInstance(), position, radius, depth, in, keep, out, mode);
    }

}
