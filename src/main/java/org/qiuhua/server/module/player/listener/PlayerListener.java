package org.qiuhua.server.module.player.listener;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.entity.GameMode;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.item.ItemDropEvent;
import net.minestom.server.event.player.*;
import net.minestom.server.network.packet.client.play.ClientPlayerPositionAndRotationPacket;
import net.minestom.server.network.packet.client.play.ClientPlayerPositionPacket;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.arcartx.core.config.camera.CameraSetting;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.event.client.*;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.module.database.event.DataLoadCompleteEvent;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.login.event.LoginSuccessfulEvent;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.config.PlayerConfig;
import org.qiuhua.server.module.player.event.PlayerJumpEvent;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.module.skill.event.CastSkillEvent;
import java.util.Set;

public class PlayerListener extends AbstractListener {

    /** 会话结束时取消待执行的资产事务。 */
    @EventListener(priority = EventPriority.LOWEST)
    public void onPlayerDisconnectEvent(PlayerDisconnectEvent event) {
        if (event.getPlayer() instanceof RPGPlayer rpgPlayer) {
            rpgPlayer.getAssetTransactionQueue().cancelOnDisconnect();
        }
    }

    /**
     * 在客户端加载结束后 给玩家添加模型
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onClientInitializedEndEvent(ClientInitializedEvent.End event){
        RPGPlayer rpgPlayer = event.getPlayer();
        ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();
        if(PlayerConfig.model_id.isEmpty()) return;
        if(PlayerConfig.model_playerHostId.isEmpty()){
            arcartXPlayer.setModel(PlayerConfig.model_id, 1);
        }else {
            arcartXPlayer.setPlayerHost(PlayerConfig.model_id, PlayerConfig.model_playerHostId, 1);
        }
        arcartXPlayer.setController(PlayerConfig.model_controller);
    }

    /**
     * 监听客户端左键释放玩家的基础攻击
     * 创造模式和观察者模式则不允许释放
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onClientMouseClickEvent(ClientMouseClickEvent event) {
        if(event.isCancelled()) return;
        RPGPlayer rpgPlayer = event.getPlayer();
        if(rpgPlayer.getPlayerState() != PlayerState.Ready){
            event.setCancelled(true);
            return;
        };

        if(rpgPlayer.getGameMode() == GameMode.CREATIVE || rpgPlayer.getGameMode() == GameMode.SPECTATOR) return;
        String skillId = rpgPlayer.getNormalAttackSkillId();
        if(skillId == null || skillId.isEmpty()) return;
        if(event.getAction() == 0 && event.getButton() == 0){
            SkillManager.castSkill(skillId, rpgPlayer);
        }
    }

    /**
     * 登入成功事件
     * 给玩家加一个急迫buff
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onLoginSuccessfulEvent(LoginSuccessfulEvent event){
        RPGPlayer rpgPlayer = event.getPlayer();
        rpgPlayer.setGameMode(GameMode.ADVENTURE);
//        //这里给玩家急迫药水 可以避免玩家挥手动画
//        Potion potion = new Potion(
//                PotionEffect.HASTE,     //效果类型
//                999999999,                  //药水等级
//                -1,       //持续时间（刻）
//                0    //标志位：环境效果 + 粒子 + 图标
//        );
//        rpgPlayer.addEffect(potion);

    }

    /**
     * 当玩家放置方块时
     * 取消放置
     * 这里不限制创造模式
     * @param event
     */
    @EventListener(priority = EventPriority.LOWEST)
    public void onPlayerBlockPlaceEvent(PlayerBlockPlaceEvent event){
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        if(rpgPlayer.getGameMode() == GameMode.CREATIVE) return;
        event.setCancelled(true);
    }

    /**
     * 当玩家破坏方块时
     * 取消挖掘
     * 这里不限制创造模式
     * @param event
     */
    @EventListener(priority = EventPriority.LOWEST)
    public void onPlayerBlockBreakEvent(PlayerBlockBreakEvent event){
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        if(rpgPlayer.getGameMode() == GameMode.CREATIVE) return;
        event.setCancelled(true);
    }


    /**
     * 玩家的游戏模式改变
     * 用来切换成创造模式时将手持物品给移除，切换回冒险模式时重新填满物品
     * 创造模式下解锁第一人称
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onPlayerGameModeChangeEvent(PlayerGameModeChangeEvent event){
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        rpgPlayer.scheduleNextTick(entity -> {
            if(rpgPlayer.getPlayerState() == PlayerState.Ready) rpgPlayer.refreshMappedInventorySlots();
        });
        CameraSetting cameraSetting = (CameraSetting) ConfigManager.getAllConfig().get("arcartx:camera_setting");
        rpgPlayer.getArcartXEntity().setViewLockMode(event.getNewGameMode() != GameMode.CREATIVE ? cameraSetting.getForce() : 0);
    }

    /**
     * 加载完成后才允许背包交互，并保留映射槽位的限制。
     * @param event
     */
    @EventListener(priority = EventPriority.LOWEST)
    public void onInventoryPreClickEvent(InventoryPreClickEvent event){
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        if(rpgPlayer.getPlayerState() != PlayerState.Ready){
            event.setCancelled(true);
            return;
        };
        AbstractInventory abstractInventory = event.getInventory();
        if(!(abstractInventory instanceof PlayerInventory)) return;
        if(rpgPlayer.getGameMode() == GameMode.CREATIVE) return;
        Set<Integer> disabledSlots = rpgPlayer.getMappedInventorySlots();
        int slot = event.getSlot();
        if(event.getClick() instanceof Click.HotbarSwap click && disabledSlots.contains(click.hotbarSlot())){
            event.setCancelled(true);
            return;
        }
        if(disabledSlots.contains(slot)) event.setCancelled(true);
    }


    /**
     * 切换副手事件
     * 该事件必须被取消
     * @param event
     */
    @EventListener(priority = EventPriority.LOWEST)
    public void onPlayerSwapItemEvent(PlayerSwapItemEvent event){
        event.setCancelled(true);
    }

    /**
     * 物品丢弃事件
     * 该事件必须被取消
     * @param event
     */
    @EventListener(priority = EventPriority.LOWEST)
    public void onItemDropEvent(ItemDropEvent event){
        event.setCancelled(true);
    }


    /**
     * 玩家跳跃事件。
     * 只处理客户端移动包中从着地变为离地且 Y 轴上升的边沿，避免逐 tick 检测和重复触发。
     * @param event 玩家数据包事件
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onPlayerPacketEvent(PlayerPacketEvent event){
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        boolean onGround;
        double packetY;
        if(event.getPacket() instanceof ClientPlayerPositionPacket packet){
            onGround = packet.onGround();
            packetY = packet.position().y();
        }else if(event.getPacket() instanceof ClientPlayerPositionAndRotationPacket packet){
            onGround = packet.onGround();
            packetY = packet.position().y();
        }else return;

        if(onGround || !rpgPlayer.isOnGround() || packetY <= rpgPlayer.getPosition().y()) return;
        MinecraftServer.getGlobalEventHandler().call(new PlayerJumpEvent(rpgPlayer));
    }

    /**
     * 玩家打开界面事件
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onClientMenuOpenEvent(ClientMenuOpenEvent event){
        RPGPlayer rpgPlayer = event.getPlayer();
        rpgPlayer.setArcartXUI(event.getMenu());
    }

    /**
     * 玩家关闭界面事件 需要记录到玩家对象中
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    public void onClientMenuCloseEvent(ClientMenuCloseEvent event){
        RPGPlayer rpgPlayer = event.getPlayer();
        rpgPlayer.setArcartXUI(null);
    }


    /**
     * 创造模式下玩家不允许释放技能
     * @param event
     */
    @EventListener(priority = EventPriority.LOWEST)
    public void onCastSkillPreEvent(CastSkillEvent.Pre event){
        if(event.getEntity() instanceof RPGPlayer rpgPlayer){
            if(rpgPlayer.getGameMode() == GameMode.CREATIVE || rpgPlayer.getGameMode() == GameMode.SPECTATOR){
                event.setCancelled(true);
            }
        }
    }

}
