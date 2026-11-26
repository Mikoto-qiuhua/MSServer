package org.qiuhua.server.module.combat.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.EntityEvent;
import org.qiuhua.server.module.combat.CombatData;

import java.util.ArrayList;
import java.util.List;

public class CombatDamageCalculateEvent implements EntityEvent, CancellableEvent {

    /**
     * 受到伤害的实体
     */
    @Getter
    private final Entity entity;

    @Setter
    private boolean cancelled = false;

    @Getter
    protected final CombatData combatData;


    public CombatDamageCalculateEvent(Entity entity, CombatData combatData){
        this.entity = entity;
        this.combatData = combatData;
    }



    /**
     * 伤害计算开始
     * 在计算之前
     */
    public static class Start extends CombatDamageCalculateEvent {
        public Start(Entity entity, CombatData combatData) {
            super(entity, combatData);
        }
    }


    /**
     * 伤害计算结束后
     * 伤害结果已经计算出来了
     */
    public static class End extends CombatDamageCalculateEvent {
        @Getter
        private float damage;

        public End(Entity entity, CombatData combatData, float damage) {
            super(entity, combatData);
            this.damage = damage;
        }


        public void setDamage(float damage) {
            this.damage = damage;
            combatData.setAmount(damage);
        }

    }





    @Override
    public boolean isCancelled() {
        return cancelled;
    }
}
