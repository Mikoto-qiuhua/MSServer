package org.qiuhua.server.module.dungeon;

import lombok.Getter;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.base.loot.loots.ItemLoot;
import org.qiuhua.server.module.dungeon.data.DungeonThemePlayerData;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;

import java.util.*;

public class DungeonSettlement {

    /**
     * 地牢的结果
     */
    @Getter
    private final DungeonResult dungeonResult;


    /**
     * 战利品结果
     */
    @Getter
    private final Map<UUID, List<ILootResult>> lootResultMap = new HashMap<>();

    public DungeonSettlement(DungeonWorldInstance dungeonWorldInstance, DungeonResult dungeonResult){
        this.dungeonResult = dungeonResult;
        DungeonStats dungeonStats = dungeonWorldInstance.getDungeonStats();
        //设置结束时间
        dungeonStats.setFinishTime(System.currentTimeMillis());
        dungeonStats.setDungeonResult(dungeonResult);
        dungeonStats.setCaptainId(dungeonWorldInstance.getPartyData().getOwner().getUuid());

        dungeonWorldInstance.getPartyData().getPlayer().forEach(rpgPlayer -> {
            DungeonStats.PlayerStats playerStats = new DungeonStats.PlayerStats(rpgPlayer.getUsername(), rpgPlayer.isOnline());
            dungeonStats.addParticipatingPlayer(rpgPlayer.getUuid(), playerStats);
        });

        //只有成功通关地牢才处理奖励
        if(dungeonResult == DungeonResult.SUCCESS){
            dungeonWorldInstance.getPartyData().getPlayer().forEach(rpgPlayer -> {
                List<ILootResult> results = new ArrayList<>();
                //这里给在线玩家 生成奖励
                if(rpgPlayer.isOnline()){
                    Map<String, Object> variables = new HashMap<>();
                    variables.put("dungeon", dungeonWorldInstance);
                    Map<String, Object> data = new HashMap<>(variables);
                    results.addAll(dungeonWorldInstance.getDungeonInfo().getCompletionReward(rpgPlayer, variables, data));
                }
                lootResultMap.put(rpgPlayer.getUuid(), results);
            });
        }
    }



}
