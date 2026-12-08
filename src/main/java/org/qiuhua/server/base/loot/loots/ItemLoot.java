package org.qiuhua.server.base.loot.loots;

import lombok.Getter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Entity;
import net.minestom.server.inventory.TransactionOption;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.loot.AbstractLoot;
import org.qiuhua.server.base.loot.LootType;
import org.qiuhua.server.base.loot.event.LootItemAddToInventoryFailedEvent;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.*;

public class ItemLoot extends AbstractLoot {

    private String itemId = "";


    /**
     * 物品节点覆盖数据。值会在每次生成时结合占位符上下文解析，并覆盖同名节点结果。
     */
    private final Map<String, PlaceholderString> itemData;


    public ItemLoot(LootType lootType, Map<?,?> data){
        super(lootType, data);
        if(data.containsKey("itemId")){
            itemId = String.valueOf(data.get("itemId"));
        }
        itemData = copyItemData(data.get("itemData"));
    }

    /**
     * 获取战利品结果
     *
     * @param rpgPlayer               玩家对象
     * @param variables               占位符变量
     * @return
     */
    @Override @Nullable
    public ILootResult result(RPGPlayer rpgPlayer, Map<String, Object> variables) {
        int amount = amountPlaceholder.get(resolveCaster(rpgPlayer, variables), rpgPlayer, variables);
        Map<String, String> itemVariables = createVariables(rpgPlayer, variables);
        List<ItemStack> itemStackList = ItemManager.create(itemId, amount, rpgPlayer, itemVariables);
        if(itemStackList.isEmpty()) return null;
        ItemStack displayItem = getDisplayItem();
        if(getDisplayName().isEmpty()){
            displayItem = itemStackList.getFirst();
        }
        return new ItemILootResult(displayItem.withAmount(amount), itemStackList);
    }

    /**
     * 使用来源实体（caster）、领取玩家（target）和本次变量表解析 itemData。
     * 结果作为同名物品节点的覆盖值；为 null、空字符串或纯空白时跳过，非空结果保留原始空白。
     */
    private Map<String, String> createVariables(RPGPlayer rpgPlayer, Map<String, Object> variables) {
        Map<String, String> itemVariables = new HashMap<>();
        Entity caster = resolveCaster(rpgPlayer, variables);
        itemData.forEach((key, value) -> {
            String resolvedValue = value.get(caster, rpgPlayer, variables);
            if (resolvedValue != null && !resolvedValue.isBlank()) {
                itemVariables.put(key, resolvedValue);
            }
        });
        return itemVariables;
    }


    private Map<String, PlaceholderString> copyItemData(Object value) {
        if (!(value instanceof Map<?, ?> map) || map.isEmpty()) {
            return Map.of();
        }
        Map<String, PlaceholderString> result = new LinkedHashMap<>();
        map.forEach((key, itemValue) -> result.put(String.valueOf(key), PlaceholderString.of(itemValue.toString(), "")));
        return Collections.unmodifiableMap(result);
    }


    public static class ItemILootResult implements ILootResult {

        @Getter
        private final ItemStack displayItem;

        @Getter
        private final List<ItemStack> itemStackList;

        public ItemILootResult(ItemStack displayItem, List<ItemStack> items) {
            this.displayItem = displayItem;
            itemStackList = items;
        }

        @Override
        public LootType getLootType(){
            return LootType.ITEM;
        }


        /**
         * 执行战利品结果
         *
         * @param rpgPlayer
         * @return
         */
        @Override
        public boolean run(RPGPlayer rpgPlayer) {
            if(!rpgPlayer.isOnline() || rpgPlayer.getPlayerState() != PlayerState.Ready){
                return false;
            }
            //背包无法容纳全部战利品时通知监听器处理剩余物品
            List<ItemStack> remainingItems = rpgPlayer.getInventory()
                    .addItemStacks(itemStackList, TransactionOption.ALL)
                    .stream()
                    .filter(itemStack -> !itemStack.isAir())
                    .toList();
            if(!remainingItems.isEmpty()) {
                MinecraftServer.getGlobalEventHandler().call(new LootItemAddToInventoryFailedEvent(rpgPlayer, remainingItems));
            }
            return true;
        }
    }

}
