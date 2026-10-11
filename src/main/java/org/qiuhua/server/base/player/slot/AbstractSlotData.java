package org.qiuhua.server.base.player.slot;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.item.ItemStack;
import org.graalvm.polyglot.Value;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.config.PlayerConfig;
import org.qiuhua.server.module.player.slot.SlotDefinition;
import org.qiuhua.server.module.player.slot.SlotType;
import org.qiuhua.server.utils.ItemUtils;
import org.qiuhua.server.utils.script.JavaScript;

import java.util.Map;

public abstract class AbstractSlotData{
    @Getter
    protected final SlotDefinition slotDefinition;

    @Getter
    protected ItemStack itemStack = ItemStack.AIR;

    protected final RPGPlayer rpgPlayer;

    /**
     * 槽位是否被当前装备规则锁定。
     */
    @Getter @Setter
    protected boolean locked = false;


    public AbstractSlotData(SlotDefinition slotDefinition, RPGPlayer rpgPlayer){
        this.slotDefinition = slotDefinition;
        this.rpgPlayer = rpgPlayer;
    }


    /**
     * 放入物品
     * @param itemStack 要放入的物品
     * @return 返回旧物品
     */
    public ItemStack put(ItemStack itemStack){
        ItemStack oldItem = this.itemStack;
        this.itemStack = itemStack;
        onPut();
        return oldItem;
    }

    /**
     * 拿物品
     * @return 返回拿出的物品
     */
    public ItemStack take(){
        ItemStack oldItem = this.itemStack;
        this.itemStack = ItemStack.AIR;
        onTake();
        return oldItem;
    }


    /**
     * 放入后执行的东西
     */
    public abstract void onPut();

    /**
     * 拿出后执行的动作
     */
    public abstract void onTake();

    /**
     * 检查放入条件
     * @return
     */
    public boolean checkCondition(ItemStack itemStack){
        if(itemStack.isAir()) return true;

        //检查槽位是否被锁定
        if(isLocked()){
            String message = PlayerConfig.getMessage("slotLocked", rpgPlayer);
            if(message != null) rpgPlayer.sendTopMessage(5, message);
            return false;
        }

        //设置了冲突槽位的话 检查对应槽位类型是否有对应id的物品
        SlotType duplicateScope = slotDefinition.getDuplicateScope();
        if(duplicateScope != null){
            String itemId = ItemManager.getItemId(itemStack);
            if(itemId == null) return false;
            for(AbstractSlotData slotData : rpgPlayer.getSlotDataMap().values()){
                //槽位类型不匹配 跳过
                if(slotData.slotDefinition.getSlotType() != duplicateScope) continue;
                String nowItemId = ItemManager.getItemId(slotData.itemStack);
                //有一样的直接结束返回false
                if(nowItemId != null && nowItemId.equals(itemId)) {
                    String message = PlayerConfig.getMessage("slotItemRepeat", rpgPlayer);
                    if(message != null) rpgPlayer.sendTopMessage(5, message);
                    return false;
                };
            }
        }

        SlotDefinition.LockRule lockRule = slotDefinition.getLockRule();
        if(lockRule != null && !canApplyLockRule(slotDefinition.getSlotId(), itemStack)){
            String message = PlayerConfig.getMessage("lockTargetOccupied", rpgPlayer);
            if(message != null) rpgPlayer.sendTopMessage(5, message);
            return false;
        }

        //检查前置需求槽位是否已有物品
        for(String requiredSlotId : slotDefinition.getRequiredSlots()){
            AbstractSlotData requiredSlot = rpgPlayer.getSlotDataMap().get(requiredSlotId);
            if(requiredSlot == null || requiredSlot.getItemStack().isAir()){
                String message = PlayerConfig.getMessage("requiredSlotEmpty", rpgPlayer);
                if(message != null) rpgPlayer.sendTopMessage(5, message);
                return false;
            }
        }

        String condition = slotDefinition.getCondition();
        if(condition.isEmpty()) return true;
        Map<String, Object> contextBinding = Map.of(
                "player", rpgPlayer,
                "item", itemStack
        );

        Boolean value = JavaScript.executeInline(condition, contextBinding, Value::asBoolean);
        if(value == null || !value){
            String message = PlayerConfig.getMessage("slotCondition", rpgPlayer);
            if(message != null) rpgPlayer.sendTopMessage(5, message);
            return false;
        }
        return true;
    }


    /**
     * 检查待放入物品触发锁定后，目标槽位是否均为空。
     * @param sourceSlotId 待放入物品的来源槽位 ID
     * @param itemStack 待放入的物品
     * @return 允许应用锁定规则时返回 true
     */
    private boolean canApplyLockRule(String sourceSlotId, ItemStack itemStack){
        SlotDefinition.LockRule lockRule = getMatchedLockRule(sourceSlotId, itemStack);
        if(lockRule == null) return true;
        for(String targetSlotId : lockRule.slots()){
            AbstractSlotData targetSlot = rpgPlayer.getSlotDataMap().get(targetSlotId);
            if(targetSlot != null && !targetSlotId.equals(sourceSlotId) && !targetSlot.getItemStack().isAir()) return false;
        }
        return true;
    }


    /**
     * 获取当前物品实际命中的锁定规则。
     * @param slotId 物品所在槽位 ID
     * @param itemStack 待检查物品
     * @return 命中的规则；无规则或未命中时返回 null
     */
    @Nullable
    public SlotDefinition.LockRule getMatchedLockRule(String slotId, ItemStack itemStack){
        if(itemStack.isAir()) return null;
        AbstractSlotData slotData = rpgPlayer.getSlotDataMap().get(slotId);
        if(slotData == null) return null;
        SlotDefinition.LockRule lockRule = slotData.getSlotDefinition().getLockRule();
        if(lockRule == null) return null;
        for(Object value : lockRule.values()){
            if(ItemUtils.hasTag(itemStack, lockRule.path(), value)) return lockRule;
        }
        return null;
    }
}
