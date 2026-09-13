package org.qiuhua.server.module.skill.mechanics;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 光环移除技能机制：从目标身上按名移除光环或普通buff。别名 auraremove。
 */
public class AuraRemoveMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    /**
     * 要移除的光环或buff名
     */
    @ConfigField(value = "name", defaultValue = "")
    @Getter @Setter
    private String name;



    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        if(!(entity instanceof IBuffEffect holder)) return;
        holder.removeBuffEffect(name);
    }

    @Override
    public void onCancelled(SkillExecution execution) {
    }
}