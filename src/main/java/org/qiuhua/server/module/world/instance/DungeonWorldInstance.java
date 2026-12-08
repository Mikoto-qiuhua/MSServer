package org.qiuhua.server.module.world.instance;

import lombok.Getter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.event.entity.EntityDeathEvent;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.tag.Tag;
import net.minestom.server.timer.TaskSchedule;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.qiuhua.server.base.dungeon.AbstractDungeonTheme;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.base.loot.loots.ItemLoot;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.module.database.ui.LoadingMainUi;
import org.qiuhua.server.module.dungeon.*;
import org.qiuhua.server.module.dungeon.data.DungeonThemePlayerData;
import org.qiuhua.server.module.dungeon.event.DungeonEvent;
import org.qiuhua.server.module.dungeon.template.DungeonSpawnGroup;
import org.qiuhua.server.module.dungeon.template.DungeonTemplate;
import org.qiuhua.server.module.dungeon.theme.DungeonDepthInfoTemplate;
import org.qiuhua.server.module.dungeon.ui.DungeonMainHUD;
import org.qiuhua.server.module.dungeon.ui.DungeonResultUi;
import org.qiuhua.server.module.monster.entity.GatherableEntity;
import org.qiuhua.server.module.monster.event.GatherableDepletedEvent;
import org.qiuhua.server.module.monster.event.MonsterDeathEvent;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.quest.Task;
import org.qiuhua.server.module.quest.event.DungeonTaskUpdateEvent;
import org.qiuhua.server.module.world.WorldState;
import org.qiuhua.server.module.world.config.WorldConfigData;
import org.qiuhua.server.module.world.region.RegionTriggeredCallback;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.ScriptFile;
import org.qiuhua.server.utils.script.ScriptRuntime;
import org.qiuhua.server.utils.script.ScriptType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class DungeonWorldInstance extends AbstractWorldInstance {

    /**
     * 本次地牢所绑定的主题对象
     */
    @Getter
    private AbstractDungeonTheme dungeonTheme = null;

    /**
     * 地牢状态
     */
    @Getter
    private DungeonState dungeonState;

    /**
     * 当前地牢所属的玩家队伍
     */
    @Getter
    private PartyData partyData;

    /**
     * 当前地牢的深度
     */
    @Getter
    private int depth = 0;

    /**
     * 当前使用的地牢深度信息
     */
    @Getter
    private DungeonDepthInfoTemplate dungeonInfo;

    /**
     * 当前地牢使用的地牢模版
     */
    @Getter
    private DungeonTemplate dungeonTemplate;


    /**
     * 当前地牢结算对象
     */
    private DungeonSettlement dungeonSettlement;

    /**
     * 当前地牢通关条件的临时任务记录，不属于任何玩家任务数据。
     */
    @Getter
    private QuestRecord dungeonQuestRecord;

    /**
     * 是否已经为当前或下一次地牢 tick 安排任务 HUD 刷新。
     * 用于合并同一 tick 内连续发生的多次任务变更，避免重复发送数据包。
     */
    private final AtomicBoolean dungeonTaskHudUpdateScheduled = new AtomicBoolean();

    /**
     * 本局已经执行过的一次性操作标记。
     * 用于同一运行内避免重复生成、重复开门等流程；键仅在当前运行范围内有效。
     */
    private final ConcurrentHashMap.KeySetView<String, Boolean> onceKeySet = ConcurrentHashMap.newKeySet();

    /**
     * 当前地牢的脚本运行
     */
    private ScriptRuntime scriptRuntime;

    /**
     * 地牢当前的数据统计
     */
    @Getter
    private DungeonStats dungeonStats;



    public DungeonWorldInstance(WorldConfigData worldConfigData) {
        super(worldConfigData, UUID.randomUUID());
    }


    /**
     * 初始化地牢世界 异步加载世界本身存储的内容 区块和区块内保存的实体
     * @param dungeonTheme
     * @param dungeonInfo
     * @param partyData
     * @param depth
     */
    public void start(AbstractDungeonTheme dungeonTheme, DungeonDepthInfoTemplate dungeonInfo, DungeonTemplate dungeonTemplate, PartyData partyData, int depth) {
        if(dungeonState != null){
            return;
        }
        this.dungeonTheme = dungeonTheme;
        this.partyData = partyData;
        this.dungeonInfo = dungeonInfo;
        this.dungeonTemplate = dungeonTemplate;
        this.depth = depth;
        this.dungeonStats = new DungeonStats(this);
        this.dungeonQuestRecord = new QuestRecord("dungeon:" + dungeonTemplate.getTemplateId() + ":" + getUuid());
        this.dungeonQuestRecord.initializeTasks(dungeonTemplate.getTaskMap().values());
        this.dungeonState = DungeonState.LOADING;
        //队伍设置进入地牢
        partyData.setDungeonWorldInstance(this);
        //全部玩家增加一次累计进入次数
        partyData.getPlayer().forEach(rpgPlayer -> {
            DungeonThemePlayerData dungeonThemePlayerData = rpgPlayer.getDungeonThemeDataMap().get(this.dungeonTheme.getThemeId());
            dungeonThemePlayerData.addTotalAttempts();
            //增加地牢对局记录
            dungeonThemePlayerData.addDungeonRecord(getUuid());
            //给玩家打开加载界面
            LoadingMainUi.open(rpgPlayer);
        });

        eventNode().addListener(MonsterDeathEvent.class, this::onMonsterDeathEvent);
        eventNode().addListener(GatherableDepletedEvent.class, this::onGatherableDepletedEvent);
        eventNode().addListener(PlayerSpawnEvent.class, this::onPlayerSpawnEvent);
        eventNode().addListener(RemoveEntityFromInstanceEvent.class, this::onRemoveEntityFromInstanceEvent);
        eventNode().addListener(DungeonTaskUpdateEvent.class, this::onDungeonTaskUpdateEvent);


        MSLogger.debug("地牢 {} 状态推进 -> {}", getDimensionName(), dungeonState);
        //开始加载全部区块
        CompletableFuture<Void> preloadFuture = preloadAllChunks();
        preloadFuture.thenRun(() -> scheduleNextTick(ignored -> startPreparing()));
    }

    /**
     * 触发一个指定的生成组
     * @param spawnGroupId 生成组ID
     * @param pos 生成的位置
     * @return
     */
    public CompletableFuture<List<AbstractMonsterEntity<?>>> triggerSpawnGroup(String spawnGroupId, Pos pos){
        if(dungeonTemplate == null || !dungeonTemplate.getSpawnGroupsMap().containsKey(spawnGroupId)){ return CompletableFuture.completedFuture(null);}
        DungeonSpawnGroup dungeonSpawnGroup = dungeonTemplate.getSpawnGroupsMap().get(spawnGroupId);
        return dungeonSpawnGroup.spawn(this, pos, Map.of("dungeon", this));
    }

    /**
     * 触发一个指定的生成组
     * @param spawnGroupId 生成组ID
     * @return
     */
    public CompletableFuture<List<AbstractMonsterEntity<?>>> triggerSpawnGroup(String spawnGroupId){
        if(dungeonTemplate == null || !dungeonTemplate.getSpawnGroupsMap().containsKey(spawnGroupId)){ return CompletableFuture.completedFuture(null);}
        DungeonSpawnGroup dungeonSpawnGroup = dungeonTemplate.getSpawnGroupsMap().get(spawnGroupId);
        return dungeonSpawnGroup.spawn(this, Map.of("dungeon", this));
    }


    /**
     * 准备阶段
     * 预生成怪物，其他后期实体等
     */
    private void startPreparing(){
        if(dungeonState != DungeonState.LOADING) return;
        MSLogger.debug("地牢 {} 状态推进 {} -> {}", getDimensionName(), dungeonState, DungeonState.PREPARING);
        this.dungeonState = DungeonState.PREPARING;

        scriptRuntime = new ScriptRuntime(dungeonTemplate.getScriptLoader(), this, Map.of("dungeon", this));

        Map<String, Object> variables = Map.of("dungeon", this);
        List<CompletableFuture<List<AbstractMonsterEntity<?>>>> futures = dungeonTemplate.getSpawnGroupsMap().values().stream()
                .filter(DungeonSpawnGroup::isAutoStart)
                .map(dungeonSpawnGroup -> dungeonSpawnGroup.spawn(this, variables))
                .toList();
        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).thenRun(() -> {
            scriptRuntime.dispatch(ScriptType.DUNGEON_LOAD, function -> true);
            scheduleNextTick(ignored -> {
                startRunning();
            });
        });
    }

    /**
     * 运行阶段，将玩家全部tp进来,发送基础的hud
     */
    @SuppressWarnings("unchecked")
    private void startRunning(){
        if(dungeonState != DungeonState.PREPARING) return;
        MSLogger.debug("地牢 {} 状态推进 {} -> {}", getDimensionName(), dungeonState, DungeonState.RUNNING);
        this.dungeonState = DungeonState.RUNNING;
        //创建一个任务 用于定时更新地牢内玩家的倒计时HUD
        scheduler().buildTask(()->{
            DungeonMainHUD.sendDungeonStatePacket(this);
        }).repeat(TaskSchedule.seconds(10)).schedule();

        CompletableFuture<Void>[] futures = partyData.getPlayer().stream()
                .map(rpgPlayer -> {
                    if(!rpgPlayer.isOnline()){
                        return CompletableFuture.completedFuture(null);
                    }
                    return tp(rpgPlayer);
                })
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(futures).thenRun(() -> {
            Long now = System.currentTimeMillis();
            scriptRuntime.dispatch(ScriptType.DUNGEON_START, function -> true);
            MSLogger.debug("地牢 {} 玩家已全部入场,本次加载耗时 {}ms", getDimensionName(), now - createTime);
        });
    }


    /**
     * 结算阶段 整个结果必须是异步的
     * 根据结算类型去处理奖励
     * 将地牢倒计时修改为30秒
     * @param dungeonResult
     */
    public void startFinishing(DungeonResult dungeonResult){
        if(dungeonState == DungeonState.FINISHED || dungeonState == DungeonState.FINISHING) return;
        MSLogger.debug("地牢 {} 状态推进 {} -> {},结束类型 {}", getDimensionName(), dungeonState, DungeonState.FINISHING, dungeonResult);
        dungeonState = DungeonState.FINISHING;
        worldTimeLeft = 30;
        DungeonMainHUD.sendDungeonStatePacket(this);
        DungeonMainHUD.sendDungeonTaskInfoPacket(this);
        //清理地牢内全部实体
        getEntities().forEach(entity -> {
            if(entity instanceof RPGPlayer) return;
            entity.remove();
        });

        CompletableFuture.supplyAsync(()-> new DungeonSettlement(this, dungeonResult))
                .thenAccept(settlement -> {
                    this.dungeonSettlement = settlement;
                    scriptRuntime.dispatch(ScriptType.DUNGEON_FINISH, function -> true);
                    //切到下一个实例tick执行js脚本
                    scheduleNextTick(ignored -> {
                        startFinished();
                    });
                });
    }
    /**
     * 结束阶段 给玩家发放奖励和信息展示
     */
    private void startFinished(){
        MSLogger.debug("地牢 {} 状态推进 {} -> {}", getDimensionName(), dungeonState, DungeonState.FINISHED);
        dungeonState = DungeonState.FINISHED;
        if(dungeonSettlement.getDungeonResult() != DungeonResult.SUCCESS){
            MSLogger.debug(partyData.getOwner(), "的派对通关地牢 {} 失败,深度 {}", dungeonTheme.getThemeId(), depth);
            DungeonResultUi.open(this);
            saveDungeonRecord();
            return;
        }

        //成功结算 只有在线玩家才能执行
        partyData.getPlayer().forEach(rpgPlayer -> {
            if(!rpgPlayer.isOnline() || !dungeonSettlement.getLootResultMap().containsKey(rpgPlayer.getUuid()) || rpgPlayer.getPlayerState() != PlayerState.Ready){
                MSLogger.debug(rpgPlayer, "领取地牢 {} 奖励失败,玩家不在线", dungeonTheme.getThemeId());
                return;
            }
            DungeonThemePlayerData dungeonThemePlayerData = rpgPlayer.getDungeonThemeDataMap().get(dungeonTheme.getThemeId());
            //有通关次数的情况
            if(dungeonThemePlayerData.hasEntryTimes()){
                List<ILootResult> lootResults = dungeonSettlement.getLootResultMap().get(rpgPlayer.getUuid());
                if(lootResults != null){
                    //增加通关次数
                    dungeonThemePlayerData.addPeriodClear();
                    lootResults.forEach(lootResult -> {
                        lootResult.run(rpgPlayer);
                        //如果是物品战利品那就加入到玩家的物品获取列表中
                        if(lootResult instanceof ItemLoot.ItemILootResult itemLootResult){
                            dungeonStats.addPlayerItemStats(rpgPlayer.getUuid(), itemLootResult.getItemStackList());
                        }
                    });
                    MSLogger.debug(rpgPlayer, "地牢主题 {} 的奖励领取次数 {}/{},奖励数量 {}", dungeonTheme.getThemeId(), dungeonThemePlayerData.getPeriodClears(), dungeonTheme.getDungeonEntryLimit().getTotal(), lootResults.size());
                }
            }else {
                MSLogger.debug(rpgPlayer, "地牢主题 {} 的奖励已达到领取上限  {}/{}",dungeonTheme.getThemeId(), dungeonThemePlayerData.getPeriodClears(), dungeonTheme.getDungeonEntryLimit().getTotal());
            }

            if(dungeonThemePlayerData.getDepth() == depth){
                dungeonThemePlayerData.setDepth(depth + 1);
            }
        });
        DungeonResultUi.open(this);
        saveDungeonRecord();
    }

    /**
     * 保存本次地牢结算记录。
     */
    private void saveDungeonRecord(){
        DungeonManager.saveDungeonRecord(dungeonStats).exceptionally(exception -> {
            MSLogger.error("地牢 {} 记录保存失败", exception, getUuid());
            return null;
        });
    }








    /**
     * 接收区域系统发布的进入和离开事件，并转发给当前地牢脚本运行时。
     *
     * @param regionId 被触发区域的稳定 ID
     * @param callback 区域触发玩家和触发类型
     */
    @Override
    public void onRegionTriggered(@NonNull String regionId, @NonNull RegionTriggeredCallback callback){
        if(scriptRuntime != null) {
            scheduleNextTick(ignored -> {
                if(callback.type() == RegionTriggeredCallback.Type.ENTERED){
                    scriptRuntime.dispatch(ScriptType.REGION_ENTER, function -> {
                        if(!function.params().containsKey("id")) return true;
                        return function.params().get("id").equals(regionId);
                    }, callback.player(), regionId);
                }else if(callback.type() == RegionTriggeredCallback.Type.EXITED){
                    scriptRuntime.dispatch(ScriptType.REGION_LEAVE, function -> {
                        if(!function.params().containsKey("id")) return true;
                        return function.params().get("id").equals(regionId);
                    }, callback.player(), regionId);
                }
            });
        }
        super.onRegionTriggered(regionId, callback);
    }

    /**
     * 获取当前地牢的通关任务条目。
     *
     * @return 当前模板的通关任务条目
     */
    public List<Task> getDungeonTasks() {
        if(dungeonTemplate == null) return List.of();
        return List.copyOf(dungeonTemplate.getTaskMap().values());
    }

    /**
     * 尝试登记本局的一次性操作键。
     *
     * @param key 一次性操作标识
     * @return 首次登记成功返回 {@code true}，键已登记或运行不可操作时返回 {@code false}
     */
    public boolean markOnce(@NotNull String key){
        if(key.isEmpty() || !isAlive()) return false;
        return onceKeySet.add(key);
    }

    /**
     * 判断运行是否处于可接受玩法事件的状态（PREPARING 或 RUNNING）。
     *
     * @return 可接受玩法事件返回 {@code true}
     */
    public boolean isAlive(){
        return dungeonState == DungeonState.PREPARING || dungeonState == DungeonState.RUNNING;
    }

    /**
     * 将当前实例内的怪物死亡事件转发给地牢脚本运行时。
     *
     * @param event  怪物死亡事件
     */
    private void onMonsterDeathEvent(MonsterDeathEvent event){
        AbstractMonsterEntity<?> monsterEntity = event.getEntity();
        if(event.getKiller() != null && event.getKiller() instanceof RPGPlayer rpgPlayer){
            String monsterId = monsterEntity.getMonsterId();
            if(scriptRuntime != null) scriptRuntime.dispatch(ScriptType.MONSTER_DEATH, function -> monsterId.equals(function.params().getOrDefault("id", monsterId)), rpgPlayer);
            dungeonStats.addKill(rpgPlayer, monsterEntity.getMonsterId());
            int score = monsterEntity.getTag(Tag.Integer("score").defaultValue(0));
            if(isAlive() && score > 0 && dungeonStats != null){
                DungeonEvent.Score dungeonEvent = new DungeonEvent.Score(this, rpgPlayer, score);
                MinecraftServer.getGlobalEventHandler().call(dungeonEvent);
                if (dungeonEvent.isCancelled()) return;
                dungeonStats.addScore(rpgPlayer, dungeonEvent.getScore());
            }
        }
    }

    /**
     * 记录当前实例内的采集物耗尽次数，再触发地牢脚本。
     *
     * @param event 采集物耗尽事件
     */
    private void onGatherableDepletedEvent(GatherableDepletedEvent event){
        GatherableEntity gatherableEntity = event.getEntity();
        RPGPlayer rpgPlayer = event.getPlayer();
        String gatherableId = gatherableEntity.getMonsterId();
        if(scriptRuntime != null){
            scriptRuntime.dispatch(ScriptType.GATHER_DEATH,
                    function -> gatherableId.equals(function.params().getOrDefault("id", gatherableId)),
                    rpgPlayer);
        }
        dungeonStats.addGather(rpgPlayer, gatherableId);
        int score = gatherableEntity.getTag(Tag.Integer("score").defaultValue(0));
        if(isAlive() && score > 0 && dungeonStats != null){
            DungeonEvent.Score dungeonEvent = new DungeonEvent.Score(this, rpgPlayer, score);
            MinecraftServer.getGlobalEventHandler().call(dungeonEvent);
            if (dungeonEvent.isCancelled()) return;
            dungeonStats.addScore(rpgPlayer, dungeonEvent.getScore());
        }
    }




    /**
     * 玩家加入世界 唤起HUD并立马刷新一次
     * @param event
     */
    private void onPlayerSpawnEvent(PlayerSpawnEvent event){
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        DungeonMainHUD.open(rpgPlayer);
    }

    /**
     * 玩家离开世界 关闭HUD
     * @param event
     */
    private void onRemoveEntityFromInstanceEvent(RemoveEntityFromInstanceEvent event){
        if(event.getEntity() instanceof RPGPlayer rpgPlayer){
            DungeonMainHUD.close(rpgPlayer);
            //在结算阶段时 只剩最后一个玩家的话那就清理地牢
            if(dungeonState == DungeonState.FINISHED && getPlayers().size() == 1){
                scheduler().scheduleNextTick(this::remove);
            }
        }
    }

    /**
     * 地牢任务更新时刷新当前地牢任务信息
     * @param event
     */
    public void onDungeonTaskUpdateEvent(DungeonTaskUpdateEvent event){
        if(!isAlive()) return;
        if(!dungeonTaskHudUpdateScheduled.compareAndSet(false, true)) return;
        scheduleNextTick(ignored -> {
            dungeonTaskHudUpdateScheduled.set(false);
            if(dungeonQuestRecord != null && dungeonState != DungeonState.FINISHED) {
                DungeonMainHUD.sendDungeonTaskInfoPacket(this);
            }
        });
    }



    @Override
    public void tryChunkUnload(){
    }

    /**
     * 重写定时任务
     * 这里对地牢世界特殊处理
     */
    @Override
    protected void worldScheduledTasks(){
        //加载阶段和等待阶段不倒计时
        if(dungeonState == DungeonState.PREPARING || dungeonState == DungeonState.LOADING){
            return;
        }
        //世界剩余时间大于0的时候 并且是活跃状态 才减少剩余时间
        if(worldTimeLeft > 0 && worldState == WorldState.ACTIVE){
            worldTimeLeft--;
            //MSLogger.debug("地牢 {} 剩余时间 {}", getDimensionName(), worldTimeLeft);
        }
        //世界剩余时间等于0的情况下
        if(worldTimeLeft == 0 && worldState == WorldState.ACTIVE){
            //如果当前阶段是已结束 那就直接移除世界
            if(dungeonState == DungeonState.FINISHED){
                worldState = WorldState.EXPIRE;
                remove();
                return;
            }
            //如果还是运行状态 那就设置为超时结束
            if(dungeonState == DungeonState.RUNNING){
                startFinishing(DungeonResult.TIMEOUT);
            }
        }
    }

    /**
     * 这里重写清理世界的时候将原有派对的地牢实例设置为null
     * @return
     */
    @Override
    public CompletableFuture<Boolean> remove(){
        if(scriptRuntime != null){
            scriptRuntime.close();
        }
        dungeonTaskHudUpdateScheduled.set(false);
        dungeonQuestRecord = null;
        if(partyData != null){
            partyData.setDungeonWorldInstance(null);
        }
        return super.remove();
    }

}
