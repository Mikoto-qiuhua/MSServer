package org.qiuhua.server.module.dungeon;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.utils.ItemUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

public class DungeonStats {

    /**
     * 分数统计键。
     */
    public static final String STAT_SCORE = "score";

    /**
     * 总击杀数统计键（不区分怪物类型）。
     */
    public static final String STAT_KILL_TOTAL = "kill:total";

    /**
     * 经验值获取统计键。
     */
    public static final String STAT_EXP = "exp";

    /**
     * 造成伤害统计键。
     */
    public static final String STAT_DAMAGE_DEALT = "damage_dealt";

    /**
     * 承受伤害统计键。
     */
    public static final String STAT_DAMAGE_TAKEN = "damage_taken";

    /**
     * 构造按怪物ID区分的击杀统计键。
     *
     * @param monsterId 怪物类ID
     * @return 形如 {@code kill:zombie} 的统计键
     */
    @NotNull
    public static String statKillKey(@NotNull String monsterId){
        return "kill:" + monsterId;
    }

    /**
     * 构造按物品ID区分的采集统计键。
     *
     * @param itemId 物品类型 ID
     * @return 形如 {@code gather:ore} 的统计键
     */
    @NotNull
    public static String statGatherKey(@NotNull String itemId){
        return "gather:" + itemId;
    }



    /**
     * 全队累计统计，按统计键索引。
     * <p>键格式为 {@code category} 或 {@code category:subtype}，值使用 {@link AtomicLong} 保证并发安全。</p>
     */
    private final ConcurrentHashMap<String, AtomicLong> teamStats = new ConcurrentHashMap<>();

    /**
     * 个人累计统计，按玩家 UUID 索引后再按统计键索引。
     * <p>外层 Map 的 key 为玩家 UUID，内层 Map 的 key 为统计键。仅在玩家产生统计事件时懒初始化。</p>
     */
    private final ConcurrentHashMap<UUID, ConcurrentHashMap<String, AtomicLong>> playerStats = new ConcurrentHashMap<>();

    /**
     * 个人的物品获取统计
     */
    private final ConcurrentHashMap<UUID, CopyOnWriteArrayList<ItemStack>> playerItemStats = new ConcurrentHashMap<>();


    /**
     * 地牢对局uuid 实际上就是地牢世界的uuid
     */
    @Getter
    private final UUID uuid;

    /**
     * 地牢模版
     */
    @Getter
    private final String templateId;

    /**
     * 地牢主题
     */
    @Getter
    private final String themeId;

    /**
     * 地牢深度
     */
    @Getter
    private final int depth;

    /**
     * 地牢开始时间
     */
    @Getter
    private final long startTime;

    /**
     * 地牢结束时间
     */
    @Setter @Getter
    private long finishTime = 0L;


    /**
     * 地牢的结果
     */
    @Getter @Setter
    private DungeonResult dungeonResult;

    /**
     * 本次地牢队长 UUID。
     */
    @Getter @Setter
    private UUID captainId;

    /**
     * 参与的玩家情况
     */
    @Getter
    private final Map<UUID, PlayerStats> participatingPlayerMap = new ConcurrentHashMap<>();

    /**
     * 从运行中的地牢实例创建统计对象。
     * @param dungeonWorldInstance 地牢世界实例
     */
    public DungeonStats(DungeonWorldInstance dungeonWorldInstance) {
        this.uuid = dungeonWorldInstance.getUuid();
        this.templateId = dungeonWorldInstance.getDungeonTemplate().getTemplateId();
        this.depth = dungeonWorldInstance.getDepth();
        this.startTime = dungeonWorldInstance.getCreateTime();
        this.themeId = dungeonWorldInstance.getDungeonTheme().getThemeId();
    }

    /**
     * 从持久化字段恢复不含物品统计的旧格式统计对象。
     * @param uuid 对局 UUID
     * @param templateId 地牢模板 ID
     * @param themeId 地牢主题 ID
     * @param depth 地牢深度
     * @param startTime 开始时间
     * @param finishTime 结束时间
     * @param dungeonResult 结算结果
     * @param teamStats 队伍统计
     * @param playerStats 玩家统计
     * @param participatingPlayerMap 参与玩家
     */
    public DungeonStats(UUID uuid, String templateId, String themeId, int depth, long startTime,
                        long finishTime, DungeonResult dungeonResult,
                        Map<String, Long> teamStats,
                        Map<UUID, Map<String, Long>> playerStats,
                        Map<UUID, PlayerStats> participatingPlayerMap,
                        Map<UUID, List<ItemStack>> playerItemStats) {
        this.uuid = uuid;
        this.templateId = templateId;
        this.themeId = themeId;
        this.depth = depth;
        this.startTime = startTime;
        this.finishTime = finishTime;
        this.dungeonResult = dungeonResult;
        if(teamStats != null) teamStats.forEach((key, value) -> {
            if(key != null && value != null) this.teamStats.put(key, new AtomicLong(value));
        });
        if(playerStats != null) playerStats.forEach((playerId, stats) -> {
            if(playerId == null) return;
            ConcurrentHashMap<String, AtomicLong> values = new ConcurrentHashMap<>();
            if(stats != null) stats.forEach((key, value) -> {
                if(key != null && value != null) values.put(key, new AtomicLong(value));
            });
            this.playerStats.put(playerId, values);
        });
        if(participatingPlayerMap != null) participatingPlayerMap.forEach((playerId, playerStatsValue) -> {
            if(playerId != null && playerStatsValue != null) this.participatingPlayerMap.put(playerId, playerStatsValue);
        });
        if(playerItemStats != null) playerItemStats.forEach((playerId, items) -> {
            if(playerId == null) return;
            CopyOnWriteArrayList<ItemStack> itemList = new CopyOnWriteArrayList<>();
            if(items != null) items.forEach(item -> {
                if(item != null) itemList.add(item);
            });
            this.playerItemStats.put(playerId, itemList);
        });
    }


    /**
     * 累加全队统计值。
     *
     * @param key   统计键，如 {@link #STAT_SCORE}、{@link #STAT_KILL_TOTAL}
     * @param value 累加值，可为负数
     */
    public void addTeamStat(@NotNull String key, long value){
        teamStats.computeIfAbsent(key, k -> new AtomicLong()).addAndGet(value);
    }

    /**
     * 获取全队统计值。
     *
     * @param key 统计键
     * @return 当前累计值，不存在返回 0
     */
    public long getTeamStat(@NotNull String key){
        AtomicLong value = teamStats.get(key);
        return value == null ? 0L : value.get();
    }

    /**
     * 获取队伍统计快照。
     * @return 统计键到统计值的复制结果
     */
    public Map<String, Long> getTeamStatsSnapshot(){
        Map<String, Long> snapshot = new HashMap<>();
        teamStats.forEach((key, value) -> snapshot.put(key, value.get()));
        return snapshot;
    }

    /**
     * 获取地牢通关耗时。
     * @return 结束时间未设置时返回 0，否则返回结束时间减去开始时间的毫秒数
     */
    public long getClearDuration(){
        if(finishTime <= 0L) return 0L;
        return Math.max(0L, finishTime - startTime);
    }

    /**
     * 获取玩家物品统计的快照。
     * @return 玩家 UUID 到物品列表的复制结果
     */
    public Map<UUID, List<ItemStack>> getPlayerItemStatsSnapshot(){
        Map<UUID, List<ItemStack>> snapshot = new HashMap<>();
        playerItemStats.forEach((playerId, items) -> snapshot.put(playerId,
                items == null ? List.of() : items.stream().filter(item -> item != null).toList()));
        return snapshot;
    }

    /**
     * 获取指定玩家的物品统计列表。
     *
     * @param playerId 玩家 UUID
     * @return 该玩家的物品列表，不存在记录时返回空列表
     */
    @NotNull
    public List<ItemStack> getPlayerItemStats(@NotNull UUID playerId){
        CopyOnWriteArrayList<ItemStack> items = playerItemStats.get(playerId);
        if(items == null) return List.of();
        return items.stream().filter(item -> item != null).toList();
    }

    /**
     * 记录参与玩家信息，忽略空 UUID、空玩家信息和离线状态不适用的数据对象。
     *
     * @param playerId 玩家 UUID
     * @param playerStats 玩家参与状态
     */
    public void addParticipatingPlayer(@NotNull UUID playerId, @NotNull PlayerStats playerStats){
        participatingPlayerMap.put(playerId, playerStats);
    }

    /**
     * 获取指定玩家的统计快照。
     * @param playerId 玩家 UUID
     * @return 统计键到统计值的复制结果
     */
    public Map<String, Long> getPlayerStatsSnapshot(@NotNull UUID playerId){
        Map<String, AtomicLong> values = playerStats.get(playerId);
        if(values == null) return Map.of();
        Map<String, Long> snapshot = new HashMap<>();
        values.forEach((key, value) -> snapshot.put(key, value.get()));
        return snapshot;
    }

    /**
     * 累加个人统计值。
     *
     * @param playerId 玩家 UUID
     * @param key      统计键
     * @param value    累加值，可为负数
     */
    public void addPlayerStat(@NotNull UUID playerId, @NotNull String key, long value){
        playerStats.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(key, k -> new AtomicLong()).addAndGet(value);
    }

    /**
     * 获取个人统计值。
     *
     * @param playerId 玩家 UUID
     * @param key      统计键
     * @return 当前累计值，不存在返回 0
     */
    public long getPlayerStat(@NotNull UUID playerId, @NotNull String key){
        ConcurrentHashMap<String, AtomicLong> playerMap = playerStats.get(playerId);
        if(playerMap == null) return 0L;
        AtomicLong value = playerMap.get(key);
        return value == null ? 0L : value.get();
    }
    
    /**
     * 记录玩家获取的物品。
     * <p>相似物品会合并到已有记录中，不限制统计数量的堆叠上限。</p>
     *
     * @param playerId 玩家 UUID
     * @param itemStack 获取的物品，数量必须大于 0
     */
    public void addPlayerItemStats(@NotNull UUID playerId, @NotNull ItemStack itemStack){
        if(itemStack.isAir() || itemStack.amount() <= 0) return;

        CopyOnWriteArrayList<ItemStack> itemStats = playerItemStats.computeIfAbsent(
                playerId,
                ignored -> new CopyOnWriteArrayList<>()
        );
        synchronized(itemStats){
            for(int index = 0; index < itemStats.size(); index++){
                ItemStack existing = itemStats.get(index);
                if(!ItemUtils.isStacking(existing, itemStack)) continue;
                itemStats.set(index, existing.withAmount(existing.amount() + itemStack.amount()));
                return;
            }
            itemStats.add(itemStack);
        }
    }

    public void addPlayerItemStats(@NotNull UUID playerId, @NotNull List<ItemStack> itemStacks) {
        if (itemStacks.isEmpty()) return;

        CopyOnWriteArrayList<ItemStack> itemStats = playerItemStats.computeIfAbsent(
                playerId,
                ignored -> new CopyOnWriteArrayList<>()
        );

        //锁定玩家专属的统计列表，保证批量添加期间不会有其他线程干扰（包括单个add方法）
        synchronized (itemStats) {
            // 遍历传入的待添加列表
            for(ItemStack incoming : itemStacks){
                // 防御性判空（虽然参数标注了@NotNull，但列表内元素可能为null）
                if(incoming == null || incoming.isAir() || incoming.amount() <= 0){
                    continue;
                }
                boolean merged = false;
                // 遍历当前玩家已有的统计物品，尝试合并
                for(int i = 0; i < itemStats.size(); i++){
                    ItemStack existing = itemStats.get(i);
                    if(ItemUtils.isStacking(existing, incoming)){
                        // 合并数量（用新对象替换旧对象）
                        itemStats.set(i, existing.withAmount(existing.amount() + incoming.amount()));
                        merged = true;
                        break; // 找到匹配就跳出内层循环，处理下一个incoming
                    }
                }

                //如果没有找到可合并的，直接追加
                if(!merged){
                    itemStats.add(incoming);
                }
            }
        }
    }




    /**
     * 累加分数，同时写入全队与个人维度。
     *
     * @param player 产生分数的玩家
     * @param score  分数，可为负数用于扣分场景
     */
    public void addScore(@NotNull RPGPlayer player, int score){
        addTeamStat(STAT_SCORE, score);
        addPlayerStat(player.getUuid(), STAT_SCORE, score);
    }

    /**
     * 累加击杀，同时更新全队与个人的 {@link #STAT_KILL_TOTAL} 与按怪物类型的击杀数。
     *
     * @param player      击杀者
     * @param monsterId 怪物ID
     */
    public void addKill(@NotNull RPGPlayer player, @NotNull String monsterId){
        String killTypeKey = statKillKey(monsterId);
        addTeamStat(STAT_KILL_TOTAL, 1);
        addTeamStat(killTypeKey, 1);
        addPlayerStat(player.getUuid(), STAT_KILL_TOTAL, 1);
        addPlayerStat(player.getUuid(), killTypeKey, 1);
    }

    /**
     * 累加采集统计，同时写入全队与个人维度。
     *
     * @param player   采集者
     * @param itemId 物品ID
     * @param count    采集数量
     */
    public void addGather(@NotNull RPGPlayer player, @NotNull String itemId, int count){
        String key = statGatherKey(itemId);
        addTeamStat(key, count);
        addPlayerStat(player.getUuid(), key, count);
    }

    /**
     * 累加经验值，同时写入全队与个人维度。
     *
     * @param player 获取经验值的玩家
     * @param exp    经验值数量
     */
    public void addExp(@NotNull RPGPlayer player, long exp){
        addTeamStat(STAT_EXP, exp);
        addPlayerStat(player.getUuid(), STAT_EXP, exp);
    }

    /**
     * 累加造成伤害，同时写入全队与个人维度。
     *
     * @param player 造成伤害的玩家
     * @param amount 伤害值
     */
    public void addDamageDealt(@NotNull RPGPlayer player, long amount){
        addTeamStat(STAT_DAMAGE_DEALT, amount);
        addPlayerStat(player.getUuid(), STAT_DAMAGE_DEALT, amount);
    }

    /**
     * 累加承受伤害，同时写入全队与个人维度。
     *
     * @param player 承受伤害的玩家
     * @param amount 伤害值
     */
    public void addDamageTaken(@NotNull RPGPlayer player, long amount){
        addTeamStat(STAT_DAMAGE_TAKEN, amount);
        addPlayerStat(player.getUuid(), STAT_DAMAGE_TAKEN, amount);
    }



    /**
     * 内部记录
     * @param username 玩家用户名
     * @param online 结算时是否在线
     */
    public record PlayerStats(String username, boolean online){

    }
}
