package org.qiuhua.server.module.skill.event;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.trait.EntityEvent;
import org.qiuhua.server.module.skill.skills.SkillGroup;

public class SkillCooldownChangedEvent implements EntityEvent {

    @Getter
    private final Entity entity;

    @Getter
    private final SkillGroup skillGroup;

    @Getter
    private final double skillCoolDown;

    public SkillCooldownChangedEvent(Entity entity, SkillGroup skillGroup, double skillCoolDown){
        this.entity = entity;
        this.skillGroup = skillGroup;
        this.skillCoolDown = skillCoolDown;
    }
}
