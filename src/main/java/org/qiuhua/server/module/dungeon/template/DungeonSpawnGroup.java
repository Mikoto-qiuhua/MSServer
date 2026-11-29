package org.qiuhua.server.module.dungeon.template;

import lombok.Getter;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.Instance;
import net.minestom.server.tag.Tag;
import org.apache.commons.math3.distribution.EnumeratedDistribution;
import org.apache.commons.math3.util.Pair;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.monster.MonsterManager;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.utils.StringUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
/**
 * 地牢模板中的一组怪物生成配置，负责保存生成触发条件、位置和候选怪物信息。
 */
@Getter
public class DungeonSpawnGroup {

    private static final Random random = ThreadLocalRandom.current();

    /** 是否在地牢准备阶段自动执行本生成组。 */
    private final boolean autoStart;

    /** 整个生成组每次触发的概率，范围为 0～1。 */
    private final double chance;

    /** 本次生成总数量表达式。 */
    private final String amount;

    /** 预编译的生成总数量占位符。 */
    private final PlaceholderInt amountPlaceholder;

    /** 生成位置的中心坐标。 */
    private final Pos spawnPoint;

    /** 生成位置的随机半径，单位为方块。 */
    private final int spawnRadius;

    /** 是否生成在地面上。 */
    private final boolean isGround;

    /** 是否跳过怪物碰撞箱检查，仅检查生成点和脚下方块。 */
    private final boolean unsafeSpawn;


    /** 本生成组可供随机抽取的怪物候选项。 */
    private final List<Entry> entries;

    @Getter
    private final String id;

    /**
     * 从配置节点读取生成组的全部字段和候选怪物。
     *
     * @param config 生成组配置节点
     */
    public DungeonSpawnGroup(ConfigurationSection config, String id) {
        this.id = id;
        this.autoStart = config.getBoolean("autoStart", false);
        this.amount = config.getString("amount", "0");
        this.amountPlaceholder = PlaceholderManager.intValue(amount, 0);
        this.spawnPoint = StringUtils.parsePosition(config.getString("spawnPoint","0,0,0"));
        this.spawnRadius = config.getInt("spawnRadius", 0);
        this.entries = parseEntries(config.getMapList("entries"));
        this.isGround = config.getBoolean("isGround", true);
        this.unsafeSpawn = config.getBoolean("unsafeSpawn", false);
        this.chance = config.getDouble("chance", 1);
    }


    /**
     * 获取一次随机的怪物列表
     * @param variables 占位符变量
     * @return
     */
    public List<AbstractMonsterEntity<?>> random(Map<String, Object> variables){
        List<Pair<Entry, Double>> weightedEntries = new ArrayList<>();
        for(Entry entry : entries){
            weightedEntries.add(new Pair<>(entry, entry.getWeight(variables)));
        }
        EnumeratedDistribution<Entry> enumeratedDistribution = new EnumeratedDistribution<>(weightedEntries);
        Object[] sampleArray = enumeratedDistribution.sample(amountPlaceholder.get(null, null, variables));
        List<Entry> randomEntryList = Arrays.stream(sampleArray).map(Entry.class::cast).toList();

        List<AbstractMonsterEntity<?>> monsters = new ArrayList<>();
        for(Entry entry : randomEntryList){
            AbstractMonsterEntity<?> monsterEntity = entry.getMonsterEntity(variables);
            if(monsterEntity == null){
                MSLogger.warn("地牢怪物生成组 {} 创建怪物失败,未注册的怪物 ID: {}", id, entry.monsterId);
                continue;
            }
            monsters.add(monsterEntity);
        }
        return monsters;
    }



    /**
     * 异步创建并挂载本组随机抽取的所有怪物。
     *
     * @param instance 怪物将挂载到的目标世界实例
     * @param spawnPos 本次生成的中心位置
     * @param variables 占位符变量
     * @return 所有怪物挂载完成后返回已生成实体列表的异步结果
     */
    public CompletableFuture<List<AbstractMonsterEntity<?>>> spawn(Instance instance, Pos spawnPos, Map<String, Object> variables){
        if (chance <= 0.0 || (chance < 1.0 && random.nextDouble() >= chance)) {
            return CompletableFuture.completedFuture(List.of());
        }

        List<AbstractMonsterEntity<?>> monsterEntities = random(variables);
        List<CompletableFuture<Void>> spawnFutures = new ArrayList<>();
        List<AbstractMonsterEntity<?>> spawnedEntities = new ArrayList<>();
        // 仅记录本次触发已分配的方块，避免采集物吸附到同一方块中心。
        Set<BlockVec> usedSpawnBlocks = new HashSet<>();
        for(AbstractMonsterEntity<?> monsterEntity : monsterEntities){
            Pos validSpawnPos = findValidSpawnPos(instance, spawnPos, monsterEntity.getBoundingBox(), usedSpawnBlocks);
            if(validSpawnPos == null){
                MSLogger.warn("地牢怪物生成组 {} 生成怪物失败,找不到有效位置,怪物: {},中心位置: {}", id, monsterEntity.getMonsterId(), spawnPos);
                continue;
            }
            spawnedEntities.add(monsterEntity);
            Pos targetPos = validSpawnPos.withYaw(random.nextFloat(-180, 180));
            spawnFutures.add(monsterEntity.setInstance(instance, targetPos).whenComplete((ignored, throwable) -> {
                if(throwable != null){
                    MSLogger.warn("地牢怪物生成组 {} 生成怪物 {} 失败,位置: {},原因: {}", id, monsterEntity.getMonsterId(), targetPos, throwable.getMessage());
                }
            }));
        }
        return CompletableFuture.allOf(spawnFutures.toArray(CompletableFuture[]::new))
                .thenApply(ignored -> spawnedEntities);
    }

    public CompletableFuture<List<AbstractMonsterEntity<?>>> spawn(Instance instance, Map<String, Object> variables){
        return spawn(instance, spawnPoint, variables);
    }




    private Pos randomSpawnPos(Pos centerPos){
        if(spawnRadius <= 0) return centerPos;
        double angle = random.nextDouble(Math.PI * 2);
        double distance = Math.sqrt(random.nextDouble()) * spawnRadius;
        return centerPos.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
    }


    private Pos findValidSpawnPos(Instance instance, Pos centerPos, BoundingBox boundingBox,
                                  Set<BlockVec> usedSpawnBlocks){
        if(spawnRadius <= 0){
            return isValidSpawnPos(instance, centerPos, boundingBox) ? centerPos : null;
        }
        for(int attempt = 0; attempt < 16; attempt++){
            Pos candidate = attempt == 0 ? centerPos : randomSpawnPos(centerPos);
            BlockVec block = candidate.asBlockVec();
            if(!usedSpawnBlocks.contains(block) && isValidSpawnPos(instance, candidate, boundingBox)){
                usedSpawnBlocks.add(block);
                return candidate;
            }
        }
        return null;
    }


    private boolean isValidSpawnPos(Instance instance, Pos position, BoundingBox boundingBox){
        if(unsafeSpawn){
            int x = (int) Math.floor(position.x());
            int y = (int) Math.floor(position.y());
            int z = (int) Math.floor(position.z());
            return instance.getBlock(x, y, z).isAir()
                    && (!isGround || instance.getBlock(x, y - 1, z).isSolid());
        }

        int minX = (int) Math.floor(position.x() - boundingBox.width() / 2);
        int maxX = (int) Math.floor(position.x() + boundingBox.width() / 2 - 1.0E-6);
        int minZ = (int) Math.floor(position.z() - boundingBox.depth() / 2);
        int maxZ = (int) Math.floor(position.z() + boundingBox.depth() / 2 - 1.0E-6);
        int minY = (int) Math.floor(position.y());
        int maxY = (int) Math.floor(position.y() + boundingBox.height() - 1.0E-6);

        for(int x = minX; x <= maxX; x++){
            for(int z = minZ; z <= maxZ; z++){
                if(isGround && !instance.getBlock(x, minY - 1, z).isSolid()) return false;
                for(int y = minY; y <= maxY; y++){
                    Block block = instance.getBlock(x, y, z);
                    if(!block.isAir()) return false;
                }
            }
        }
        return true;
    }













    private static List<Entry> parseEntries(List<Map<?,?>> values) {
        List<Entry> result = new ArrayList<>();
        for(Map<?,?> value : values) {
            Entry entry = new Entry(asStringMap(value));
            result.add(entry);
        }
        return result;
    }


    /**
     * 生成组中的一个怪物候选项，描述怪物 ID、抽取权重和生成时的表达式。
     */
    private static class Entry {

        /** 已注册的怪物 ID。 */
        private final String monsterId;

        /** 候选项的随机抽取权重表达式。 */
        private final String weight;

        /** 怪物生成等级表达式。 */
        private final String level;

        /** 怪物击杀后写入地牢统计的积分表达式。 */
        private final String score;

        /** 预编译的抽取权重占位符。 */
        private final PlaceholderDouble weightPlaceholder;

        /** 预编译的怪物等级占位符。 */
        private final PlaceholderInt levelPlaceholder;

        /** 预编译的怪物积分占位符。 */
        private final PlaceholderInt scorePlaceholder;


        private Entry(Map<String, Object> config) {
            this.monsterId = config.getOrDefault("monsterId", "").toString();
            this.weight = config.getOrDefault("weight", "1").toString();
            this.level = config.getOrDefault("level", "1").toString();
            this.score = config.getOrDefault("score", "0").toString();
            this.weightPlaceholder = PlaceholderManager.doubleValue(weight, 0.0);
            this.levelPlaceholder = PlaceholderManager.intValue(level, 0);
            this.scorePlaceholder = PlaceholderManager.intValue(score, 0);
        }


        public double getWeight(Map<String, Object> variables){
            return weightPlaceholder.get(null, null, variables);
        }

        public int getLevel(Map<String, Object> variables){
            return levelPlaceholder.get(null, null, variables);
        }

        public int getScore(Map<String, Object> variables){
            return scorePlaceholder.get(null, null, variables);
        }


        /**
         * 获取创建的怪物实体
         * @param variables 占位符变量
         * @return
         */
        @Nullable
        public AbstractMonsterEntity<?> getMonsterEntity(Map<String, Object> variables){
            AbstractMonsterEntity<?> monsterEntity = MonsterManager.getMonsterEntity(monsterId);
            if(monsterEntity == null) return null;
            //先计算等级
            int level = getLevel(variables);
            int score = getScore(variables);
            //设置等级
            monsterEntity.setLevel(level);
            //写入分数字段
            monsterEntity.setTag(Tag.Integer("score"), score);
            return monsterEntity;
        }


    }








    private static Map<String, Object> asStringMap(Map<?, ?> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        source.forEach((key, value) -> result.put(String.valueOf(key), value));
        return result;
    }
}
