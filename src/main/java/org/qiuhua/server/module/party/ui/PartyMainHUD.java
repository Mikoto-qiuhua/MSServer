package org.qiuhua.server.module.party.ui;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.BasePacket;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.party.PartyMessageConfig;
import org.qiuhua.server.module.party.PartyVoteSession;
import org.qiuhua.server.module.party.config.PartyConfig;
import org.qiuhua.server.module.party.event.PartyPostEvent;
import org.qiuhua.server.module.party.event.PartyVoteEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class PartyMainHUD implements IConfig {

    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;

    private static final String UI_ID = "Party:HUD";



    public PartyMainHUD() {
        EventListenerRegistry.MONITOR.addListener(PartyVoteEvent.Start.class, event -> {
            sendStartVotePacket(event.getPartyData(), event.getPartyVoteSession());
        });
        EventListenerRegistry.MONITOR.addListener(PartyVoteEvent.Vote.class, event -> {
            sendUpdateVotePacket(event.getPartyData(), event.isVote(), event.getPlayer());
        });
        EventListenerRegistry.MONITOR.addListener(PartyVoteEvent.End.class, event -> {
            sendEndVotePacket(event.getPartyData(), event.getPartyVoteSession());
        });
        EventListenerRegistry.MONITOR.addListener(PartyPostEvent.Invite.class, event -> {
            sendInviteJoinPacket(event.getPartyData(), event.getPlayer());
        });
    }

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "party/hud.yml").exists())){
            FileUtils.saveResource("party/hud.yml", false);
        }
        config = FileUtils.loadFile("party/hud.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载派对主要HUD | ID: " + UI_ID);
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "party/hud.yml").exists())){
            FileUtils.saveResource("party/hud.yml", false);
        }
        config = FileUtils.loadFile("party/hud.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        registerUi();

    }


    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);
        MSLogger.info("已注册派对主要HUD | ID: " + UI_ID);

        arcartXUI.registerCallBack(CallBackType.PACKET, callData->{
            String identifier = callData.getIdentifier();
            List<String> data = callData.getData();
            Player player = callData.getPlayer();
            if(data.isEmpty()) return;
            MSLogger.debug("{} 收到包 {} | {}", UI_ID, identifier, data);
            if(player instanceof RPGPlayer rpgPlayer){
                //玩家登入且数据加载完成后才能执行
                if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;
                PartyData partyData = rpgPlayer.getPartyData();
                switch (identifier){
                    //投票
                    case "vote":
                        if(data.size() == 1){
                            if(partyData == null) return;
                            boolean vote = Boolean.parseBoolean(data.getFirst());
                            partyData.vote(rpgPlayer, vote);
                        }
                        break;
                        //拒绝加入队伍
                    case "refuse":
                        if(data.size() == 1){
                            //队长的uuid
                            UUID uuid =  UUID.fromString(data.getFirst());
                            RPGPlayer owner = (RPGPlayer) MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
                            if(owner == null || !owner.isOnline() || owner.getPartyData() == null) return;
                            PartyData ownerPartyData = owner.getPartyData();
                            ownerPartyData.refuse(rpgPlayer);
                        }
                        break;
                        //接受邀请加入
                    case "join":
                        if(data.size() == 1){
                            //队长的uuid
                            UUID uuid =  UUID.fromString(data.getFirst());
                            RPGPlayer owner = (RPGPlayer) MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
                            if(owner == null || !owner.isOnline() || owner.getPartyData() == null) return;
                            PartyData ownerPartyData = owner.getPartyData();
                            ownerPartyData.join(rpgPlayer);
                        }
                        break;
                }

            }
        });


    }


    public static void open(RPGPlayer rpgPlayer){
        arcartXUI.open(rpgPlayer, ()->{
        });
    }


    /**
     * 开始投票包
     *  Map
     *      time 投票的持续秒数
     *      message 本次投票的消息内容
     *      players 玩家的投票情况
     *          Map
     *              name 玩家名称
     *              vote 同意还是反对 只有投票了才有这个字段 否则是null
     *              uuid 玩家uuid
     * @param partyData
     * @param partyVoteSession
     */
    public static void sendStartVotePacket(PartyData partyData, PartyVoteSession partyVoteSession){
        Map<String, Object> packet = new HashMap<>();
        packet.put("time", partyVoteSession.getDurationSeconds());
        packet.put("message", partyVoteSession.getMessage());

        List<Map<String, Object>> players = new ArrayList<>();
        for(RPGPlayer player : partyData.getPlayer()){
            Map<String, Object> map = new HashMap<>();
            map.put("name", player.getUsername());
            map.put("vote", partyVoteSession.getVoteResults().get(player.getUuid()));
            map.put("uuid", player.getUuid());
            players.add(map);
        }

        packet.put("players", players);

        for(RPGPlayer player : partyData.getPlayer()){
            if(!player.isOnline()) continue;
            arcartXUI.sendPacket(player, new BasePacket(200, "StartVotePacket", packet));
        }
    }

    /**
     * 投票更新包 仅包含更新的那个玩家数据
     * Map
     *      name 玩家名称
     *      vote 同意还是反对 只有投票了才有这个字段 否则是null
     *      uuid 玩家uuid
     * @param partyData
     * @param vote
     * @param votePlayer
     */
    public static void sendUpdateVotePacket(PartyData partyData, boolean vote, RPGPlayer votePlayer){
        Map<String, Object> packet = new HashMap<>();
        packet.put("name", votePlayer.getUsername());
        packet.put("uuid", votePlayer.getUuid());
        packet.put("vote", vote);
        for(RPGPlayer player : partyData.getPlayer()){
            if(!player.isOnline()) continue;
            arcartXUI.sendPacket(player, new BasePacket(200, "UpdateVotePacket", packet));
        }
    }

    /**
     * 投票结束包
     * Map
     *      result 投票的结果
     * @param partyData
     * @param partyVoteSession
     */
    public static void sendEndVotePacket(PartyData partyData, PartyVoteSession partyVoteSession){
        Map<String, Object> packet = new HashMap<>();
        packet.put("result", partyVoteSession.getResult());
        for(RPGPlayer player : partyData.getPlayer()){
            if(!player.isOnline()) continue;
            arcartXUI.sendPacket(player, new BasePacket(200, "EndVotePacket", packet));
        }
    }


    /**
     * 发送邀请玩家加入的数据包
     *  Map
     *      time 邀请持续秒数
     *      message 本次邀请的消息
     *      owner 队长信息
     *          name 名称
     *          uuid uuid
     * @param partyData
     * @param targetPlayer
     */
    public static void sendInviteJoinPacket(PartyData partyData, RPGPlayer targetPlayer){
        Map<String, Object> packet = new HashMap<>();
        RPGPlayer owner = partyData.getOwner();

        String message = PartyMessageConfig.instance.getMessage("InviteTip", targetPlayer, owner, Map.of("size", partyData.getSize(), "sizeMax", PartyConfig.size));

        packet.put("message", message);
        packet.put("time", PartyConfig.inviteTime);
        Map<String,Object> ownerPacker = new HashMap<>();
        ownerPacker.put("uuid", owner.getUuid());
        ownerPacker.put("name", owner.getUsername());
        packet.put("owner", ownerPacker);
        arcartXUI.sendPacket(targetPlayer, new BasePacket(200, "InviteJoinPacket", packet));
    }


}

