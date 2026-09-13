package org.qiuhua.server.base.loot;

import lombok.Getter;
import org.apache.commons.math3.distribution.EnumeratedDistribution;
import org.apache.commons.math3.util.Pair;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.base.loot.loots.ItemLoot;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.evalex.EvalExContext;
import org.qiuhua.server.utils.script.evalex.EvalExUtil;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.*;

public class LootTable {

    /**
     * 全部可用的战利品class
     */
    private static final Map<LootType, Class<? extends AbstractLoot>> lootRewardClassMap = new HashMap<>();

    static {
        registerLootType(LootType.ITEM, ItemLoot.class);
    }

    /**
     * 注册一个战利品对象
     * @param lootType
     * @param lootRewardClass
     */
    private static void registerLootType(LootType lootType, Class<? extends AbstractLoot> lootRewardClass) {
        lootRewardClassMap.put(lootType, lootRewardClass);
    }

    /**
     * 获取一个指定的战利品对象
     * @param data 战利品数据
     * @return
     */
    @Nullable
    public static AbstractLoot getLootReward(Map<?,?> data){
        Object lootTypeValue = data.get("type");
        LootType lootType = LootType.parse(lootTypeValue == null ? "null" : lootTypeValue.toString());
        if(lootType == null) return null;
        //通过lootRewardClassMap获取对应的Class对象
        Class<? extends AbstractLoot> lootRewardClass = lootRewardClassMap.get(lootType);
        if(lootRewardClass == null) {
            MSLogger.warn("未注册的战利品类型 {}", lootType.toString());
            return null;
        }
        try{
            //使用反射调用构造函数创建实例
            return lootRewardClass.getDeclaredConstructor(LootType.class, Map.class).newInstance(lootType, data);
        }catch(Exception e){
            MSLogger.error("战利品 {} 创建失败", e, lootType.toString());
        }
        return null;
    }


    /**
     * 共享战利品的范围
     */
    @Getter
    private final double share;

    /**
     * 是否可以重复
     */
    @Getter
    private final boolean repeat;

    /**
     * 奖励列表
     */
    @Getter
    private final List<AbstractLoot> lootList = new ArrayList<>();

    /**
     * 尝试生成的次数
     */
    @Getter
    private final String amount;


    /**
     * 构建一个战利品表
     * @param repeat 是否重复随机
     * @param share 共享战利品的范围
     * @param amount 尝试生成的次数
     */
    public LootTable(boolean repeat, int share, String amount){
        this.share = share;
        this.repeat = repeat;
        this.amount = amount;
    }

    public LootTable(ConfigurationSection config){
        repeat = config.getBoolean("repeat", false);
        share = config.getDouble("share", 0);
        amount = config.getString("amount", "1");
        //处理掉落物表
        List<Map<?,?>> dropLootList = config.getMapList("loots");
        dropLootList.forEach(map -> {
            AbstractLoot loot = getLootReward(map);
            if(loot == null) return;
            lootList.add(loot);
        });
    }


    /**
     * 根据玩家条件、动态权重和抽取次数生成战利品结果。
     * <p>
     * {@code repeat} 为 true 时每轮都从完整候选池抽取，同一战利品可以重复命中；
     * 为 false 时每轮会移除已命中的战利品，因此同一条配置最多生成一次结果。
     * 方法只生成结果，不负责将结果发放给玩家。
     *
     * @param rpgPlayer 玩家对象，用于检查战利品条件及创建结果
     * @param lootList 抽取的战利品列表
     * @param amount 抽取的数量
     * @param repeat 是否重复抽取
     * @param evalExContext 用于计算抽取次数、权重和战利品数量的上下文
     * @param data 条件脚本和物品创建使用的临时变量
     * @return 已生成的战利品结果列表；没有可用战利品时返回空列表
     */
    public static List<ILootResult> getLootResult(RPGPlayer rpgPlayer, List<AbstractLoot> lootList, int amount, boolean repeat, EvalExContext evalExContext, Map<String, Object> data){
        //战利品结果列表
        List<ILootResult> resultList = new ArrayList<>();

        //临时符合条件的战利品
        List<AbstractLoot> tmpLootList = new ArrayList<>();

        //先吧符合条件的战利品取出来
        lootList.forEach(loot -> {
            if(loot.checkCondition(rpgPlayer, data)){
                tmpLootList.add(loot);
            }
        });
        if (tmpLootList.isEmpty()) return resultList;

        if(amount <= 0) return resultList;

        List<AbstractLoot> availableLootList = new ArrayList<>(tmpLootList);
        if(repeat) {
            EnumeratedDistribution<AbstractLoot> distribution = createDistribution(availableLootList, evalExContext);
            if(distribution == null) return resultList;
            for(int draw = 0; draw < amount; draw++) {
                ILootResult lootResult = distribution.sample().result(rpgPlayer, evalExContext, data);
                if(lootResult != null) resultList.add(lootResult);
            }
            return resultList;
        }

        //不重复抽取时每轮移除已选项，因此需要重新计算剩余候选项的权重。
        for(int draw = 0; draw < amount && !availableLootList.isEmpty(); draw++) {
            EnumeratedDistribution<AbstractLoot> distribution = createDistribution(availableLootList, evalExContext);
            if(distribution == null) break;
            AbstractLoot selectedLoot = distribution.sample();
            ILootResult lootResult = selectedLoot.result(rpgPlayer, evalExContext, data);
            if(lootResult != null) resultList.add(lootResult);
            availableLootList.remove(selectedLoot);
        }
        return resultList;
    }

    public List<ILootResult> getLootResult(RPGPlayer rpgPlayer, EvalExContext evalExContext, Map<String, Object> data){
        return getLootResult(rpgPlayer, lootList, (int) EvalExUtil.evalEvalEx(amount, evalExContext), repeat, evalExContext, data);
    }



    /**
     * 根据候选战利品和动态权重创建一次加权随机分布。
     *
     * @param lootList 候选战利品列表
     * @param evalExContext 权重计算上下文
     * @return 随机分布；没有正权重候选项时返回 null
     */
    @Nullable
    private static EnumeratedDistribution<AbstractLoot> createDistribution(List<AbstractLoot> lootList, EvalExContext evalExContext) {
        List<Pair<AbstractLoot, Double>> weightedLootList = calculateWeights(lootList, evalExContext);
        if(weightedLootList.isEmpty()) return null;
        return new EnumeratedDistribution<>(weightedLootList);
    }

    /**
     * 计算权重值
     * @param originalLootRewardList
     * @return
     */
    private static List<Pair<AbstractLoot, Double>> calculateWeights(List<AbstractLoot> originalLootRewardList, EvalExContext evalExContext) {
        List<Pair<AbstractLoot, Double>> result = new ArrayList<>();
        for(AbstractLoot lootReward : originalLootRewardList) {
            double weight = lootReward.getWeight(evalExContext);
            if(weight > 0 && Double.isFinite(weight)) result.add(new Pair<>(lootReward, weight));
        }
        return result;
    }


}
