package org.qiuhua.server.module.itemspace;

import net.minestom.server.MinecraftServer;
import net.minestom.server.item.ItemStack;
import net.minestom.server.utils.Range;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigManager;


import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemspace.command.ItemSpaceCommand;
import org.qiuhua.server.module.itemspace.config.ItemSpaceConfigData;
import org.qiuhua.server.module.itemspace.config.ItemSpaceFileConfig;
import org.qiuhua.server.module.itemspace.database.ItemSpaceDataModule;
import org.qiuhua.server.module.itemspace.event.ItemSpacePutItemEvent;
import org.qiuhua.server.module.itemspace.event.ItemSpaceTakeItemEvent;
import org.qiuhua.server.module.itemspace.ui.ItemSpaceMainUi;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.ItemUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ItemSpaceManager {


    public static void init(){
        ConfigManager.loadConfig("itemspace", "spaces", new ItemSpaceFileConfig());
        ConfigManager.loadConfig("itemspace", "ui", new ItemSpaceMainUi());
        new ItemSpaceCommand();
        DatabaseManager.register(new ItemSpaceDataModule());
    }


    /**
     * 给玩家创建一个物品空间
     * @param rpgPlayer
     * @param itemSpaceId
     * @return
     */
    public static boolean createItemSpace(RPGPlayer rpgPlayer, String itemSpaceId){
        //玩家登入且数据加载完成后才能执行
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;

        ItemSpaceConfigData itemSpaceConfigData = ItemSpaceFileConfig.allItemSpaceConfig.get(itemSpaceId);
        if(itemSpaceConfigData == null) return false;
        ItemSpaceData itemSpaceData = new ItemSpaceData(rpgPlayer, itemSpaceConfigData, UUID.randomUUID());
        rpgPlayer.getItemSpaceMap().put(itemSpaceData.getSpaceUUID(), itemSpaceData);
        MSLogger.debug(rpgPlayer,"创建了一个 {}/{} 物品空间", itemSpaceData.getSpaceName(), itemSpaceData.getSpaceUUID());
        return true;
    }

    /**
     * 给玩家的指定空间添加指定数量的物品
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @param itemStack
     * @param amount
     * @return 成功返回槽位id 否则返回null
     */
    @Nullable
    public static Integer putItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, ItemStack itemStack, int amount){
        //玩家登入且数据加载完成后才能执行
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return null;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return null;
        if(!itemSpaceData.checkItemPutCondition(rpgPlayer, itemStack)) return null;
        ItemSpacePutItemEvent itemSpacePutItemEvent = new ItemSpacePutItemEvent(rpgPlayer, itemSpaceData, itemStack, amount);
        MinecraftServer.getGlobalEventHandler().call(itemSpacePutItemEvent);
        if(itemSpacePutItemEvent.isCancelled()) return null;
        return itemSpaceData.putItem(itemStack, itemSpacePutItemEvent.getAmount());
    }
    public static Integer putItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, ItemStack itemStack){
        return putItem(rpgPlayer, itemSpaceUUID, itemStack, itemStack.amount());
    }


    /**
     * 尝试向全部可用的仓库添加物品
     * 只有开启了自动拾取的仓库才会尝试添加
     * @param rpgPlayer
     * @param itemStack
     * @return 结果为null则代表失败 返回的有效结果中 key是对应的物品空间对象 value是对应槽位
     */
    @Nullable
    public static Map.Entry<ItemSpaceData, Integer> autoAddItem(RPGPlayer rpgPlayer, ItemStack itemStack){
        Map.Entry<ItemSpaceData, Integer> result = null;
        for(Map.Entry<UUID, ItemSpaceData> entry: rpgPlayer.getItemSpaceMap().entrySet()){
            UUID uuid = entry.getKey();
            ItemSpaceData itemSpaceData = entry.getValue();
            if(!itemSpaceData.isAutoPickup()) continue;
            Integer slot = putItem(rpgPlayer, uuid, itemStack);
            if(slot != null){
                result = Map.entry(itemSpaceData, slot);
                break;
            };
        }
        return result;
    }



    /**
     * 给玩家的指定空间指定槽位添加指定数量的物品
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @param itemStack
     * @param amount
     * @return
     */
    public static boolean putItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, int slotId, ItemStack itemStack, int amount){
        //玩家登入且数据加载完成后才能执行
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return false;
        if(!itemSpaceData.checkItemPutCondition(rpgPlayer, itemStack)) return false;
        ItemSpacePutItemEvent itemSpacePutItemEvent = new ItemSpacePutItemEvent(rpgPlayer, itemSpaceData, itemStack, amount);
        MinecraftServer.getGlobalEventHandler().call(itemSpacePutItemEvent);
        if(itemSpacePutItemEvent.isCancelled()) return false;
        return itemSpaceData.putItem(slotId, itemStack, itemSpacePutItemEvent.getAmount());
    }
    public static boolean putItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, int slotId, ItemStack itemStack){
        return putItem(rpgPlayer, itemSpaceUUID, slotId, itemStack, itemStack.amount());
    }


    /**
     * 指定玩家的指定空间拿取物品
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @param slotId
     * @return
     */
    public static ItemStack takeItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, int slotId, int amount){
        //玩家登入且数据加载完成后才能执行
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return ItemStack.AIR;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return ItemStack.AIR;
        ItemStack itemStack = itemSpaceData.getSlotItem(slotId);
        ItemSpaceTakeItemEvent itemSpaceTakeItemEvent = new ItemSpaceTakeItemEvent(rpgPlayer, itemSpaceData, slotId, amount, itemStack);
        MinecraftServer.getGlobalEventHandler().call(itemSpaceTakeItemEvent);
        if(itemSpaceTakeItemEvent.isCancelled()) return ItemStack.AIR;
        return itemSpaceData.takeItem(itemSpaceTakeItemEvent.getSlotId(), itemSpaceTakeItemEvent.getAmount());
    }

    /**
     * 查询其所有仓库中指定物品的总数量和槽位明细。
     *
     * @param rpgPlayer 所查询的玩家
     * @param itemId 物品库 ID
     * @return 数量快照。玩家未登录、ID 为空或没有匹配物品时，总数为 0 且明细为空
     */
    public static ItemAmountDetails findItemAmounts(RPGPlayer rpgPlayer, String itemId) {
        if(rpgPlayer.getPlayerState() != PlayerState.Ready || itemId == null || itemId.isEmpty()){
            return new ItemAmountDetails(0, List.of());
        }
        return findItemAmounts(itemId, rpgPlayer.getItemSpaceMap().values().stream().toList());
    }


    public static ItemAmountDetails findItemAmounts(String itemId, List<ItemSpaceData> itemSpaceDataList){
        List<ItemSlotAmount> slots = new ArrayList<>();
        long totalAmount = 0;
        for (ItemSpaceData itemSpaceData : itemSpaceDataList) {
            //空间查找物品数量
            for(ItemSlotAmount itemSlotAmount : itemSpaceData.findItemAmounts(itemId)){
                slots.add(itemSlotAmount);
                totalAmount += itemSlotAmount.amount;
            }
        }
        return new ItemAmountDetails(totalAmount, slots);
    }

    /**
     * 在玩家所属 tick 按物品库 ID 从其所有仓库扣除指定数量的物品。
     * 库存充足时按匹配的槽位扣减，库存不足时保留原有库存。
     *
     * @param rpgPlayer 仓库所属玩家
     * @param itemId 物品库 ID
     * @param amount 要扣除的正数数量
     * @return 足额扣除时返回 true，玩家未登录、参数无效或库存不足时返回 false
     */
    public static boolean deductItem(RPGPlayer rpgPlayer, String itemId, long amount) {
        if (amount <= 0) return false;
        ItemAmountDetails details = findItemAmounts(rpgPlayer, itemId);
        if (details.totalAmount() < amount) return false;
        long remaining = amount;
        for (ItemSlotAmount slot : details.slots()) {
            if (slot.amount() <= 0) continue;
            int deducted = (int) Math.min(remaining, slot.amount());
            slot.itemSpaceData().deductItem(slot.slotId(), deducted);
            remaining -= deducted;
            if (remaining == 0) break;
        }
        return true;
    }


    /**
     * @param totalAmount 所有匹配槽位的物品总数
     * @param slots 匹配槽位的明细列表
     */
    public record ItemAmountDetails(long totalAmount, List<ItemSlotAmount> slots) {
    }

    /**
     * @param itemSpaceData 空间对象
     * @param slotId 空间槽位 ID
     * @param amount 此槽位的实际堆叠数量
     */
    public record ItemSlotAmount(ItemSpaceData itemSpaceData, int slotId, int amount) {
    }


    
    
    
    
    /**
     * 切换自动拾取
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @return
     */
    public static boolean switchAutoPickup(RPGPlayer rpgPlayer, UUID itemSpaceUUID){
        //玩家登入且数据加载完成后才能执行
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return false;
        if(itemSpaceData.getItemSpaceConfigData().checkAutoPickupCondition(rpgPlayer)){
            itemSpaceData.setAutoPickup(!itemSpaceData.isAutoPickup());
            return true;
        }
        return false;
    }

    /**
     * 切换某个物品条件的状态
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @param conditionId
     * @return
     */
    public static boolean switchItemCondition(RPGPlayer rpgPlayer, UUID itemSpaceUUID, String conditionId){
        //玩家登入且数据加载完成后才能执行
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return false;
        return itemSpaceData.switchItemCondition(conditionId);
    }






}
