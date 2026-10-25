package org.qiuhua.server.module.enchantment.event;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.trait.EntityEvent;

/** 附魔有效等级变更后的事件；newLevel 为 0 表示该附魔已移除。 */
@Getter
public class EnchantmentLevelChangeEvent implements EntityEvent {

    private final Entity entity;
    private final String enchantmentId;
    private final int oldLevel;
    private final int newLevel;

    public EnchantmentLevelChangeEvent(Entity entity, String enchantmentId, int oldLevel, int newLevel) {
        this.entity = entity;
        this.enchantmentId = enchantmentId;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
    }
}
