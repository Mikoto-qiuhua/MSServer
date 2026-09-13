package org.qiuhua.server.entity.listener;

import net.minestom.server.event.item.PickupItemEvent;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.entity.DropItemEntity;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

public class DropItemListener extends AbstractListener {

    /**
     * 掉落物拾取管理
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    private void onPickupItemEvent(PickupItemEvent event){
        if(event.isCancelled()) return;
        if(event.getItemEntity() instanceof DropItemEntity dropItemEntity && event.getEntity() instanceof RPGPlayer rpgPlayer){
            switch (dropItemEntity.getLootReward().getLootType()){
                case ITEM -> rpgPlayer.getInventory().addItemStack(event.getItemStack());
            }
            MSLogger.debug(rpgPlayer,"拾取一个物品 {}", this);
        }
    }





}
