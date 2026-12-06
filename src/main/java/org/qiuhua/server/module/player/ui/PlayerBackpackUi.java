package org.qiuhua.server.module.player.ui;

import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.enchant.Enchantment;
import org.qiuhua.server.arcartx.core.ui.adapter.BasePacket;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.attribute.ReadPattern;
import org.qiuhua.server.module.enchantment.EnchantmentDefinition;
import org.qiuhua.server.module.enchantment.EnchantmentManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlayerBackpackUi implements IConfig {


    private final String UI_ID = "Player:Backpack";

    /**
     * 界面对象
     */
    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;



    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "player/ui/backpackUi.yml").exists())){
            FileUtils.saveResource("player/ui/backpackUi.yml", false);
        }
        config = FileUtils.loadFile("player/ui/backpackUi.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载背包界面UI | ID: {}", UI_ID);

    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "player/ui/backpackUi.yml").exists())){
            FileUtils.saveResource("player/ui/backpackUi.yml", false);
        }
        config = FileUtils.loadFile("player/ui/backpackUi.yml");
        registerUi();
    }


    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);
        arcartXUI.registerCallBack(CallBackType.OPEN, callData -> {
            RPGPlayer player = (RPGPlayer) callData.getPlayer();
            //玩家登入且数据加载完成后才能执行
            if(!player.getLoginData().isLoginSuccessful() || !player.isDataLoadingComplete()) return;

            sendSlotInfoPacket(player);
            sendAttributesInfoPacket(player);
            sendEnchantmentInfoPacket(player);
        });

        //回调函数 包处理
        arcartXUI.registerCallBack(CallBackType.PACKET, callData -> {
            //包头
            String identifier = callData.getIdentifier();
            //数据合集
            List<String> data = callData.getData();
            Player player = callData.getPlayer();

            if(data.isEmpty()) return;
            MSLogger.debug("{} 收到包 {} | {}", UI_ID, identifier, data);
            if(player instanceof RPGPlayer rpgPlayer){
                //玩家登入且数据加载完成后才能执行
                if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;

                switch (identifier){
                    //装备槽位交互
                    case "handleEquipSlot":
                        if(data.size() == 1){
                            handleEquipSlot(rpgPlayer, data.getFirst());
                        }
                        break;
                }
            }
        });

        MSLogger.info("已注册背包加载界面UI | ID: {}", UI_ID);
    }


    /**
     * 打开界面
     * @param rpgPlayer
     */
    public static void open(RPGPlayer rpgPlayer){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;
        arcartXUI.open(rpgPlayer, ()->{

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
     * 发送基础信息包
     * 数据结构
     *      List
     *          slotId 物品数据
     *              Map
     *                  json 物品json
     *                  isLock 是否锁定
     *                  type 槽位类型
     * @param rpgPlayer
     */
    private static void sendSlotInfoPacket(RPGPlayer rpgPlayer){
        Map<String, Object> packet = new HashMap<>();
        rpgPlayer.getSlotDataMap().forEach((slotId, slotData) -> {
            Map<String, Object> map = new HashMap<>();
            map.put("json", ItemSerializer.serialize(slotData.getItemStack()));
            map.put("isLock", slotData.isLocked());
            map.put("type", slotData.getSlotDefinition().getSlotType());
            packet.put(slotId, map);
        });
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "SlotInfoPacket", packet));
    }


    /**
     * 发送槽位更新包
     * 数据结构
     *      Map
     *          slotId 物品数据
     *              Map
     *                  json 物品json
     *                  isLock 是否锁定
     *                  type 槽位类型
     *
     *
     * @param rpgPlayer
     * @param slotData
     */
    private static void sendEquipSlotUpdatePacket(RPGPlayer rpgPlayer, AbstractSlotData slotData){
        Map<String, Object> packet = new HashMap<>();
        Map<String, Object> map = new HashMap<>();
        map.put("json", ItemSerializer.serialize(slotData.getItemStack()));
        map.put("isLock", slotData.isLocked());
        map.put("type", slotData.getSlotDefinition().getSlotType());
        packet.put(slotData.getSlotDefinition().getSlotId(), map);
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "EquipSlotUpdatePacket", packet));
    }

    /**
     * 发送玩家的属性数据
     * 数据结构
     *      List
     *          Map
     *              attributeKey 属性key
     *              amount 数值
     *              percent 百分比值
     *              total 合计结果
     *              readPattern 计算方式
     *              icon 文字图标
     * @param rpgPlayer
     */
    private static void sendAttributesInfoPacket(RPGPlayer rpgPlayer){
        List<Object> packet = new ArrayList<>();
        AttributeManager.getAttributesDataConfigMap().forEach((attributeKey, attributeDataConfig) -> {
            if(attributeDataConfig.isNoDisplay()){
                return;
            }
            Map<String, Object> map = new HashMap<>();
            map.put("total", rpgPlayer.getAttributeTotal(attributeKey));
            map.put("amount", rpgPlayer.getAttributeAmount(attributeKey));
            map.put("percent", rpgPlayer.getAttributePercent(attributeKey));
            map.put("readPattern", attributeDataConfig.getReadPattern());
            map.put("attributeKey", attributeKey);
            map.put("icon", attributeDataConfig.getIcon());
            packet.add(map);
        });
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "AttributesInfoPacket", packet));
    }


    /**
     * 发送玩家当前的附魔数据
     * 数据结构
     *      List
     *          Map
     *              enchantmentKey 附魔的名称
     *              level 当前附魔的等级
     *              maxLevel 当前附魔的最大有效等级
     *              icon 附魔的图标
     *              description 附魔的描述
     * @param rpgPlayer
     */
    private static void sendEnchantmentInfoPacket(RPGPlayer rpgPlayer){
        List<Object> packet = new ArrayList<>();
        rpgPlayer.getEnchantmentMap().forEach((enchantmentKey, level) -> {
            EnchantmentDefinition enchantmentDefinition = EnchantmentManager.enchantments.get(enchantmentKey);
            if(enchantmentDefinition == null) return;

            Map<String, Object> map = new HashMap<>();
            map.put("enchantmentKey", enchantmentKey);
            map.put("level", level);
            map.put("icon", enchantmentDefinition.getIcon());
            map.put("description", enchantmentDefinition.getDescription());
            map.put("maxLevel", enchantmentDefinition.getMaxLevel());
            packet.add(map);
        });
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "EnchantmentInfoPacket", packet));
    }


    /**
     * 控制槽位的交互
     * @param rpgPlayer
     * @param slotId
     */
    private static void handleEquipSlot(RPGPlayer rpgPlayer, String slotId){
        AbstractSlotData slotData = rpgPlayer.getSlotDataMap().get(slotId);
        if(slotData == null) return;
        //当前光标的物品
        ItemStack cursorItem = rpgPlayer.getInventory().getCursorItem();
        //光标和槽位都是空气 则结束
        if(slotData.getItemStack().isAir() && cursorItem.isAir()) return;

        //如果光标有空气,那就拿出物品
        if(cursorItem.isAir()){
            ItemStack itemStack = rpgPlayer.takeEquipSlotItem(slotId);
            if(itemStack != null){
                rpgPlayer.getInventory().setCursorItem(itemStack);
                sendEquipSlotUpdatePacket(rpgPlayer, slotData);
                sendAttributesInfoPacket(rpgPlayer);
                sendEnchantmentInfoPacket(rpgPlayer);
            }
            return;
        }

        ItemStack oldItem = rpgPlayer.putEquipSlotItem(slotId, cursorItem);
        if(oldItem == null) return;
        //之前的物品设置到光标
        rpgPlayer.getInventory().setCursorItem(oldItem);
        sendEquipSlotUpdatePacket(rpgPlayer, slotData);
        sendAttributesInfoPacket(rpgPlayer);
        sendEnchantmentInfoPacket(rpgPlayer);
    }


}
