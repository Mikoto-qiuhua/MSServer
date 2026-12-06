package org.qiuhua.server.base.loot.loots;

import lombok.Getter;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.loot.AbstractLoot;
import org.qiuhua.server.base.loot.LootType;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.Map;

public class ExpLoot extends AbstractLoot {

    private String levelId = "";


    public ExpLoot(LootType lootType, Map<?, ?> data) {
        super(lootType, data);
        if(data.containsKey("levelId")){
            levelId = String.valueOf(data.get("levelId"));
        }
    }

    /**
     * 获取战利品结果
     *
     * @param rpgPlayer     玩家对象
     * @param variables     占位符变量
     * @return
     */
    @Override
    public ILootResult result(RPGPlayer rpgPlayer, Map<String, Object> variables) {
        int amount = amountPlaceholder.get(resolveCaster(rpgPlayer, variables), rpgPlayer, variables);
        return new ExpILootResult(levelId, amount, getDisplayItem().withAmount(amount));
    }




    public static class ExpILootResult implements ILootResult{

        @Getter
        private final ItemStack displayItem;

        private int exp;

        private String levelId;

        public ExpILootResult(String levelId, int exp, ItemStack displayItem){
            this.displayItem = displayItem;
            this.exp = exp;
            this.levelId = levelId;
        }

        /**
         * 获取结果类型。
         *
         * @return 战利品类型
         */
        @Override
        public LootType getLootType() {
            return LootType.EXP;
        }

        /**
         * 执行战利品结果
         *
         * @param rpgPlayer
         * @return
         */
        @Override
        public boolean run(RPGPlayer rpgPlayer) {
            if(!rpgPlayer.isOnline() || !rpgPlayer.isDataLoadingComplete()){
                return false;
            }
            rpgPlayer.addExp(levelId, exp);
            return true;
        }
    }

}
