package org.qiuhua.server.module.itemspace;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.Main;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.itemspace.config.ItemSpaceConfigData;
import org.qiuhua.server.module.itemspace.config.ItemSpaceFileConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.ItemUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
public class ItemSpaceData {



    /**
     * 这个空间引用的配置
     * 这样可以实现仓库升级 去更换一个引用的配置
     */
    @Getter @Setter
    private ItemSpaceConfigData itemSpaceConfigData;

    /**
     * 所属的玩家对象
     */
    @Getter
    private final UUID playerUUID;


    /**
     * 这里所指的是空间的uuid 用于索引对应的空间
     */
    @Getter
    private final UUID spaceUUID;

    /**
     * 这里是自定义的空间名称
     */
    @Getter
    private String spaceName;

    /**
     * 是否自动拾取物品
     */
    @Getter
    private boolean isAutoPickup;


    /**
     * 物品的存储列表
     */
    @Getter
    private final ConcurrentHashMap<Integer, ItemPile> itemMap = new ConcurrentHashMap<>();

    /**
     * 启用的物品条件列表
     * 实际条件在ItemSpaceConfigData内获取
     * 这里只是记录了玩家启用了哪些条件
     */
    @Getter
    private final List<String> enableItemConditionList = new ArrayList<>();


    public ItemSpaceData(RPGPlayer rpgPlayer, ItemSpaceConfigData itemSpaceConfigData, UUID spaceUUID){
        this.itemSpaceConfigData = itemSpaceConfigData;
        this.spaceUUID = spaceUUID;
        this.playerUUID = rpgPlayer.getUuid();
        this.spaceName = itemSpaceConfigData.getId();
        isAutoPickup = itemSpaceConfigData.isAutoPickup_enable();
        //如果为无限槽位 则默认解锁1格
        if(itemSpaceConfigData.getSizeMax() <= -1){
            itemMap.put(0, new ItemPile());
        }else {
            //解锁指定数量的槽位
            for(int i = 0; i < itemSpaceConfigData.getSizeMax(); i++) {
                itemMap.put(i, new ItemPile());
            }
        }
        enableItemConditionList.addAll(itemSpaceConfigData.getItemConditionList().keySet());
    }

    /**
     * 添指定数量的物品
     * @param itemStack
     * @param amount
     * @return 成功返回槽位id 否则返回null
     */
    @Nullable
    public Integer putItem(ItemStack itemStack, int amount){
        Integer firstEmptySlot = null;
        ItemPile firstEmptyItemPile = null;
        //先尝试合并到第一个相同的
        for(Map.Entry<Integer, ItemPile> entry : itemMap.entrySet()){
            int slotId = entry.getKey();
            ItemPile itemPile = entry.getValue();
            //记录第一个空槽
            if (firstEmptySlot == null && itemPile.itemStack == ItemStack.AIR) {
                firstEmptySlot = entry.getKey();
                firstEmptyItemPile = entry.getValue();
                continue; //空槽不处理合并
            }
            //这里检查是可以堆叠
            if(ItemUtils.isStacking(itemStack, itemPile.itemStack)){
                itemPile.amount += amount;
                MSLogger.debug("{} 空间槽位 {} 新增物品 {} 个 | 当前数量 {}", spaceUUID, entry.getKey(), amount, itemPile.amount);
                return slotId; //合并成功
            }
        }
        //如果没有可合并的那就要放到第一个空槽位
        //先检查是否是无限容量,是无限容量的情况下 没有空槽位则创建一个
        if(firstEmptySlot == null && itemSpaceConfigData.getSizeMax() <= -1){
            firstEmptySlot = itemMap.size();
            firstEmptyItemPile = new ItemPile();
            itemMap.put(firstEmptySlot, firstEmptyItemPile);
        }
        //有空槽位时放到第一个槽位
        if(firstEmptySlot != null){
            firstEmptyItemPile.itemStack = itemStack.withAmount(1);
            firstEmptyItemPile.amount = amount;
            MSLogger.debug("{} 空间槽位 {} 新增物品 {} 个 | 当前数量 {}", spaceUUID, firstEmptySlot, amount, firstEmptyItemPile.amount);
            return firstEmptySlot;
        }
        return null;
    }


    /**
     * 指定槽位添加指定数量的物品
     * @param slotId
     * @param amount
     * @param itemStack
     * @return
     */
    public boolean putItem(int slotId, ItemStack itemStack, int amount){
        ItemPile itemPile = itemMap.get(slotId);
        if(itemPile == null) return false;
        //这里检查是可以堆叠
        if(ItemUtils.isStacking(itemStack, itemPile.itemStack) || itemPile.itemStack == ItemStack.AIR){
            itemPile.itemStack = itemStack.withAmount(1);
            itemPile.amount += amount;
            MSLogger.debug("{} 空间槽位 {} 新增物品 {} 个 | 当前数量 {}", spaceUUID, slotId, amount, itemPile.amount);
            return true;
        }
        return false;
    }

    /**
     * 拿指定数量的物品
     * @param slotId
     * @param amount
     * @return
     */
    public ItemStack takeItem(int slotId, int amount){
        ItemPile itemPile = itemMap.get(slotId);
        if(itemPile == null || itemPile.itemStack == ItemStack.AIR) return ItemStack.AIR;

        int maxStackSize = itemPile.itemStack.maxStackSize();
        int availableAmount = itemPile.amount;
        //不能超过堆叠数量
        int takeAmount = Math.min(amount, maxStackSize);
        ItemStack takenStack;
        //检查数量是否足够
        //如果不够或正好就全部拿出来
        if(availableAmount <= takeAmount){
            takenStack = itemPile.itemStack.withAmount(availableAmount);
            //清空原槽位
            itemPile.itemStack = ItemStack.AIR;
            itemPile.amount = 0;
        }else {
            //如果足够只取出指定数量
            takenStack = itemPile.itemStack.withAmount(takeAmount);
            //更新原槽位剩余数量
            itemPile.amount -= takeAmount;
        }
        MSLogger.debug("{} 空间槽位 {} 取出物品 {} 个", spaceUUID, slotId, takenStack.amount());
        return takenStack;
    }

    /**
     * 更新空间名称
     * @param spaceName
     */
    public void setSpaceName(String spaceName){
        MSLogger.debug("{} 空间名称由 {} 更新为 {}", spaceUUID, this.spaceName, spaceName);
        this.spaceName = spaceName;
    }

    /**
     * 切换自动拾取
     * @param b
     */
    public void setAutoPickup(boolean b){
        MSLogger.debug("{} 空间自动拾取更新为 {}", spaceUUID, b);
        isAutoPickup = b;
    }


    /**
     * 切换物品条件
     * @param conditionId
     * @return
     */
    public boolean switchItemCondition(String conditionId){
        if(enableItemConditionList.contains(conditionId)){
            MSLogger.debug("{} 空间停用物品条件 {} ", spaceUUID, conditionId);
            enableItemConditionList.remove(conditionId);
            return true;
        }else if(itemSpaceConfigData.getItemConditionList().containsKey(conditionId) && !enableItemConditionList.contains(conditionId)){
            MSLogger.debug("{} 空间启用物品条件 {} ", spaceUUID, conditionId);
            enableItemConditionList.add(conditionId);
            return true;
        }
        return false;
    }



    /**
     * 统计不是空气格子的大小
     * @return
     */
    public int spaceSize(){
        return (int) itemMap.values().stream()
                .filter(itemPile -> itemPile != null && itemPile.itemStack != ItemStack.AIR)
                .count();
    }

    /**
     * 检查物品放入条件
     * @param rpgPlayer
     * @param itemStack
     * @return
     */
    public boolean checkItemPutCondition(RPGPlayer rpgPlayer, ItemStack itemStack){
        //空间无任何条件的情况下默认返回true
        if(itemSpaceConfigData.getItemConditionList().isEmpty() || enableItemConditionList.isEmpty()) return true;
        //遍历检查全部条件 直到符合的则返回true 只要有一个符合即可
        for(String conditionId : enableItemConditionList){
            if(itemSpaceConfigData.checkItemCondition(conditionId, rpgPlayer, itemStack)){
                MSLogger.debug("{} 空间尝试放入的物品通过了条件 {} 的检查", spaceUUID, conditionId);
                return true;
            }
        }
        MSLogger.debug("{} 空间尝试放入的物品未通过任何条件检查", spaceUUID);
        return false;
    }


    /**
     * 获取一个槽位的物品信息
     * @param slotId
     * @return
     */
    @Nullable
    public ItemStack getSlotItem(int slotId){
        ItemPile itemPile = itemMap.get(slotId);
        if(itemPile == null) return null;
        return itemPile.itemStack.withAmount(itemPile.amount);
    }

    /**
     * 读取一个槽位当前堆叠的不可变快照，供事务规划与恢复使用。
     *
     * @param slotId 槽位编号
     * @return 槽位快照，空槽返回 null
     */
    @Nullable
    public SlotSnapshot snapshotSlot(int slotId){
        ItemPile itemPile = itemMap.get(slotId);
        if(itemPile == null || itemPile.itemStack.isAir() || itemPile.amount <= 0) return null;
        return new SlotSnapshot(itemPile.itemStack, itemPile.amount);
    }

    /**
     * 直接替换一个槽位的堆叠数量和物品模板，供事务提交使用。
     * 数量小于等于 0 或物品为空气时保留原槽位编号并清空内容。
     *
     * @param slotId 槽位编号
     * @param itemStack 物品模板，数量固定按 1 保存
     * @param amount 实际堆叠数量
     */
    public void setSlot(int slotId, ItemStack itemStack, int amount){
        if(itemStack == null || itemStack.isAir() || amount <= 0){
            itemMap.put(slotId, new ItemPile());
        }else {
            itemMap.put(slotId, new ItemPile(itemStack, amount));
        }
    }

    /**
     * 将槽位恢复到事务开始前的快照。
     *
     * @param slotId 槽位编号
     * @param snapshot 原快照，null 表示原来没有可展示内容
     */
    public void restoreSlot(int slotId, @Nullable SlotSnapshot snapshot){
        if(snapshot == null || snapshot.itemStack() == null || snapshot.itemStack().isAir()
                || snapshot.amount() <= 0){
            itemMap.put(slotId, new ItemPile());
        }else {
            itemMap.put(slotId, new ItemPile(snapshot.itemStack(), snapshot.amount()));
        }
    }

    /**
     * 仓库槽位的不可变快照。
     *
     * @param itemStack 物品模板，数量固定为 1
     * @param amount 实际堆叠数量
     */
    public record SlotSnapshot(ItemStack itemStack, int amount) {
    }




    private static class ItemPile{
        private ItemStack itemStack = ItemStack.AIR;
        private int amount = 0;
        public ItemPile(ItemStack itemStack, int amount){
            this.itemStack = itemStack.withAmount(1);
            this.amount = amount;
        }

        public ItemPile(){
        }
    }

    /**
     * 从缓存数据还原对象，供 {@code ItemSpaceDataModule} 使用。
     *
     * @param itemSpaceConfigData 空间配置
     * @param spaceUUID 空间 UUID
     * @param playerUUID 玩家 UUID
     * @param spaceName 空间名称
     * @param autoPickup 是否自动拾取
     * @param enableItemConditionList 启用的物品条件
     * @param items 槽位 → 物品序列化字符串
     */
    public ItemSpaceData(ItemSpaceConfigData itemSpaceConfigData, UUID spaceUUID, UUID playerUUID,
                         String spaceName, boolean autoPickup, List<String> enableItemConditionList,
                         Map<Integer, String> items){
        this.itemSpaceConfigData = itemSpaceConfigData;
        this.spaceUUID = spaceUUID;
        this.playerUUID = playerUUID;
        this.spaceName = spaceName;
        isAutoPickup = autoPickup;
        this.enableItemConditionList.addAll(enableItemConditionList);
        items.forEach((key, value) ->{
            ItemStack itemStack = ItemSerializer.deserialize(value, (RPGPlayer) MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(playerUUID));
            ItemPile itemPile = new ItemPile(itemStack, itemStack.amount());
            itemMap.put(key, itemPile);
        });
    }

}
