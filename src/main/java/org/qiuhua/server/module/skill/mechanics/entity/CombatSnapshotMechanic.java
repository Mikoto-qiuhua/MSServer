package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.combat.CombatAttackerSnapshot;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 基于战斗组配置结算伤害的技能机制。
 */
public class CombatSnapshotMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    /**
     * 快照id
     */
    @ConfigField(value = "snapshot", defaultValue = "")
    @Getter @Setter @Accessors(chain = true)
    private String key = "";


    /**
     * 当整个技能被取消时调用。
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 将目标的数据存储起来
     * 后续将其作为攻击者数据使用
     * 存储位置为skill中的meta 存储格式 CombatSnapshot.key
     *
     * @param skillExecution 技能执行实例
     * @param entity 目标实体
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        CombatAttackerSnapshot combatAttackerSnapshot = new CombatAttackerSnapshot(entity);
        skillExecution.getMetadata().getMeta().put("CombatSnapshot." + key, combatAttackerSnapshot);
    }
}
