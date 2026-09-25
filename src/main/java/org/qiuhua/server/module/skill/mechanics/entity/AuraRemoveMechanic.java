package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.buff.AuraBuffEffect;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 光环移除技能机制：从目标身上按名移除光环。别名 auraremove。
 */
public class AuraRemoveMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    /**
     * 要移除的光环名。
     */
    @ConfigField(value = "name", defaultValue = "")
    @Getter @Setter
    private String name = "";

    /**
     * 是否触发光环的 onEnd 回调；为 false 时直接移除且不触发回调。
     */
    @ConfigField(value = "onEnd", defaultValue = "false")
    @Getter @Setter
    private boolean onEnd = false;

    /**
     * 仅移除 AuraBuffEffect，并按配置决定是否触发 onEnd。
     *
     * @param execution 当前技能执行实例
     * @param entity    实体目标
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        if (!(entity instanceof IBuffEffect holder)) return;
        if (name == null || name.isBlank()) return;
        String buffName = name.trim();

        AbstractBuffEffect buff = holder.getBuffEffects().get(buffName);
        if (!(buff instanceof AuraBuffEffect)) return;
        if (onEnd) {
            holder.stopBuffEffect(buffName);
        } else {
            holder.removeBuffEffect(buffName);
        }
    }

    /**
     * 该机制不持有需要取消的服务端资源。
     *
     * @param execution 被取消的技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }
}