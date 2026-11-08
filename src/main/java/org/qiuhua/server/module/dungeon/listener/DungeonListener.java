package org.qiuhua.server.module.dungeon.listener;

import net.minestom.server.event.item.PickupItemEvent;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.module.combat.CombatData;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.dungeon.DungeonStats;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.event.PlayerAddExpEvent;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;

import java.util.List;

public class DungeonListener extends AbstractListener {

    /**
     * 记录地牢内玩家造成和承受的最终伤害。
     */
    @EventListener(priority = EventPriority.MONITOR)
    private void onCombatDamageCalculateEnd(CombatDamageCalculateEvent.End event){
        if(event.isCancelled()) return;
        CombatData combatData = event.getCombatData();
        long damage = Math.round(event.getDamage());
        if(damage <= 0) return;

        if(combatData.getAttacker() instanceof RPGPlayer attacker
                && combatData.getDefender() != null
                && combatData.getDefender().getInstance() instanceof DungeonWorldInstance dungeonInstance
                && attacker.getInstance() == dungeonInstance){
            DungeonStats dungeonStats = dungeonInstance.getDungeonStats();
            dungeonStats.addDamageDealt(attacker, damage);
        }

        if(event.getEntity() instanceof RPGPlayer defender
                && defender.getInstance() instanceof DungeonWorldInstance dungeonInstance){
            dungeonInstance.getDungeonStats().addDamageTaken(defender, damage);
        }
    }

    /**
     * 记录地牢内玩家实际申请增加的经验值。
     */
    @EventListener(priority = EventPriority.MONITOR)
    private void onPlayerAddExp(PlayerAddExpEvent event){
        if(event.isCancelled() || event.getExp() == null || event.getExp() <= 0) return;
        RPGPlayer player = event.getPlayer();
        if(player.getInstance() instanceof DungeonWorldInstance dungeonInstance){
            dungeonInstance.getDungeonStats().addExp(player, event.getExp());
        }
    }

    /**
     * 记录地牢内玩家成功拾取的物品。
     */
    @EventListener(priority = EventPriority.MONITOR)
    private void onPickupItem(PickupItemEvent event){
        if(event.isCancelled() || !(event.getLivingEntity() instanceof RPGPlayer player)) return;
        if(player.getInstance() instanceof DungeonWorldInstance dungeonInstance){
            dungeonInstance.getDungeonStats().addPlayerItemStats(player.getUuid(), List.of(event.getItemStack()));
        }
    }
}
