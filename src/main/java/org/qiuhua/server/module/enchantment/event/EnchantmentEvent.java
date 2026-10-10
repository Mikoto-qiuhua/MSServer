package org.qiuhua.server.module.enchantment.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.EntityEvent;
import org.qiuhua.server.module.enchantment.EnchantmentNBTData;

/** 实体附魔状态修改前的可取消事件，在调用方所在的线程同步派发。 */
public class EnchantmentEvent implements EntityEvent, CancellableEvent {

    @Getter
    private final Entity entity;


    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }




    public EnchantmentEvent(Entity entity) {
        this.entity = entity;
    }

    /**
     * 附魔激活或等级覆盖前派发，取消后不检查冲突、不写入等级、不注册触发器。
     * 装备刷新时数据为同类型附魔的合并等级，UUID 不对应某一条物品附魔。
     */
    public static class Add extends EnchantmentEvent{

        @Getter
        private final EnchantmentNBTData enchantmentNBTData;

        public Add(Entity entity, EnchantmentNBTData enchantmentNBTData) {
            super(entity);
            this.enchantmentNBTData = enchantmentNBTData;
        }
    }

    /** 附魔移除前派发，包含批量清理和装备刷新；取消后保留等级及触发器。 */
    public static class Remove extends EnchantmentEvent{

        @Getter
        private final String enchantmentId;

        public Remove(Entity entity, String enchantmentId) {
            super(entity);
            this.enchantmentId = enchantmentId;
        }
    }






}
