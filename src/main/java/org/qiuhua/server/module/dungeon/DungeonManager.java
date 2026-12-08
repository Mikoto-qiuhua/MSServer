package org.qiuhua.server.module.dungeon;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.dungeon.AbstractDungeonTheme;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.dungeon.command.DungeonCommand;
import org.qiuhua.server.module.dungeon.config.DungeonConfig;
import org.qiuhua.server.module.dungeon.config.DungeonMessageConfig;
import org.qiuhua.server.module.dungeon.config.DungeonTemplateFileConfig;
import org.qiuhua.server.module.dungeon.config.DungeonThemeFileConfig;
import org.qiuhua.server.module.dungeon.database.DungeonRecordRepository;
import org.qiuhua.server.module.dungeon.data.DungeonThemePlayerData;
import org.qiuhua.server.module.dungeon.database.DungeonThemePlayerDataModule;
import org.qiuhua.server.module.dungeon.listener.DungeonListener;
import org.qiuhua.server.module.dungeon.template.DungeonTemplate;
import org.qiuhua.server.module.dungeon.theme.DungeonDepthInfoTemplate;
import org.qiuhua.server.module.dungeon.ui.DungeonMainHUD;
import org.qiuhua.server.module.dungeon.ui.DungeonMainUi;
import org.qiuhua.server.module.dungeon.ui.DungeonResultUi;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.party.command.PartyCommand;
import org.qiuhua.server.module.party.config.PartyConfig;
import org.qiuhua.server.module.party.listener.PartyListener;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.WorldManager;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;

public class DungeonManager {

    /** 当前已加载的地牢主题。 */
    public static final Map<String, AbstractDungeonTheme> themeMap = new HashMap<>();

    /** 当前已经加载的地牢模版。 */
    public static final Map<String, DungeonTemplate> templateMap = new HashMap<>();

    /**
     * 全部已加载的对局记录
     * 这里只记录了已完成的数据
     */
    public static final ConcurrentHashMap<UUID, DungeonStats> dungeon_Records = new ConcurrentHashMap<>();

    private static final DungeonRecordRepository dungeonRecordRepository = new DungeonRecordRepository();


    /**
     * 加载地牢配置并注册地牢与组队指令、监听器。
     */
    public static void init(){
        ConfigManager.loadConfig("dungeon", "message", new DungeonMessageConfig());
        ConfigManager.loadConfig("dungeon", "config", new DungeonConfig());
        ConfigManager.loadConfig("dungeon", "themes", new DungeonThemeFileConfig());
        ConfigManager.loadConfig("dungeon", "templates", new DungeonTemplateFileConfig());
        ConfigManager.loadConfig("dungeon", "main_ui", new DungeonMainUi());
        ConfigManager.loadConfig("dungeon", "main_hud", new DungeonMainHUD());
        ConfigManager.loadConfig("dungeon", "result_ui", new DungeonResultUi());
        new DungeonListener();
        new DungeonCommand();
        DatabaseManager.register(dungeonRecordRepository);
        DatabaseManager.register(new DungeonThemePlayerDataModule());
    }

    /**
     * 加载一个地牢记录
     * @param runId
     * @return
     */
    public static CompletableFuture<DungeonStats> loadDungeonRecord(UUID runId){
        DungeonStats cached = dungeon_Records.get(runId);
        if(cached != null) return CompletableFuture.completedFuture(cached);
        return dungeonRecordRepository.load(runId).thenApply(data -> {
            if(data != null) dungeon_Records.putIfAbsent(runId, data);
            return data;
        });
    }

    /**
     * 保存一个地牢记录
     * @param stats
     * @return
     */
    public static CompletableFuture<Void> saveDungeonRecord(DungeonStats stats){
        dungeon_Records.put(stats.getUuid(), stats);
        return dungeonRecordRepository.save(stats);
    }

    /**
     * 加载并为指定玩家打开一条地牢历史记录。
     * @param player 查看记录的玩家
     * @param runId 地牢对局 UUID
     * @return 记录加载结果；记录不存在时结果为 null
     */
    public static CompletableFuture<DungeonStats> openDungeonRecord(RPGPlayer player, UUID runId){
        return loadDungeonRecord(runId).thenApply(stats -> {
            player.scheduler().scheduleNextTick(() -> {
                if(stats == null){
                    MSLogger.warn(player, "请求查看地牢记录 {},但记录不存在", runId);
                    return;
                }
                DungeonResultUi.open(player, stats);
            });
            return stats;
        });
    }

    /**
     * 创建一个使用随机模版的地牢。
     * @param themeId 使用的主题 id
     * @param party 使用的队伍
     * @return 创建成功的地牢实例，主题不存在时返回 {@code null}
     */
    @Nullable
    public static DungeonWorldInstance create(String themeId, PartyData party){
        AbstractDungeonTheme dungeonTheme = themeMap.get(themeId);
        if(dungeonTheme == null){
            MSLogger.warn(party.getOwner(), "未加载的地牢主题 {}", themeId);
            return null;
        }
        return create(themeId, null, party, DungeonManager.getPartyAvailableDepth(dungeonTheme, party));
    }

    /**
     * 创建指定模版的地牢。
     * @param themeId 使用的主题 id
     * @param templateId 使用的地牢模版 id
     * @param party 使用的队伍
     * @param depth 请求的深度
     * @return 创建成功的地牢实例，配置不存在时返回 {@code null}
     */
    @Nullable
    public static DungeonWorldInstance create(String themeId, @Nullable String templateId, PartyData party,  @Nullable Integer depth){
        if(party.getPlayer().stream().anyMatch(player -> player.getPlayerState() != PlayerState.Ready)) return null;
        AbstractDungeonTheme dungeonTheme = themeMap.get(themeId);
        if(dungeonTheme == null){
            MSLogger.warn(party.getOwner(), "未加载的地牢主题 {}", themeId);
            party.forEachPlayer(player->{
                DungeonMessageConfig.instance.sendMessage("CreateFail", player, null, Map.of(
                        "templateId", "无",
                        "themeId", themeId
                ));
            });
            return null;
        }

        if(party.getSize() > dungeonTheme.getPartySize()){
            MSLogger.debug(party.getOwner(), "队伍人数超过 {},无法进入", dungeonTheme.getPartySize());
            party.forEachPlayer(player->{
                DungeonMessageConfig.instance.sendMessage("PartySizeExceeded", player, null, Map.of("sizeMax", dungeonTheme.getPartySize(), "size", party.getSize()));
            });
            return null;
        }


        int partyDepth = DungeonManager.getPartyAvailableDepth(dungeonTheme, party);

        if(depth == null){
            depth = partyDepth;
        } else if (depth > partyDepth) {
            MSLogger.debug(party.getOwner(), "队伍中有低于 {} 地牢深度的玩家,可用地牢深度 {}", depth, partyDepth);
            Integer finalDepth = depth;
            party.forEachPlayer(player->{
                DungeonMessageConfig.instance.sendMessage("DepthNotEnough", player, null, Map.of("depth", finalDepth, "partyDepth", partyDepth));
            });
            return null;
        }

        DungeonDepthInfoTemplate depthInfoTemplate = dungeonTheme.getDepthInfo(depth);

        if(templateId == null){
            templateId = depthInfoTemplate.randomTemplate();
        }
        DungeonTemplate dungeonTemplate = templateMap.get(templateId);
        if(dungeonTemplate == null){
            MSLogger.warn(party.getOwner(), "未加载的地牢模版 {}", templateId);
            party.forEachPlayer(player->{
                DungeonMessageConfig.instance.sendMessage("CreateFail", player, null, Map.of(
                        "templateId", "无",
                        "themeId", themeId
                ));
            });
            return null;
        }

        String worldConfigName = dungeonTemplate.getWorldConfigName();
        DungeonWorldInstance worldInstance = (DungeonWorldInstance) WorldManager.createWorld(worldConfigName);
        if(worldInstance == null) {
            String finalTemplateId = templateId;
            party.forEachPlayer(player->{
                DungeonMessageConfig.instance.sendMessage("CreateFail", player, null, Map.of(
                        "templateId", finalTemplateId,
                        "themeId", themeId
                ));
            });
            return null;
        }
        worldInstance.start(dungeonTheme, depthInfoTemplate, dungeonTemplate, party, depth);
        return worldInstance;
    }

    /**
     * 取得队伍能共同挑战的最高深度。
     * <p>队伍深度由所有成员的最低已解锁深度决定，未初始化主题数据的成员按主题默认深度处理。</p>
     *
     * @param dungeonTheme 地牢主题
     * @param party 正在创建地牢的队伍
     * @return 队伍共同可进入的实际深度
     */
    public static int getPartyAvailableDepth(AbstractDungeonTheme dungeonTheme, PartyData party){
        int availableDepth = dungeonTheme.getMaxDepth();
        for(RPGPlayer player : party.getPlayer()){
            DungeonThemePlayerData playerData = player.getPlayerState() == PlayerState.Ready
                    ? player.getDungeonThemeDataMap().get(dungeonTheme.getThemeId()) : null;
            int playerDepth = playerData == null ? dungeonTheme.getDefaultDepth() : playerData.getDepth();
            availableDepth = Math.min(availableDepth, playerDepth);
        }
        return availableDepth;
    }
}
