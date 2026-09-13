package org.qiuhua.server.module.skill.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.EntityEvent;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

public class CastSkillEvent implements EntityEvent, CancellableEvent {

    @Getter
    private final Entity entity;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    public SkillGroup skillGroup;

    @Setter
    @Getter
    public SkillMetadata skillMetadata;

    public CastSkillEvent(SkillGroup skillGroup, Entity casterEntity, SkillMetadata skillMetadata){
        this.entity = casterEntity;
        this.skillGroup = skillGroup;
        this.skillMetadata = skillMetadata;
    }

    /**
     * 释放技能之前
     */
    public static class Pre extends CastSkillEvent{
        public Pre(SkillGroup skillGroup, Entity casterEntity, SkillMetadata skillMetadata){
            super(skillGroup, casterEntity, skillMetadata);
        }
    }


    /**
     * 释放技能之后
     */
    public static class Post extends CastSkillEvent{

        public Post(SkillGroup skillGroup, Entity casterEntity, SkillMetadata skillMetadata){
            super(skillGroup, casterEntity, skillMetadata);
        }
    }





}
