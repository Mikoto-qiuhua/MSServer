package org.qiuhua.server.module.monster.listener;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.module.monster.entity.NPCEntity;
import org.qiuhua.server.module.monster.event.NPCInteractEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

public class NPCListener extends AbstractListener {

    /**
     * 玩家交互了NPC实体事件
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    private void onPlayerEntityInteractEvent(PlayerEntityInteractEvent event){
        //不是主手交互就取消
        if(event.getHand() != PlayerHand.MAIN) return;
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;
        if(event.getTarget() instanceof NPCEntity npcEntity){
            NPCInteractEvent npcInteractEvent = new NPCInteractEvent(rpgPlayer, npcEntity);
            MinecraftServer.getGlobalEventHandler().call(npcInteractEvent);
            if(npcInteractEvent.isCancelled()) return;
            npcEntity.getSettings().runInteractionAction(rpgPlayer, npcEntity);
            MSLogger.debug(rpgPlayer,"交互了 {}", npcEntity.getMonsterId());
        }
    }


}
