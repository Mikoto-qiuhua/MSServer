package org.qiuhua.server.base.loot;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.graalvm.polyglot.Value;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.script.JavaScript;

import java.util.HashMap;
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
    protected ItemStack displayItem = ItemStack.of(Material.BARRIER);

    /**
     * 战利品是物品类型时，如果这里为空，则使用物品本身作为展示物品
     */
    @Getter
    protected String displayName = "";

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
    protected final PlaceholderInt amountPlaceholder;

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
            displayName = data.get("display").toString();
            displayItem = ItemManager.create(displayName).stream().findFirst().orElse(displayItem);
        }
        if(data.containsKey("weight")){
            weight = data.get("weight").toString();
        }
        if(data.containsKey("condition")){
            condition = data.get("condition").toString();
            JavaScript.precompile(condition);
        }
        amountPlaceholder = PlaceholderManager.intValue(amount, 0);
        weightPlaceholder = PlaceholderManager.doubleValue(weight, 0.0);
    }


    public AbstractLoot(LootType lootType, String amount, ItemStack displayItem, String weight, String condition){
        this.lootType = lootType;
        this.amount = amount;
        this.displayItem = displayItem;
        this.weight = weight;
        this.condition = condition;
        JavaScript.precompile(condition);
        amountPlaceholder = PlaceholderManager.intValue(amount, 0);
        weightPlaceholder = PlaceholderManager.doubleValue(weight, 0.0);
    }


    /**
     * 检查 JS 条件，player 为领取玩家，entity 为来源实体；无来源实体时 entity 为 null。
     * @param rpgPlayer 领取奖励的玩家
     * @param data 战利品变量，caster 键中的来源实体仅用于转换为脚本的 entity 绑定
     * @return
     */
    public boolean checkCondition(RPGPlayer rpgPlayer, Map<String, Object> data){
        Map<String, Object> bindings = data == null ? new HashMap<>() : new HashMap<>(data);
        Object entity = bindings.remove("caster");
        bindings.remove("target");
        bindings.put("player", rpgPlayer);
        bindings.put("entity", entity instanceof Entity ? entity : null);
        Boolean value = JavaScript.executeInline(condition, bindings, Value::asBoolean);
        return value == null || value;
    }

    /**
     * 战利品以变量表中的 caster 实体为来源，以当前领取玩家为 target。
     * 怪物死亡入口传入死亡怪物；未提供来源时回退为领取玩家，兼容地牢结算等原有奖励。
     */
    @Nullable
    protected static Entity resolveCaster(RPGPlayer rpgPlayer, @Nullable Map<String, Object> variables) {
        return variables != null && variables.get("caster") instanceof Entity entity ? entity : rpgPlayer;
    }


    /**
     * 获取战利品结果
     * @param rpgPlayer 玩家对象
     * @param variables 占位符变量
     * @return 本次命中的奖励结果，空奖返回 null
     */
    @Nullable
    public abstract ILootResult result(RPGPlayer rpgPlayer, Map<String, Object> variables);


    /**
     * 获取计算完成的权重结果
     * @param rpgPlayer 玩家对象
     * @param variables 占位符变量
     * @return
     */
    public double getWeight(RPGPlayer rpgPlayer, Map<String, Object> variables){
        return weightPlaceholder.get(resolveCaster(rpgPlayer, variables), rpgPlayer, variables);
    }


}
