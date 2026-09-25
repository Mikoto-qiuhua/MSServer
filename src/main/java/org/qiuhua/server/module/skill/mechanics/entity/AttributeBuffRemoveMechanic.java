package org.qiuhua.server.module.skill.mechanics.entity;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.buff.AttributeBuffEffect;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 属性 Buff 移除技能机制：按名停止目标身上的属性 Buff，并始终触发 onEnd。
 */
public class AttributeBuffRemoveMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    /**
     * 要移除的属性 Buff 标识。
     */
    @ConfigField(value = "name", defaultValue = "")
    private String name = "";

    /**
     * 仅停止目标身上的 AttributeBuffEffect，并触发其 onEnd 回调。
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
        if (buff instanceof AttributeBuffEffect) {
            holder.stopBuffEffect(buffName);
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
