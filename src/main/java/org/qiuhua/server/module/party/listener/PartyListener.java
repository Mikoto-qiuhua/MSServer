package org.qiuhua.server.module.party.listener;

import net.minestom.server.event.player.PlayerDisconnectEvent;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.module.database.event.DataLoadCompleteEvent;
import org.qiuhua.server.module.dungeon.DungeonState;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.party.event.PartyPreEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PartyListener extends AbstractListener {

    /**
     * 玩家临时的派对缓存
     * key是玩家的uuid
     * 玩家离线时有派对才缓存
     */
    private static final ConcurrentHashMap<UUID, PartyData> playerPartyCache = new ConcurrentHashMap<>();

    /**
     * 派对解散 清理全部玩家的记录
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onPartyPostEventDisband(PartyPreEvent.Disband event){
        PartyData partyData = event.getPartyData();
        partyData.getPlayer().forEach(rpgPlayer -> {
            playerPartyCache.remove(rpgPlayer.getUuid());
            MSLogger.debug(rpgPlayer,"清理记录的派对");
        });
    }

    /**
     * 玩家离开服务器
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onPlayerDisconnectEvent(PlayerDisconnectEvent event){
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        if(rpgPlayer.getPartyData() != null){
            playerPartyCache.put(rpgPlayer.getUuid(), rpgPlayer.getPartyData());
            MSLogger.debug(rpgPlayer,"记录当前 {} 的派对", rpgPlayer.getPartyData().getOwner().getUsername());
        }
    }

    /**
     * 玩家数据加载完成
     * 尝试恢复之前的队伍数据
     * @param event
     */
    @EventListener(priority = EventPriority.HIGHEST)
    private void onDataLoadCompleteEvent(DataLoadCompleteEvent event){
        RPGPlayer rpgPlayer = event.getPlayer();
        UUID uuid = rpgPlayer.getUuid();
        if(playerPartyCache.containsKey(uuid)){
            PartyData partyData = playerPartyCache.get(uuid);
            //如果自己是队长 则更换队长
            if(partyData.getOwner().getUuid().equals(uuid)){
                partyData.setOwner(rpgPlayer);
            }else {
                //替换符合的对象
                partyData.getMemberList().replaceAll(entry -> entry.getUuid().equals(uuid) ? rpgPlayer : entry);
            }
            rpgPlayer.setPartyData(partyData);
            playerPartyCache.remove(uuid);
            MSLogger.debug(rpgPlayer ,"重新加入 {} 的派对", partyData.getOwner().getUsername());
            DungeonWorldInstance dungeonWorldInstance = partyData.getDungeonWorldInstance();
            //检查地牢是否还处于开启状态 并且是运行状态 才可重新加入
            if(dungeonWorldInstance != null && dungeonWorldInstance.getDungeonState() == DungeonState.RUNNING){
                dungeonWorldInstance.tp(rpgPlayer);
                MSLogger.debug(rpgPlayer ,"重新加入正在运行中的地牢 {}", dungeonWorldInstance.getDimensionName());
            }
        }
    }




}