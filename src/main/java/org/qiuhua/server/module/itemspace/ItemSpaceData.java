package org.qiuhua.server.module.itemspace;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.Main;
import org.qiuhua.server.module.itemlib.ItemManager;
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

        //单次取出的数量受普通堆叠上限和槽位存量限制。
        int takeAmount = Math.min(amount, Math.min(itemPile.itemStack.maxStackSize(), itemPile.amount));
        ItemStack takenStack = itemPile.itemStack.withAmount(takeAmount);
        decreaseAmount(itemPile, takeAmount);
        MSLogger.debug("{} 空间槽位 {} 取出物品 {} 个", spaceUUID, slotId, takenStack.amount());
        return takenStack;
    }

    /**
     * 扣减已确认数量足够的槽位库存，由管理器在玩家所属 tick 调用。
     */
    public void deductItem(int slotId, int amount) {
        decreaseAmount(itemMap.get(slotId), amount);
    }

    private static void decreaseAmount(ItemPile itemPile, int amount) {
        if (itemPile.amount == amount) {
            itemPile.itemStack = ItemStack.AIR;
            itemPile.amount = 0;
            return;
        }
        itemPile.amount -= amount;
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
     * 查找当前仓库中符合的物品数量
     * @param itemId 物品id
     * @return 返回物品明细
     */
    public List<ItemSpaceManager.ItemSlotAmount> findItemAmounts(String itemId){
        List<ItemSpaceManager.ItemSlotAmount> result = new ArrayList<>();
        itemMap.forEach((slotId, itemPile) -> {
            ItemStack itemStack = itemPile.itemStack;
            if(itemStack == null || itemStack.isAir()) return;
            String storedItemId = ItemManager.getItemId(itemStack);
            if(itemId.equals(storedItemId)){
                int amount = itemPile.amount;
                ItemSpaceManager.ItemSlotAmount itemSlotAmount = new ItemSpaceManager.ItemSlotAmount(this, slotId, amount);
                result.add(itemSlotAmount);
            }
        });
        return result;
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
