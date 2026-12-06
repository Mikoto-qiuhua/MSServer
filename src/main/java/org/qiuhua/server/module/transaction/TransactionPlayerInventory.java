package org.qiuhua.server.module.transaction;

import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.event.EventDispatcher;
import net.minestom.server.event.inventory.InventoryItemChangeEvent;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 事务使用的玩家背包实现。
 *
 * <p>普通槽位读取沿用父类；整笔事务通过 {@link #writeSlot(int, ItemStack)} 直接更新内存，
 * 提交成功后再统一补发槽位刷新、物品变更事件和手持槽装备同步。</p>
 */
public final class TransactionPlayerInventory extends PlayerInventory {

    private final RPGPlayer player;

    public TransactionPlayerInventory(RPGPlayer player) {
        this.player = player;
    }

    /**
     * 生成已校验背包槽位的内存变更，供整笔事务应用和恢复。
     *
     * @param slot 已校验的普通背包槽位
     * @param after 扣除后的不可变物品栈，扣空时使用 ItemStack.AIR
     * @return 槽位变更
     */
    AssetChange planSlotChange(int slot, ItemStack after) {
        ItemStack before = getItemStack(slot);
        return new AssetChange(
                () -> writeSlot(slot, after),
                () -> writeSlot(slot, before));
    }

    /**
     * 在玩家所属 tick 只更新槽位内存。成功后由 Plan 统一同步。
     *
     * @param slot 规划时校验过的槽位
     * @param stack 已准备好的物品栈
     */
    private synchronized void writeSlot(int slot, ItemStack stack) {
        itemStacks[slot] = stack;
    }

    /**
     * 提交成功后补发槽位刷新和物品变更事件，并同步手持槽对应的装备属性与外观。
     *
     * @param slot 已提交的槽位
     * @param before 提交前物品
     * @param after 提交后物品
     */
    void publishSlotChange(int slot, ItemStack before, ItemStack after) {
        sendSlotRefresh(slot, after);
        EventDispatcher.call(new InventoryItemChangeEvent(this, slot, before, after));
        if (slot == player.getHeldSlot()) {
            player.updateEquipmentAttributes(before, after, EquipmentSlot.MAIN_HAND);
            player.syncEquipment(EquipmentSlot.MAIN_HAND, after);
        }
    }
}
