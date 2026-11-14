package org.qiuhua.server.base.loot;

import lombok.Getter;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.graalvm.polyglot.Value;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.script.evalex.EvalExContext;
import org.qiuhua.server.utils.script.evalex.EvalExUtil;
import org.qiuhua.server.utils.script.JavaScript;

import java.util.Map;

public abstract class AbstractLoot {


    /**
     * 战利品类型
     */
    @Getter
    protected final LootType lootType;

    /**
     * 掉落的数量
     */
    @Getter
    protected String amount = "1";

    /**
     * 展示的物品
     * 展示物品默认使用屏障
     */
    @Getter
    protected ItemStack display = ItemStack.of(Material.BARRIER);

    /**
     * 权重值
     */
    @Getter
    protected String weight = "1";

    /**
     * 条件
     */
    @Getter
    protected String condition = "";


    public AbstractLoot(LootType lootType, Map<?,?> data){
        this.lootType = lootType;
        if(data.containsKey("amount")){
            amount = data.get("amount").toString();
        }
        if(data.containsKey("display")){
            display = ItemManager.create(data.get("display").toString()).stream().findFirst().orElse(display);
        }
        if(data.containsKey("weight")){
            weight = data.get("weight").toString();
        }
        if(data.containsKey("condition")){
            condition = data.get("condition").toString();
            JavaScript.precompile(condition);
        }
    }


    public AbstractLoot(LootType lootType, String amount, ItemStack display, String weight, String condition){
        this.lootType = lootType;
        this.amount = amount;
        this.display = display;
        this.weight = weight;
        this.condition = condition;
        JavaScript.precompile(condition);
    }


    /**
     * 检查js条件
     * @param rpgPlayer
     * @return
     */
    public boolean checkCondition(RPGPlayer rpgPlayer, Map<String, Object> data){
        data.put("player", rpgPlayer);
        Boolean value = JavaScript.executeInline(condition, data, Value::asBoolean);
        return value == null || value;
    }


    /**
     * 获取战利品结果
     * @param rpgPlayer 玩家对象
     * @param evalExContext 战利品计算
     * @param data 临时变量
     * @return
     */
    public abstract ILootResult result(RPGPlayer rpgPlayer, EvalExContext evalExContext, Map<String, Object> data);


    /**
     * 获取计算完成的权重结果
     * @param evalExContext
     * @return
     */
    public double getWeight(EvalExContext evalExContext){
        return EvalExUtil.evalEvalEx(weight, evalExContext);
    }


}
