package org.qiuhua.server.base.loot.loots;

import lombok.Getter;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.loot.AbstractLoot;
import org.qiuhua.server.base.loot.LootType;
import org.qiuhua.server.module.itemlib.ItemBuildContext;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.script.evalex.EvalExContext;
import org.qiuhua.server.utils.script.evalex.EvalExUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemLoot extends AbstractLoot {

    private final String itemId;

    public ItemLoot(LootType lootType, Map<?,?> data){
        super(lootType, data);
        if(data.containsKey("itemId")){
            itemId = (String) data.get("itemId");
        }else {
            itemId = (String) data.get("display");
        }
    }

    /**
     * 获取战利品结果
     *
     * @param rpgPlayer               玩家对象
     * @param evalExContext 战利品计算
     * @param data                    临时变量
     * @return
     */
    @Override
    public ILootResult result(RPGPlayer rpgPlayer, EvalExContext evalExContext, Map<String, Object> data) {
        int amount = (int) EvalExUtil.evalEvalEx(this.amount, evalExContext);
        //这里将其他数据源写入到物品生成的上下文中
        Map<String, String> variables = new HashMap<>();
        data.forEach((key, value) -> variables.put(key, value == null ? "null" : value.toString()));

        ItemBuildContext itemBuildContext = new ItemBuildContext(itemId, amount, rpgPlayer, variables, null, null, NodeResolutionContext.ParseMode.CREATE);
        List<ItemStack> itemStackList = ItemManager.create(itemId, itemBuildContext);
        return new ItemILootResult(getDisplay().withAmount(amount), itemStackList);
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
            itemStackList.forEach(itemStack -> {
                rpgPlayer.getInventory().addItemStack(itemStack);
            });
            return true;
        }
    }

}
