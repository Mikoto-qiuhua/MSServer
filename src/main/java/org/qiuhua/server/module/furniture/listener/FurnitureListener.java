package org.qiuhua.server.module.furniture.listener;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.entity.EntityAttackEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.module.furniture.FurnitureComponent;
import org.qiuhua.server.module.furniture.FurnitureManager;
import org.qiuhua.server.module.furniture.entity.FurnitureModelEntity;
import org.qiuhua.server.module.furniture.event.FurnitureEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;

import java.util.Map;

public class FurnitureListener extends AbstractListener {


    /**
     * 玩家交互一个方块时，检查手持物并生成对应的模型
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onPlayerBlockInteractEvent(PlayerBlockInteractEvent event){
        //只有主手交互 也就是尝试右键时才执行
        if(event.getHand() != PlayerHand.MAIN) return;

        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;

        //获取当前主手的物品
        ItemStack itemStack = rpgPlayer.getItemInMainHand();

        //检查是否是家具物品
        FurnitureComponent furniture = FurnitureManager.getFurniture(itemStack);
        if(furniture == null) return;

        //根据交互的位置和面、朝向玩家、俯仰角为0
        Pos placePos = event.getBlockPosition().relative(event.getBlockFace()).asPos().withLookAt(rpgPlayer.getPosition()).withPitch(0);

        //触发事件
        FurnitureEvent.Place furnitureEvent = new FurnitureEvent.Place(rpgPlayer, furniture, event.getInstance(), placePos);
        MinecraftServer.getGlobalEventHandler().call(furnitureEvent);
        if(furnitureEvent.isCancelled()) return;

        //取消相关事件并扣除物品
        event.setCancelled(true);
        event.setBlockingItemUse(true);
        if(rpgPlayer.getGameMode() != GameMode.CREATIVE) {
            rpgPlayer.setItemInMainHand(itemStack.consume(1));
        }
        //尝试放置物品
        FurnitureManager.spawnFurniture(furnitureEvent.getFurniture(), event.getInstance(), placePos);
    }

    /**
     * 当玩家尝试交互实体时，检查玩家是否满足交互间隔
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onPlayerEntityInteractEvent(PlayerEntityInteractEvent event){
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;

        //不是左手交互就取消
        if(event.getHand() != PlayerHand.MAIN) return;

        //拿到实际的家具模型实体
        FurnitureModelEntity furnitureModelEntity = FurnitureManager.getFurnitureModelEntity(event.getTarget());
        if(furnitureModelEntity == null) return;

        //检查是否满足交互cd
        if(!furnitureModelEntity.isInteract(rpgPlayer)) return;

        //触发事件
        FurnitureEvent.Interact furnitureEvent = new FurnitureEvent.Interact(rpgPlayer, furnitureModelEntity, furnitureModelEntity.getInstance(), furnitureModelEntity.getPosition());
        MinecraftServer.getGlobalEventHandler().call(furnitureEvent);
        if(furnitureEvent.isCancelled()) return;

        FurnitureComponent furniture = furnitureModelEntity.getFurniture();
        //触发交互动作
        furnitureModelEntity.setInteractCd(rpgPlayer, furniture.getInteractInterval());
        String action = furniture.getActions().get("interact");
        JavaScript.executeInline(action, Map.of("player", rpgPlayer, "entity", furnitureModelEntity), value -> null);
        MSLogger.debug(rpgPlayer, "交互了家具 {}", furniture.getId());

    }


    /**
     * 攻击实体触发，连续攻击则移除实体
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onEntityAttackEvent(EntityAttackEvent event){
        if(event.getEntity() instanceof RPGPlayer rpgPlayer){
            //玩家登入且数据加载完成后才能执行
            if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;
            //拿到实际的家具模型实体
            FurnitureModelEntity furnitureModelEntity = FurnitureManager.getFurnitureModelEntity(event.getTarget());
            if(furnitureModelEntity == null) return;

            long nowTime = TimeUtils.systemTimestamp();
            //检查两次攻击的时间是否未超时，超时则结束
            FurnitureComponent furniture = furnitureModelEntity.getFurniture();
            if(furnitureModelEntity.getLastTimeHit() != 0 && (nowTime - furnitureModelEntity.getLastTimeHit()) > furniture.getHitInterval()){
                furnitureModelEntity.setHitTimes(0);
                furnitureModelEntity.setLastTimeHit(0);
                return;
            }

            //短时间内累计攻击指定次数则触发破坏
            //这里要减少一次次数检查，因为如果你是3次攻击破坏 那第2次攻击时会运行到这里之后才增加一次。增加次数是在这之后的
            if(furnitureModelEntity.getHitTimes() >= furniture.getHitTimes() - 1){
                //触发事件
                FurnitureEvent.Break furnitureEvent = new FurnitureEvent.Break(rpgPlayer, furnitureModelEntity, furnitureModelEntity.getInstance(), furnitureModelEntity.getPosition());
                MinecraftServer.getGlobalEventHandler().call(furnitureEvent);
                if(furnitureEvent.isCancelled()) return;

                furnitureModelEntity.setLastTimeHit(nowTime);
                furnitureModelEntity.setHitTimes(furnitureModelEntity.getHitTimes() + 1);

                String action = furniture.getActions().get("break");
                JavaScript.executeInline(action, Map.of("player", rpgPlayer, "entity", furnitureModelEntity), value -> null);

                furnitureModelEntity.remove();

                MSLogger.debug(rpgPlayer, "破坏了家具 {}", furniture.getId());
            }else {
                //触发事件
                FurnitureEvent.Hit furnitureEvent = new FurnitureEvent.Hit(rpgPlayer, furnitureModelEntity, furnitureModelEntity.getInstance(), furnitureModelEntity.getPosition());
                MinecraftServer.getGlobalEventHandler().call(furnitureEvent);
                if(furnitureEvent.isCancelled()) return;

                furnitureModelEntity.setLastTimeHit(nowTime);
                furnitureModelEntity.setHitTimes(furnitureModelEntity.getHitTimes() + 1);

                String action = furniture.getActions().get("hit");
                JavaScript.executeInline(action, Map.of("player", rpgPlayer, "entity", furnitureModelEntity), value -> null);

                MSLogger.debug(rpgPlayer, "攻击了家具 {}", furniture.getId());
            }
        }
    }




}
