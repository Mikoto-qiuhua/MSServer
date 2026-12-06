package org.qiuhua.server.module.dungeon.ui;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.instance.EntityTracker;
import net.minestom.server.instance.Instance;
import org.jspecify.annotations.Nullable;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.BasePacket;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.base.dungeon.AbstractDungeonTheme;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.module.database.event.DataLoadCompleteEvent;
import org.qiuhua.server.module.dungeon.DungeonManager;
import org.qiuhua.server.module.dungeon.config.DungeonConfig;
import org.qiuhua.server.module.dungeon.config.DungeonMessageConfig;
import org.qiuhua.server.module.dungeon.theme.DungeonDepthInfoTemplate;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.party.config.PartyConfig;
import org.qiuhua.server.module.party.event.PartyPostEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.StringUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class DungeonMainUi implements IConfig {


    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;

    private static final String UI_ID = "Dungeon:Main";



    public DungeonMainUi() {
        //派对解散事件用于清理缓存
        EventListenerRegistry.MONITOR.addListener(PartyPostEvent.Disband.class, event -> {
            PartyData partyData = event.getPartyData();
            UIDataCache uiDataCache = getViewUiData(partyData);
            if(uiDataCache == null) return;
            uiDataCache.forEachPlayer(DungeonMainUi::sendPartyInfoPacket);
            viewUiDataMap.remove(partyData);
        });
        //玩家加入派对的事件 要给派对内打开了界面的玩家更新界面
        EventListenerRegistry.MONITOR.addListener(PartyPostEvent.Join.class, event -> {
            UIDataCache uiDataCache = getViewUiData(event.getPartyData());
            if(uiDataCache == null) return;
            uiDataCache.forEachPlayer(rpgPlayer -> {
                sendPartyInfoPacket(rpgPlayer);
                sendDungeonInfoPacket(rpgPlayer, PacketType.all);
            });
        });
        //玩家离开派对事件 要给派对内打开了界面的玩家更新界面
        EventListenerRegistry.MONITOR.addListener(PartyPostEvent.Leave.class,event -> {
            UIDataCache uiDataCache = getViewUiData(event.getPartyData());
            if(uiDataCache == null) return;
            uiDataCache.forEachPlayer(rpgPlayer -> {
                sendPartyInfoPacket(rpgPlayer);
                sendDungeonInfoPacket(rpgPlayer, PacketType.all);
            });
            uiDataCache.removeViewPlayer(event.getPlayer());
        });
        //玩家离开服务器 要给派对内打开了界面的玩家更新界面
        EventListenerRegistry.MONITOR.addListener(PlayerDisconnectEvent.class, event -> {
            RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
            PartyData partyData = rpgPlayer.getPartyData();
            if(partyData == null) return;
            UIDataCache uiDataCache = getViewUiData(partyData);
            if(uiDataCache == null) return;
            uiDataCache.removeViewPlayer(rpgPlayer);
            uiDataCache.forEachPlayer(DungeonMainUi::sendPartyInfoPacket);
        });
        //玩家数据加载完成后，为派对内打开了界面的玩家更新界面。
        EventListenerRegistry.MONITOR.addListener(DataLoadCompleteEvent.class, event -> {
            RPGPlayer rpgPlayer = event.getPlayer();
            PartyData partyData = rpgPlayer.getPartyData();
            if(partyData == null) return;
            UIDataCache uiDataCache = getViewUiData(partyData);
            if(uiDataCache == null) return;
            uiDataCache.forEachPlayer(DungeonMainUi::sendPartyInfoPacket);
        });
    }


    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "dungeon/ui/main.yml").exists())){
            FileUtils.saveResource("dungeon/ui/main.yml", false);
        }
        config = FileUtils.loadFile("dungeon/ui/main.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载地牢主要界面UI | ID: " + UI_ID);
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "dungeon/ui/main.yml").exists())){
            FileUtils.saveResource("dungeon/ui/main.yml", false);
        }
        config = FileUtils.loadFile("dungeon/ui/main.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        registerUi();


    }

    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);

        arcartXUI.registerCallBack(CallBackType.CLOSE, callData -> {
            if(callData.getPlayer() instanceof RPGPlayer rpgPlayer){
                //玩家没登入前不能执行
                if(!rpgPlayer.getLoginData().isLoginSuccessful()) return;

                //玩家关闭界面时将他移除可视列表
                UIDataCache uiDataCache = getViewUiData(rpgPlayer);
                if(uiDataCache != null){
                    uiDataCache.removeViewPlayer(rpgPlayer);
                }
            }
        });

        arcartXUI.registerCallBack(CallBackType.PACKET, callData->{
            String identifier = callData.getIdentifier();
            List<String> data = callData.getData();
            Player player = callData.getPlayer();
            if(data.isEmpty()) return;
            MSLogger.debug("{} 收到包 {} | {}", UI_ID, identifier, data);
            if(player instanceof RPGPlayer rpgPlayer){
                //玩家登入且数据加载完成后才能执行
                if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;

                if(identifier.equals("createParty")){
                    //如果玩家有派对就结束
                    if(rpgPlayer.getPartyData() != null) return;
                    PartyData partyData = new PartyData(rpgPlayer);
                    rpgPlayer.setPartyData(partyData);

                    //获取ui数据缓存
                    UIDataCache uiDataCache = getViewUiData(partyData);
                    uiDataCache.addViewPlayer(rpgPlayer);

                    //发送派对信息
                    sendPartyInfoPacket(rpgPlayer);
                    sendDungeonInfoPacket(rpgPlayer, PacketType.all);
                    return;
                }

                PartyData partyData = rpgPlayer.getPartyData();
                if(partyData == null) return;

                UIDataCache uiDataCache = getViewUiData(partyData);

                switch (identifier){
                    case "inviteJoin":
                        if(data.size() == 1 && partyData.getOwner() == rpgPlayer){
                            UUID uuid = UUID.fromString(data.getFirst());
                            Player p = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
                            if(p instanceof RPGPlayer rpgPlayer1){
                                partyData.inviteJoin(rpgPlayer1);
                            }
                        }
                        break;
                    case "refreshPlayerList":
                        if(partyData.getOwner() == rpgPlayer){
                            sendNearbyPlayersPacket(rpgPlayer);
                        }
                        break;
                    case "leave":
                        partyData.leave(rpgPlayer);
                        break;
                    case "disband":
                        if(partyData.getOwner() == rpgPlayer){
                            partyData.disband();
                        }
                        break;
                    case "kick":
                        if(data.size() == 1 && partyData.getOwner() == rpgPlayer){
                            String value = data.getFirst();
                            if(value == null) return;
                            UUID uuid = UUID.fromString(value);
                            partyData.leave(uuid);
                        }
                        break;
                    case "create":
                        if(uiDataCache != null && partyData.getOwner() == rpgPlayer){
                            String themeId = uiDataCache.themeId;
                            Integer depth = uiDataCache.depth;
                            if(themeId == null || depth == null) return;
                            if(partyData.getPlayer().stream().anyMatch(p -> p.isOnline() && !p.isDataLoadingComplete())) return;
                            //关掉玩家现在的全部界面
                            partyData.getPlayer().forEach(p -> {
                                ArcartXUI a = p.getArcartXUI();
                                if(a != null){
                                    a.close(p);
                                }
                            });

                            String createDungeonMessage = DungeonMessageConfig.instance.getMessage("CreateDungeon", null, rpgPlayer, Map.of(
                                    "depth", depth,
                                    "themeId", themeId
                            ));


                            partyData.startVote(rpgPlayer, DungeonConfig.vote_time, DungeonConfig.vote_cd, List.of(createDungeonMessage == null ? "" : createDungeonMessage), (callbackData)->{
                                //全部同意了才开始
                                if(callbackData.isAgreed()){
                                    //检查玩家是否都在线
                                    for(RPGPlayer p : callbackData.getParty().getPlayer()){
                                        if(!p.isOnline() || !p.getLoginData().isLoginSuccessful()){
                                            partyData.forEachPlayer(player1 -> {
                                                DungeonMessageConfig.instance.sendMessage("MemberOffline", player1, p);
                                            });
                                            return;
                                        }
                                    }
                                    DungeonManager.create(themeId, null, partyData, depth);
                                };
                            });
                            break;
                        }
                        break;
                    case "switchDepth":
                        Integer depth = StringUtils.stringToInt(data.getFirst());
                        if(uiDataCache != null && depth != null && partyData.getOwner() == rpgPlayer){
                            uiDataCache.depth = depth;
                            uiDataCache.forEachPlayer(rpgPlayer1 -> {
                                sendDungeonInfoPacket(rpgPlayer1, PacketType.depth);
                            });
                        }
                        break;
                    case "prevPage":
                        if(partyData.getOwner() == rpgPlayer){
                            prevPageDepth(rpgPlayer);
                        }

                        break;
                    case "nextPage":
                        if(partyData.getOwner() == rpgPlayer){
                            nextPageDepth(rpgPlayer);
                        }
                        break;
                }
            }
        });
        MSLogger.info("已注册地牢主要界面UI | ID: " + UI_ID);
    }

    /**
     * 打开指定的地牢主要界面
     * @param rpgPlayer
     */
    public static void open(RPGPlayer rpgPlayer){
        if(!rpgPlayer.isDataLoadingComplete()) return;
        arcartXUI.open(rpgPlayer, ()->{
            sendPartyInfoPacket(rpgPlayer);
            UIDataCache uiDataCache = getViewUiData(rpgPlayer);
            if(uiDataCache == null) return;
            uiDataCache.addViewPlayer(rpgPlayer);
            sendDungeonInfoPacket(rpgPlayer, PacketType.all);
        });
    }

    /**
     * 关闭界面
     * @param rpgPlayer
     */
    public static void close(RPGPlayer rpgPlayer){
        arcartXUI.close(rpgPlayer);
    }


    /**
     * 发送附近玩家数据包
     * List
     *      Map
     *          name 玩家名称
     *          uuid 玩家uuid
     * @param rpgPlayer
     */
    public static void sendNearbyPlayersPacket(RPGPlayer rpgPlayer){
        PartyData partyData = rpgPlayer.getPartyData();
        if(partyData == null) return;
        List<Object> packet = new ArrayList<>();
        Pos pos = rpgPlayer.getPosition();
        Instance instance = rpgPlayer.getInstance();
        if(instance == null) return;
        List<RPGPlayer> a = partyData.getPlayer();
        instance.getEntityTracker().nearbyEntities(pos, PartyConfig.inviteNearbyScanRadius, EntityTracker.Target.PLAYERS, player -> {
            if(a.contains(player)) return;
            Map<String, Object> map = new HashMap<>();
            map.put("name", player.getUsername());
            map.put("uuid", player.getUuid());
            packet.add(map);
        });
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "NearbyPlayersPacket", packet));
    }

    /**
     * 发送玩家当前的派对信息
     * 这个包有两种逻辑 一种是当玩家没有派对时 另外一种是当玩家有派对时
     * Map
     *      party 是否有派对
     *
     *      无派对的情况 发送好友的派对列表
     *
     *      有派对的情况
     *      party_size 派对的大小
     *      party_size_max 派对的最大人数
     *      isPartyOwner 是否是派对主人
     *      players 派对玩家列表 第一个为派对主人
     *          Map 单个玩家信息
     *              uuid 玩家的uuid
     *              name 玩家的名称
     *              isOnline 是否在线
     * @param rpgPlayer
     */
    public static void sendPartyInfoPacket(RPGPlayer rpgPlayer){
        Map<String, Object> packet = new HashMap<>();
        PartyData partyData = rpgPlayer.getPartyData();
        if(partyData == null){
            packet.put("party", false);
        }else {
            packet.put("party", true);
            packet.put("party_size", partyData.getSize());
            packet.put("party_size_max", PartyConfig.size);
            packet.put("isPartyOwner", partyData.getOwner() == rpgPlayer);
            List<Map<String, Object>> players = new ArrayList<>();

            partyData.getPlayer().forEach(key -> {
                Map<String, Object> map = new HashMap<>();
                map.put("uuid", key.getUuid());
                map.put("name", key.getUsername());
                map.put("isOnline", key.isOnline());
                players.add(map);
            });

            packet.put("players", players);
        }
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "PartyInfoPacket", packet));
    }

    /**
     * 发送当前的地牢信息给玩家
     * Map
     *      packetType 刷新的数据包类型
     *      packet 自定义包
     *      isPartyOwner 是否是派对主人
     *      completionDepth 当前队伍通关的深度
     *      nowDepth 当前查看的深度
     *      maxDepth 最大深度
     *      depthList 深度列表 参考getDepthList方法
     *      description 当前深度的描述信息
     *      displayRewards 当前深度的展示物品json
     * @param rpgPlayer
     */
    public static void sendDungeonInfoPacket(RPGPlayer rpgPlayer, PacketType packetType){
        UIDataCache uiDataCache = getViewUiData(rpgPlayer);
        if(uiDataCache == null) return;
        PartyData partyData = uiDataCache.partyData;
        AbstractDungeonTheme dungeonTheme = uiDataCache.getDungeonTheme();
        if(dungeonTheme == null) return;
        //获取当前派对的最低深度
        int depth = DungeonManager.getPartyAvailableDepth(dungeonTheme, partyData);
        DungeonDepthInfoTemplate dungeonDepthInfoTemplate = dungeonTheme.getDepthInfo(uiDataCache.depth);
        Map<String, Object> packet = new HashMap<>();
        List<Map<String, Object>> depthList = new ArrayList<>();
        packet.put("packetType", packetType);
        packet.put("nowDepth", uiDataCache.depth);
        switch(packetType){
            case depth:
                packet.put("packet", dungeonDepthInfoTemplate.getCustomPacket());
                packet.put("description", dungeonDepthInfoTemplate.getDescription());
                packet.put("displayRewards", dungeonDepthInfoTemplate.getDisplayRewards());
                depthList.addAll(getDepthList(dungeonTheme, uiDataCache));
                packet.put("depthList", depthList);
                break;
            case page:
                depthList.addAll(getDepthList(dungeonTheme, uiDataCache));
                packet.put("depthList", depthList);
                break;
            case all:
                packet.put("packet", dungeonDepthInfoTemplate.getCustomPacket());
                packet.put("description", dungeonDepthInfoTemplate.getDescription());
                packet.put("displayRewards", dungeonDepthInfoTemplate.getDisplayRewards());
                packet.put("completionDepth", depth);
                packet.put("maxDepth", dungeonTheme.getMaxDepth());
                depthList.addAll(getDepthList(dungeonTheme, uiDataCache));
                packet.put("depthList", depthList);
                break;
        }
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "DungeonInfoPacket", packet));
    }



    /**
     * 获取深度信息列表
     *      Map
     *          depth 深度
     *          completion 是否通关了
     *
     * @param dungeonTheme
     * @param uiDataCache
     * @return
     */
    private static List<Map<String, Object>> getDepthList(AbstractDungeonTheme dungeonTheme, UIDataCache uiDataCache) {
        List<Map<String, Object>> depths = new ArrayList<>();

        int pageSize = DungeonConfig.ui_displayDepth;
        int page = uiDataCache.page;
        if (page <= 0) page = 1;

        int startDepth = (page - 1) * pageSize + 1;          //起始深度从1开始
        int endDepth = Math.min(startDepth + pageSize - 1, dungeonTheme.getMaxDepth());

        RPGPlayer owner = uiDataCache.partyData.getOwner();
        if (owner == null) return depths;

        //这里获取队伍最低的深度
        int completionDepth = DungeonManager.getPartyAvailableDepth(dungeonTheme, uiDataCache.partyData);

        for (int depth = startDepth; depth <= endDepth; depth++) {
            Map<String, Object> map = new HashMap<>();
            map.put("depth", depth);
            map.put("completion", depth < completionDepth);
            depths.add(map);
        }
        return depths;
    }


    /**
     * 翻到下一页深度
     * @param rpgPlayer
     */
    public static void nextPageDepth(RPGPlayer rpgPlayer){
        UIDataCache uiDataCache = getViewUiData(rpgPlayer);
        if(uiDataCache == null || uiDataCache.getDungeonTheme() == null) return;
        AbstractDungeonTheme dungeonTheme = uiDataCache.getDungeonTheme();
        int size = dungeonTheme.getMaxDepth();
        int totalPages = (int) Math.ceil((double) size / 6);
        if(uiDataCache.page < totalPages){
            uiDataCache.page++;
            uiDataCache.forEachPlayer(rpgPlayer1 -> {
                sendDungeonInfoPacket(rpgPlayer1, PacketType.page);
            });
        }
    }

    /**
     * 玩家当前查看的界面翻到上一页
     * @param rpgPlayer
     */
    public static void prevPageDepth(RPGPlayer rpgPlayer){
        UIDataCache uiDataCache = getViewUiData(rpgPlayer);
        if(uiDataCache == null || uiDataCache.getDungeonTheme() == null) return;
        if(uiDataCache.page != 1){
            uiDataCache.page--;
            uiDataCache.forEachPlayer(rpgPlayer1 -> {
                sendDungeonInfoPacket(rpgPlayer1, PacketType.page);
            });
        }
    }


    /**
     * 地牢信息刷新的数据包类型
     */
    private enum PacketType {
        //刷新全部
        all,
        //刷新页
        page,
        //刷新深度信息
        depth
    }

    /**
     * 获取查看的界面数据
     * @param partyData
     * @return
     */
    private static UIDataCache getViewUiData(PartyData partyData){
        return viewUiDataMap.computeIfAbsent(partyData, k -> new UIDataCache(partyData));
    }

    /**
     * 获取查看的界面数据
     * @param rpgPlayer
     * @return
     */
    @Nullable
    private static UIDataCache getViewUiData(RPGPlayer rpgPlayer){
        PartyData partyData = rpgPlayer.getPartyData();
        if(partyData == null) return null;
        return viewUiDataMap.computeIfAbsent(partyData, k -> new UIDataCache(partyData));
    }

    /**
     * 派对对应的ui数据缓存
     */
    private final static ConcurrentHashMap<PartyData, UIDataCache> viewUiDataMap = new ConcurrentHashMap<>();

    /**
     * ui数据缓存的临时对象
     */
    private static class UIDataCache {

        private final PartyData partyData;

        /**
         * 当前派对中查看界面的玩家列表
         */
        private final CopyOnWriteArrayList<RPGPlayer> players = new CopyOnWriteArrayList<>();

        /**
         * 当前查看的地牢主题
         */
        @Nullable @Setter
        private String themeId = null;


        /**
         * 当前查看的深度
         */
        @Nullable @Setter @Getter
        private Integer depth = null;

        /**
         * 当前查看的深度列表页码
         */
        private Integer page = 1;

        public UIDataCache(PartyData partyData){
            this.partyData = partyData;
            AbstractDungeonTheme dungeonTheme = DungeonManager.themeMap.values().iterator().next();
            if(dungeonTheme != null){
                this.themeId = dungeonTheme.getThemeId();
                this.depth = dungeonTheme.getDefaultDepth();
            }
        }

        public AbstractDungeonTheme getDungeonTheme(){
            return DungeonManager.themeMap.get(themeId);
        }

        public void addViewPlayer(RPGPlayer rpgPlayer){
            PartyData partyData = rpgPlayer.getPartyData();
            if(partyData == null || partyData != this.partyData || players.contains(rpgPlayer)) return;
            players.add(rpgPlayer);
            MSLogger.debug(rpgPlayer, "开始观察地牢信息界面");
        }

        public void removeViewPlayer(RPGPlayer rpgPlayer){
            if(!players.contains(rpgPlayer)) return;
            players.remove(rpgPlayer);
            MSLogger.debug(rpgPlayer, "结束观察地牢信息界面");
        }


        public void forEachPlayer(Consumer<RPGPlayer> action) {
            for(RPGPlayer player : players) {
                action.accept(player);
                MSLogger.debug(player, "已更新地牢信息界面");
            }
        }

    }

}
