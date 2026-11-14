package org.qiuhua.server.base.loot;

import lombok.Getter;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.graalvm.polyglot.Value;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.player.RPGPlayer;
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

    /**
     * 预编译的数量占位符
     */
    protected final PlaceholderDouble amountPlaceholder;

    /**
     * 预编译的权重占位符
     */
    protected final PlaceholderDouble weightPlaceholder;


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
        amountPlaceholder = PlaceholderManager.doubleValue(amount, 0.0);
        weightPlaceholder = PlaceholderManager.doubleValue(weight, 0.0);
    }


    public AbstractLoot(LootType lootType, String amount, ItemStack display, String weight, String condition){
        this.lootType = lootType;
        this.amount = amount;
        this.display = display;
        this.weight = weight;
        this.condition = condition;
        JavaScript.precompile(condition);
        amountPlaceholder = PlaceholderManager.doubleValue(amount, 0.0);
        weightPlaceholder = PlaceholderManager.doubleValue(weight, 0.0);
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
     * @param variables 占位符变量
     * @param data 临时变量
     * @return
     */
    public abstract ILootResult result(RPGPlayer rpgPlayer, Map<String, Object> variables, Map<String, Object> data);


    /**
     * 获取计算完成的权重结果
     * @param rpgPlayer 玩家对象
     * @param variables 占位符变量
     * @return
     */
    public double getWeight(RPGPlayer rpgPlayer, Map<String, Object> variables){
        return weightPlaceholder.get(rpgPlayer, null, variables);
    }


}
