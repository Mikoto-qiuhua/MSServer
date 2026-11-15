package org.qiuhua.server.base.loot.loots;

import lombok.Getter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.inventory.TransactionOption;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.loot.AbstractLoot;
import org.qiuhua.server.base.loot.LootType;
import org.qiuhua.server.base.loot.event.LootItemAddToInventoryFailedEvent;
import org.qiuhua.server.module.itemlib.ItemBuildContext;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.player.RPGPlayer;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

public class ItemLoot extends AbstractLoot {

    private String itemId = "";

    private String level = "1";

    /**
     * 物品生成时使用的战利品变量。值会在每次生成时结合占位符上下文解析。
     */
    private final Map<String, Object> itemData;

    /**
     * 预编译的等级占位符
     */
    private final PlaceholderDouble levelPlaceholder;

    public ItemLoot(LootType lootType, Map<?,?> data){
        super(lootType, data);
        if(data.containsKey("itemId")){
            itemId = String.valueOf(data.get("itemId"));
        }
        if(data.containsKey("level")){
            level = String.valueOf(data.get("level"));
        }
        itemData = copyItemData(data.get("itemData"));
        levelPlaceholder = PlaceholderManager.doubleValue(level, 0.0);
    }

    /**
     * 获取战利品结果
     *
     * @param rpgPlayer               玩家对象
     * @param variables               占位符变量
     * @param data                    临时变量
     * @return
     */
    @Override @Nullable
    public ILootResult result(RPGPlayer rpgPlayer, Map<String, Object> variables, Map<String, Object> data) {
        int amount = (int) (double) amountPlaceholder.get(rpgPlayer, null, variables);
        Map<String, String> itemVariables = createVariables(rpgPlayer, variables, data);
        ItemBuildContext itemBuildContext = new ItemBuildContext(itemId, amount, rpgPlayer, itemVariables, null, null, NodeResolutionContext.ParseMode.CREATE);
        List<ItemStack> itemStackList = ItemManager.create(itemId, itemBuildContext);
        return new ItemILootResult(getDisplay().withAmount(amount), itemStackList);
    }

    /**
     * 合并本次物品创建所需的变量。
     * itemData中的level使用计算结果
     * 其余参数使用原始文本
     */
    private Map<String, String> createVariables(RPGPlayer rpgPlayer, Map<String, Object> variables, Map<String, Object> data) {
        //先处理itemData的结果
        Map<String, String> itemVariables = new HashMap<>();

        itemData.forEach((key, value) -> {
            itemVariables.put(key, String.valueOf(value));
        });

        if(data != null) {
            data.forEach((key, value) -> itemVariables.put(key, value == null ? "null" : value.toString()));
        }
        itemVariables.put("level", String.valueOf(levelPlaceholder.get(rpgPlayer, null, variables)));
        return itemVariables;
    }


    private Map<String, Object> copyItemData(Object value) {
        if (!(value instanceof Map<?, ?> map) || map.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        map.forEach((key, itemValue) -> result.put(String.valueOf(key), itemValue));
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
            if(!rpgPlayer.isOnline()){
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
