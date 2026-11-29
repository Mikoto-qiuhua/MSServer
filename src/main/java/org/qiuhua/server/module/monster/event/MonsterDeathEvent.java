package org.qiuhua.server.module.monster.event;

import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.trait.EntityInstanceEvent;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;

@Getter
public final class MonsterDeathEvent implements EntityInstanceEvent {
    private final AbstractMonsterEntity<?> entity;
    private final Instance instance;
    private final @Nullable Entity killer;

    /**
     * @param entity 死亡的怪物
     * @param instance 死亡时所在的实例
     * @param killer 造成最后一击的实体，可为空
     */
    public MonsterDeathEvent(AbstractMonsterEntity<?> entity, Instance instance, @Nullable Entity killer) {
        this.entity = entity;
        this.instance = instance;
        this.killer = killer;
    }
}
