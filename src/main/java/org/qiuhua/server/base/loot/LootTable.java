package org.qiuhua.server.base.loot;

import lombok.Getter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.item.PickupItemEvent;
import net.minestom.server.instance.EntityTracker;
import net.minestom.server.instance.Instance;
import org.apache.commons.math3.distribution.EnumeratedDistribution;
import org.apache.commons.math3.util.Pair;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.base.loot.entity.DropItemEntity;
import org.qiuhua.server.base.loot.event.LootsDistributeEvent;
import org.qiuhua.server.base.loot.loots.EmptyLoot;
import org.qiuhua.server.base.loot.loots.ExpLoot;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.base.loot.loots.ItemLoot;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.*;

public class LootTable {

    /**
     * 全部可用的战利品class
     */
    private static final Map<LootType, Class<? extends AbstractLoot>> lootRewardClassMap = new HashMap<>();

    static {
        registerLootType(LootType.ITEM, ItemLoot.class);
        registerLootType(LootType.EXP, ExpLoot.class);
        registerLootType(LootType.EMPTY, EmptyLoot.class);


        EventListenerRegistry.NORMAL.addListener(PickupItemEvent.class, event -> {
            if (event.isCancelled()) return;

            if (!(event.getEntity() instanceof RPGPlayer rpgPlayer)) return;
            //数据未加载完前不允许捡物品
            if (rpgPlayer.getPlayerState() != PlayerState.Ready) {
                event.setCancelled(true);
                return;
            }
            if (!(event.getItemEntity() instanceof DropItemEntity dropItemEntity)) return;

            //检查是否是可见玩家
            if(!dropItemEntity.getViewerPlayers().contains(rpgPlayer)) {
                event.setCancelled(true);
                return;
            }

            ILootResult lootResult = dropItemEntity.getLootResult();

            if(lootResult != null){
                lootResult.run(rpgPlayer);
                return;
            }

            //普通物品拾取
            if(!rpgPlayer.getInventory().addItemStack(dropItemEntity.getItemStack())) {
                event.setCancelled(true);
            }
        });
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
     * 战利品为掉落物时 这个范围内的玩家对象可见
     * 战利品为直接给予玩家时 这个范围内的玩家直接获取
     */
    @Getter
    private final double share;

    /**
     * 战利品是否是掉落物的形式生成
     */
    @Getter
    private final boolean isDrop;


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
     * 预编译的抽取次数占位符
     */
    private final PlaceholderInt amountPlaceholder;

    /**
     * 构建一个战利品表
     * @param repeat 是否重复随机
     * @param share 共享战利品的范围
     * @param amount 尝试生成的次数
     * @param isDrop 是否以掉落物生成
     */
    public LootTable(boolean repeat, int share, String amount, boolean isDrop) {
        this.share = share;
        this.repeat = repeat;
        this.amount = amount;
        this.isDrop = isDrop;
        this.amountPlaceholder = PlaceholderManager.intValue(amount, 0);
    }

    public LootTable(ConfigurationSection config){
        repeat = config.getBoolean("repeat", false);
        share = config.getDouble("share", 0);
        amount = config.getString("amount", "1");
        isDrop = config.getBoolean("isDrop", false);
        //处理掉落物表
        List<Map<?,?>> dropLootList = config.getMapList("loots");
        dropLootList.forEach(map -> {
            AbstractLoot loot = getLootReward(map);
            if(loot == null) return;
            lootList.add(loot);
        });
        this.amountPlaceholder = PlaceholderManager.intValue(amount, 0);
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
     * @param variables 用于计算抽取次数、权重和战利品数量的占位符变量
     * @return 已生成的战利品结果列表；没有可用战利品时返回空列表
     */
    public static List<ILootResult> getLootResult(RPGPlayer rpgPlayer, List<AbstractLoot> lootList, int amount, boolean repeat, Map<String, Object> variables){
        //战利品结果列表
        List<ILootResult> resultList = new ArrayList<>();

        //临时符合条件的战利品
        List<AbstractLoot> tmpLootList = new ArrayList<>();

        //先吧符合条件的战利品取出来
        lootList.forEach(loot -> {
            if(loot.checkCondition(rpgPlayer, variables)){
                tmpLootList.add(loot);
            }
        });
        if (tmpLootList.isEmpty()) return resultList;

        if(amount <= 0) return resultList;

        List<AbstractLoot> availableLootList = new ArrayList<>(tmpLootList);
        if(repeat) {
            EnumeratedDistribution<AbstractLoot> distribution = createDistribution(availableLootList, rpgPlayer, variables);
            if(distribution == null) return resultList;
            for(int draw = 0; draw < amount; draw++) {
                ILootResult lootResult = distribution.sample().result(rpgPlayer, variables);
                if(lootResult != null) resultList.add(lootResult);
            }
            return resultList;
        }

        //不重复抽取时每轮移除已选项，因此需要重新计算剩余候选项的权重。
        for(int draw = 0; draw < amount && !availableLootList.isEmpty(); draw++) {
            EnumeratedDistribution<AbstractLoot> distribution = createDistribution(availableLootList, rpgPlayer, variables);
            if(distribution == null) break;
            AbstractLoot selectedLoot = distribution.sample();
            ILootResult lootResult = selectedLoot.result(rpgPlayer, variables);
            if(lootResult != null) resultList.add(lootResult);
            availableLootList.remove(selectedLoot);
        }
        return resultList;
    }

    public List<ILootResult> getLootResult(RPGPlayer rpgPlayer, Map<String, Object> variables){
        return getLootResult(rpgPlayer, lootList, amountPlaceholder.get(AbstractLoot.resolveCaster(rpgPlayer, variables), rpgPlayer, variables), repeat, variables);
    }


    /**
     * 分发这个战利品池
     * @param trigger 触发的玩家
     * @param originPos 原始生成坐标
     * @param variables 用于计算抽取次数、权重和战利品数量的变量；caster 键可传入来源实体，target 为当前领取玩家
     */
    public void distribute(RPGPlayer trigger, Pos originPos, Map<String, Object> variables){
        //可以获取战利品的玩家列表
        Set<RPGPlayer> players = new HashSet<>();
        players.add(trigger);
        if(share > 0){
            trigger.getInstance().getEntityTracker().nearbyEntities(originPos, share, EntityTracker.Target.PLAYERS, player -> {
                players.add((RPGPlayer) player);
            });
        };
        players.forEach(rpgPlayer -> {
            try {
                List<ILootResult> lootResults = getLootResult(rpgPlayer, variables);
                LootsDistributeEvent lootsDistributeEvent = new LootsDistributeEvent(rpgPlayer, lootResults);
                MinecraftServer.getGlobalEventHandler().call(lootsDistributeEvent);
                if(lootsDistributeEvent.isCancelled()) return;
                lootResults = lootsDistributeEvent.getLootResults();

                lootResults.forEach(lootResult -> {
                    //如果是掉落模式
                    if(isDrop) {
                        DropItemEntity dropItemEntity = new DropItemEntity(lootResult.getDisplayItem(), Set.of(rpgPlayer)).setLootResult(lootResult);
                        dropItemEntity.setInstance(rpgPlayer.getInstance(), originPos);
                    }else {
                        lootResult.run(rpgPlayer);
                    }
                });
            } catch (Exception e) {
                MSLogger.error(rpgPlayer, "生成战利品失败", e);
            }
        });
    }

    /**
     * 分发这个战利品池
     * @param instance 触发的世界
     * @param originPos 原始生成坐标
     * @param variables 用于计算抽取次数、权重和战利品数量的变量；caster 键可传入来源实体，target 为当前领取玩家
     */
    public void distribute(Instance instance, Pos originPos, Map<String, Object> variables){
        //可以获取战利品的玩家列表
        Set<RPGPlayer> players = new HashSet<>();
        if(share > 0){
            instance.getEntityTracker().nearbyEntities(originPos, share, EntityTracker.Target.PLAYERS, player -> {
                players.add((RPGPlayer) player);
            });
        };
        players.forEach(rpgPlayer -> {
            try {
                List<ILootResult> lootResults = getLootResult(rpgPlayer, variables);
                LootsDistributeEvent lootsDistributeEvent = new LootsDistributeEvent(rpgPlayer, lootResults);
                MinecraftServer.getGlobalEventHandler().call(lootsDistributeEvent);
                if(lootsDistributeEvent.isCancelled()) return;
                lootResults = lootsDistributeEvent.getLootResults();

                lootResults.forEach(lootResult -> {
                    //如果是掉落模式
                    if(isDrop) {
                        DropItemEntity dropItemEntity = new DropItemEntity(lootResult.getDisplayItem(), Set.of(rpgPlayer)).setLootResult(lootResult);
                        dropItemEntity.setInstance(rpgPlayer.getInstance(), originPos);
                    }else {
                        lootResult.run(rpgPlayer);
                    }
                });
            } catch (Exception e) {
                MSLogger.error(rpgPlayer, "生成战利品失败", e);
            }
        });
    }





    /**
     * 根据候选战利品和动态权重创建一次加权随机分布。
     *
     * @param lootList 候选战利品列表
     * @param rpgPlayer 玩家对象
     * @param variables 权重计算变量
     * @return 随机分布；没有正权重候选项时返回 null
     */
    @Nullable
    private static EnumeratedDistribution<AbstractLoot> createDistribution(List<AbstractLoot> lootList, RPGPlayer rpgPlayer, Map<String, Object> variables) {
        List<Pair<AbstractLoot, Double>> weightedLootList = calculateWeights(lootList, rpgPlayer, variables);
        if(weightedLootList.isEmpty()) return null;
        return new EnumeratedDistribution<>(weightedLootList);
    }

    /**
     * 计算权重值
     * @param originalLootRewardList
     * @return
     */
    private static List<Pair<AbstractLoot, Double>> calculateWeights(List<AbstractLoot> originalLootRewardList, RPGPlayer rpgPlayer, Map<String, Object> variables) {
        List<Pair<AbstractLoot, Double>> result = new ArrayList<>();
        for(AbstractLoot lootReward : originalLootRewardList) {
            double weight = lootReward.getWeight(rpgPlayer, variables);
            if(weight > 0 && Double.isFinite(weight)) result.add(new Pair<>(lootReward, weight));
        }
        return result;
    }


}
