package org.qiuhua.server.base.loot.loots;

import lombok.Getter;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.loot.AbstractLoot;
import org.qiuhua.server.base.loot.LootType;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.level.LevelData;
import org.qiuhua.server.utils.script.evalex.EvalExContext;
import org.qiuhua.server.utils.script.evalex.EvalExUtil;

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
     * @param evalExContext 战利品计算
     * @param data          临时变量
     * @return
     */
    @Override
    public ILootResult result(RPGPlayer rpgPlayer, EvalExContext evalExContext, Map<String, Object> data) {
        int amount = (int) EvalExUtil.evalEvalEx(this.amount, evalExContext);
        return new ExpILootResult(levelId, amount, getDisplay().withAmount(amount));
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
            if(!rpgPlayer.isOnline()){
                return false;
            }
            rpgPlayer.addExp(levelId, exp);
            return true;
        }
    }

}
