package org.qiuhua.server.module.itemspace;

import net.minestom.server.MinecraftServer;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigManager;


import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.itemspace.command.ItemSpaceCommand;
import org.qiuhua.server.module.itemspace.config.ItemSpaceConfigData;
import org.qiuhua.server.module.itemspace.config.ItemSpaceFileConfig;
import org.qiuhua.server.module.itemspace.database.ItemSpaceDataModule;
import org.qiuhua.server.module.itemspace.event.ItemSpacePutItemEvent;
import org.qiuhua.server.module.itemspace.event.ItemSpaceTakeItemEvent;
import org.qiuhua.server.module.itemspace.ui.ItemSpaceMainUi;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.UUID;

public class ItemSpaceManager {


    public static void init(){
        ConfigManager.loadConfig("itemspace", "spaces", new ItemSpaceFileConfig());
        ConfigManager.loadConfig("itemspace", "ui", new ItemSpaceMainUi());
        new ItemSpaceCommand();
        DatabaseManager.register(new ItemSpaceDataModule());
    }


    /**
     * 给玩家创建一个物品空间
     * @param rpgPlayer
     * @param itemSpaceId
     * @return
     */
    public static boolean createItemSpace(RPGPlayer rpgPlayer, String itemSpaceId){
        //玩家没登入前不能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful()) return false;

        ItemSpaceConfigData itemSpaceConfigData = ItemSpaceFileConfig.allItemSpaceConfig.get(itemSpaceId);
        if(itemSpaceConfigData == null) return false;
        ItemSpaceData itemSpaceData = new ItemSpaceData(rpgPlayer, itemSpaceConfigData, UUID.randomUUID());
        rpgPlayer.getItemSpaceMap().put(itemSpaceData.getSpaceUUID(), itemSpaceData);
        MSLogger.debug(rpgPlayer,"创建了一个 {}/{} 物品空间", itemSpaceData.getSpaceName(), itemSpaceData.getSpaceUUID());
        return true;
    }

    /**
     * 给玩家的指定空间添加指定数量的物品
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @param itemStack
     * @param amount
     * @return 成功返回槽位id 否则返回null
     */
    @Nullable
    public static Integer putItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, ItemStack itemStack, int amount){
        //玩家没登入前不能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful()) return null;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return null;
        if(!itemSpaceData.checkItemPutCondition(rpgPlayer, itemStack)) return null;
        ItemSpacePutItemEvent itemSpacePutItemEvent = new ItemSpacePutItemEvent(rpgPlayer, itemSpaceData, itemStack, amount);
        MinecraftServer.getGlobalEventHandler().call(itemSpacePutItemEvent);
        if(itemSpacePutItemEvent.isCancelled()) return null;
        return itemSpaceData.putItem(itemStack, itemSpacePutItemEvent.getAmount());
    }
    public static Integer putItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, ItemStack itemStack){
        return putItem(rpgPlayer, itemSpaceUUID, itemStack, itemStack.amount());
    }



    /**
     * 给玩家的指定空间指定槽位添加指定数量的物品
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @param itemStack
     * @param amount
     * @return
     */
    public static boolean putItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, int slotId, ItemStack itemStack, int amount){
        //玩家没登入前不能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful()) return false;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return false;
        if(!itemSpaceData.checkItemPutCondition(rpgPlayer, itemStack)) return false;
        ItemSpacePutItemEvent itemSpacePutItemEvent = new ItemSpacePutItemEvent(rpgPlayer, itemSpaceData, itemStack, amount);
        MinecraftServer.getGlobalEventHandler().call(itemSpacePutItemEvent);
        if(itemSpacePutItemEvent.isCancelled()) return false;
        return itemSpaceData.putItem(slotId, itemStack, itemSpacePutItemEvent.getAmount());
    }
    public static boolean putItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, int slotId, ItemStack itemStack){
        return putItem(rpgPlayer, itemSpaceUUID, slotId, itemStack, itemStack.amount());
    }


    /**
     * 指定玩家的指定空间拿取物品
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @param slotId
     * @return
     */
    public static ItemStack takeItem(RPGPlayer rpgPlayer, UUID itemSpaceUUID, int slotId, int amount){
        //玩家没登入前不能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful()) return ItemStack.AIR;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return ItemStack.AIR;
        ItemStack itemStack = itemSpaceData.getSlotItem(slotId);
        ItemSpaceTakeItemEvent itemSpaceTakeItemEvent = new ItemSpaceTakeItemEvent(rpgPlayer, itemSpaceData, slotId, amount, itemStack);
        MinecraftServer.getGlobalEventHandler().call(itemSpaceTakeItemEvent);
        if(itemSpaceTakeItemEvent.isCancelled()) return ItemStack.AIR;
        return itemSpaceData.takeItem(itemSpaceTakeItemEvent.getSlotId(), itemSpaceTakeItemEvent.getAmount());
    }


    /**
     * 切换自动拾取
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @return
     */
    public static boolean switchAutoPickup(RPGPlayer rpgPlayer, UUID itemSpaceUUID){
        //玩家没登入前不能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful()) return false;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return false;
        if(itemSpaceData.getItemSpaceConfigData().checkAutoPickupCondition(rpgPlayer)){
            itemSpaceData.setAutoPickup(!itemSpaceData.isAutoPickup());
            return true;
        }
        return false;
    }

    /**
     * 切换某个物品条件的状态
     * @param rpgPlayer
     * @param itemSpaceUUID
     * @param conditionId
     * @return
     */
    public static boolean switchItemCondition(RPGPlayer rpgPlayer, UUID itemSpaceUUID, String conditionId){
        //玩家没登入前不能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful()) return false;

        ItemSpaceData itemSpaceData = rpgPlayer.getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return false;
        return itemSpaceData.switchItemCondition(conditionId);
    }






}
