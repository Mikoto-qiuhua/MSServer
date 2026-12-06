package org.qiuhua.server.module.itemspace.ui;

import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.Main;
import org.qiuhua.server.arcartx.core.ui.adapter.BasePacket;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.itemspace.ItemSpaceData;
import org.qiuhua.server.module.itemspace.ItemSpaceManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.LinkedHashMapUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ItemSpaceMainUi implements IConfig {

    private final String UI_ID = "ItemSpace:Main";

    /**
     * 界面对象
     */
    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;

    /**
     * 玩家当前查看的界面数据
     */
    private final static ConcurrentHashMap<UUID, ViewUiData> viewUiDataMap = new ConcurrentHashMap<>();


    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "itemspace/ui.yml").exists())){
            FileUtils.saveResource("itemspace/ui.yml", false);
        }
        config = FileUtils.loadFile("itemspace/ui.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载物品空间界面UI | ID: {}", UI_ID);

    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "itemspace/ui.yml").exists())){
            FileUtils.saveResource("itemspace/ui.yml", false);
        }
        config = FileUtils.loadFile("itemspace/ui.yml");
        registerUi();
    }


    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);
        arcartXUI.registerCallBack(CallBackType.CLOSE, callData -> {
            Player player = callData.getPlayer();
            viewUiDataMap.remove(player.getUuid());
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
                //玩家没登入前不能执行
                if(!rpgPlayer.getLoginData().isLoginSuccessful()) return;

                switch (identifier){
                    //翻页
                    case "nextPage":
                        nextPage(rpgPlayer);
                        break;
                    case "prevPage":
                        prevPage(rpgPlayer);
                        break;
                    //槽位交互逻辑
                    case "handleSlot":
                        if(data.size() == 1){
                            int slotId;
                            try {
                                slotId = Integer.parseInt(data.getFirst());
                            } catch (NumberFormatException e){
                                slotId = -1;
                            }
                            handleSlot(rpgPlayer, slotId);
                        }
                        break;
                    //切换自动拾取
                    case "switchAutoPickup":
                        switchAutoPickup(rpgPlayer);
                        break;
                    //切换条件使用状态
                    case "switchItemCondition":
                        if(data.size() == 1){
                            switchItemCondition(rpgPlayer, data.getFirst());
                        }
                        break;
                    //切换空间包
                    case "switchItemSpace":
                        if(data.size() == 1){
                            sendItemSpaceDataPacket(rpgPlayer, UUID.fromString(data.getFirst()));
                        }
                        break;
                    //移动当查看的空间位置
                    case "itemSpaceMove":
                        if(data.size() == 1){
                            if(data.getFirst().equals("up")){
                                itemSpaceMoveUp(rpgPlayer);
                            } else if (data.getFirst().equals("down")) {
                                itemSpaceMoveDown(rpgPlayer);
                            }
                        }
                        break;
                    //更新当前查看的空间名称
                    case "itemSpaceName":
                        if(data.size() == 1){
                            setItemSpaceName(rpgPlayer, data.getFirst());
                        }
                        break;
                }
            }
        });
        MSLogger.info("已注册物品空间界面UI | ID: {}", UI_ID);
    }


    /**
     * 自己看自己
     * @param rpgPlayer
     */
    public static void open(RPGPlayer rpgPlayer){
        //玩家没登入前不能执行
        open(rpgPlayer, rpgPlayer);
    }

    /**
     * 看目标
     * @param rpgPlayer
     * @param targetRpgPlayer
     */
    public static void open(RPGPlayer rpgPlayer, RPGPlayer targetRpgPlayer){
        //玩家没登入前不能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful()) return;

        ViewUiData viewUiData = getViewUiData(rpgPlayer);
        viewUiData.targetRpgPlayer = targetRpgPlayer;
        arcartXUI.open(rpgPlayer, ()->{
            sendItemSpaceListPacket(rpgPlayer);
            if(!targetRpgPlayer.getItemSpaceMap().isEmpty()){
                sendItemSpaceDataPacket(rpgPlayer, targetRpgPlayer.getItemSpaceMap().keySet().iterator().next());
            }
        });
    }



    /**
     * 将当前物品空间在列表中向上移动一次
     * @param rpgPlayer
     * @return
     */
    private static void itemSpaceMoveUp(RPGPlayer rpgPlayer){
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        if(viewUiData.spaceUUID == null || rpgPlayer != viewUiData.getTargetRpgPlayer()) return;
        if(!viewUiData.getTargetRpgPlayer().getItemSpaceMap().containsKey(viewUiData.spaceUUID)) return;
        if(LinkedHashMapUtils.moveKeyUp(viewUiData.getTargetRpgPlayer().getItemSpaceMap(), viewUiData.spaceUUID)){
            sendItemSpaceListPacket(rpgPlayer);
        }
    }

    /**
     * 将当前物品空间在列表中向下移动一次
     * @param rpgPlayer
     * @return
     */
    private static void itemSpaceMoveDown(RPGPlayer rpgPlayer){
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        if(viewUiData.spaceUUID == null || rpgPlayer != viewUiData.getTargetRpgPlayer()) return;
        if(!viewUiData.getTargetRpgPlayer().getItemSpaceMap().containsKey(viewUiData.spaceUUID)) return;
        if(LinkedHashMapUtils.moveKeyDown(viewUiData.getTargetRpgPlayer().getItemSpaceMap(), viewUiData.spaceUUID)){
            sendItemSpaceListPacket(rpgPlayer);
        }
    }


    /**
     * 设置物品空间的名称
     * @param rpgPlayer
     * @param name
     */
    private static void setItemSpaceName(RPGPlayer rpgPlayer, String name){
        if(name == null || name.isEmpty() || name.length() > 6) return;
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        if(viewUiData.spaceUUID == null || rpgPlayer != viewUiData.getTargetRpgPlayer()) return;
        ItemSpaceData itemSpaceData = viewUiData.getTargetRpgPlayer().getItemSpaceMap().get(viewUiData.spaceUUID);
        if(itemSpaceData == null) return;
        if(!itemSpaceData.getSpaceName().equals(name)){
            itemSpaceData.setSpaceName(name);
            sendItemSpaceListPacket(rpgPlayer);
        }
    }







    /**
     * 玩家当前查看的界面翻到下一页
     * @param rpgPlayer
     */
    private static void nextPage(RPGPlayer rpgPlayer){
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        if(viewUiData.spaceUUID == null) return;
        ItemSpaceData itemSpaceData = viewUiData.getTargetRpgPlayer().getItemSpaceMap().get(viewUiData.spaceUUID);
        if(itemSpaceData == null) return;
        int size = itemSpaceData.getItemMap().size();
        int totalPages = (int) Math.ceil((double) size / itemSpaceData.getItemSpaceConfigData().getDisplayQuantity());
        if(viewUiData.page < totalPages){
            viewUiData.page++;
            sendUpdateSlotDataPacket(rpgPlayer, true, getItems(itemSpaceData, viewUiData));
        }
    }

    /**
     * 玩家当前查看的界面翻到上一页
     * @param rpgPlayer
     */
    private static void prevPage(RPGPlayer rpgPlayer){
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        if(viewUiData.spaceUUID == null) return;
        ItemSpaceData itemSpaceData = viewUiData.getTargetRpgPlayer().getItemSpaceMap().get(viewUiData.spaceUUID);
        if(itemSpaceData == null) return;
        if(viewUiData.page != 1){
            viewUiData.page--;
            sendUpdateSlotDataPacket(rpgPlayer, true, getItems(itemSpaceData, viewUiData));
        }
    }

    /**
     * 切换指定条件的状态
     * @param rpgPlayer
     * @param conditionId
     */
    private static void switchItemCondition(RPGPlayer rpgPlayer, String conditionId){
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        if(viewUiData.spaceUUID == null || rpgPlayer != viewUiData.getTargetRpgPlayer()) return;
        if(ItemSpaceManager.switchItemCondition(viewUiData.targetRpgPlayer, viewUiData.spaceUUID, conditionId)){
            Map<String, Object> map = new HashMap<>();
            ItemSpaceData itemSpaceData = viewUiData.getTargetRpgPlayer().getItemSpaceMap().get(viewUiData.spaceUUID);
            map.put(conditionId, itemSpaceData.getEnableItemConditionList().contains(conditionId));
            arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "UpdateItemConditionPacket", map));
        }

    }

    /**
     * 切换自动拾取
     * @param rpgPlayer
     */
    private static void switchAutoPickup(RPGPlayer rpgPlayer){
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        if(viewUiData.spaceUUID == null || rpgPlayer != viewUiData.getTargetRpgPlayer()) return;
        if(ItemSpaceManager.switchAutoPickup(viewUiData.targetRpgPlayer, viewUiData.spaceUUID)){
            ItemSpaceData itemSpaceData = viewUiData.getTargetRpgPlayer().getItemSpaceMap().get(viewUiData.spaceUUID);
            arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "UpdateAutoPickupPacket", Map.of("isAutoPickup", itemSpaceData.isAutoPickup())));
        }
    }

    /**
     * 控制槽位交互
     * @param rpgPlayer
     */
    private static void handleSlot(RPGPlayer rpgPlayer, int slotId){
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        if(viewUiData.spaceUUID == null || rpgPlayer != viewUiData.getTargetRpgPlayer()) return;
        ItemSpaceData itemSpaceData = viewUiData.getTargetRpgPlayer().getItemSpaceMap().get(viewUiData.spaceUUID);
        if(itemSpaceData == null) return;
        //当前光标的物品
        ItemStack cursorItem = rpgPlayer.getInventory().getCursorItem();
        //如果传递的槽位是-1则直接尝试往空间里面放 自动放到第一个空气槽位
        if(slotId == -1 && cursorItem != ItemStack.AIR){
            Integer spaceSlotId = ItemSpaceManager.putItem(rpgPlayer, viewUiData.spaceUUID, cursorItem);
            if(spaceSlotId != null){
                rpgPlayer.getInventory().setCursorItem(ItemStack.AIR);

                //检查槽位是否在当前页可见范围内
                int displayQuantity = itemSpaceData.getItemSpaceConfigData().getDisplayQuantity();
                int startIndex = (viewUiData.page - 1) * displayQuantity;
                if(startIndex != 0){
                    startIndex ++;
                }
                int endIndex = startIndex + displayQuantity;
                if(spaceSlotId >= startIndex && spaceSlotId <= endIndex){
                    ItemStack itemStack = itemSpaceData.getSlotItem(spaceSlotId);
                    if(itemStack != null){
                        sendUpdateSlotDataPacket(rpgPlayer, false, spaceSlotId, itemStack);
                    }
                }
            }
            return;
        }
        //是指定槽位的话 检查槽位是否是null
        ItemStack spaceItem = itemSpaceData.getSlotItem(slotId);
        if (spaceItem == null) return;
        //光标有物品则是放入
        if(cursorItem != ItemStack.AIR){
            if(ItemSpaceManager.putItem(rpgPlayer, viewUiData.spaceUUID, slotId, cursorItem)){
                rpgPlayer.getInventory().setCursorItem(ItemStack.AIR);

                //检查槽位是否在当前页可见范围内
                int displayQuantity = itemSpaceData.getItemSpaceConfigData().getDisplayQuantity();
                int startIndex = (viewUiData.page - 1) * displayQuantity;
                if(startIndex != 0){
                    startIndex ++;
                }
                int endIndex = startIndex + displayQuantity;
                if(slotId >= startIndex && slotId <= endIndex){
                    ItemStack itemStack = itemSpaceData.getSlotItem(slotId);
                    if(itemStack != null){
                        sendUpdateSlotDataPacket(rpgPlayer, false, slotId, itemStack);
                    }
                }
            }
        }else {
            //否则就是取出
            ItemStack itemStack = ItemSpaceManager.takeItem(rpgPlayer, viewUiData.spaceUUID, slotId, 1);
            rpgPlayer.getInventory().setCursorItem(itemStack);

            //检查槽位是否在当前页可见范围内
            int displayQuantity = itemSpaceData.getItemSpaceConfigData().getDisplayQuantity();
            int startIndex = (viewUiData.page - 1) * displayQuantity;
            if(startIndex != 0){
                startIndex ++;
            }
            int endIndex = startIndex + displayQuantity;
            if(slotId >= startIndex && slotId <= endIndex){
                ItemStack itemStack1 = itemSpaceData.getSlotItem(slotId);
                if(itemStack1 != null){
                    sendUpdateSlotDataPacket(rpgPlayer, false, slotId, itemStack1);
                }
            }
        }
    }

    /**
     * 发送空间列表的数据包
     * 数据结构
     * List<Map> 每个空间一个map
     *      Map
     *          name 空间的名称
     *          uuid 空间的uuid
     *          sizeMax 最大可解锁容量
     *          size 当前已使用容量
     * @param rpgPlayer
     */
    private static void sendItemSpaceListPacket(RPGPlayer rpgPlayer){
        //当前查看的界面数据
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        List<Map<String, Object>> itemSpaceListDataPacket = new ArrayList<>();
        //获取空间列表
        viewUiData.getTargetRpgPlayer().getItemSpaceMap().values().forEach(itemSpaceData -> {
            Map<String, Object> map = new HashMap<>();
            map.put("name", itemSpaceData.getSpaceName());
            map.put("uuid", itemSpaceData.getSpaceUUID());
            map.put("sizeMax", itemSpaceData.getItemSpaceConfigData().getSizeMax());
            map.put("size", itemSpaceData.spaceSize());
            itemSpaceListDataPacket.add(map);
        });
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "ItemSpaceListPacket", itemSpaceListDataPacket));
    }

    /**
     * 发送一个指定的物品空间内的物品包
     * 数据结构
     *      Map
     *          name 当前空间的名称
     *          uuid 当前空间的uuid
     *          isAutoPickup 是否启用了自动拾取
     *          conditions Map里面是条件的状况 key是条件名称  value是是否启用的布尔值
     *          items List<Map> 每个物品一个map保证顺序
     *                  item 物品json数据
     *                  slotId 槽位id
     * @param rpgPlayer
     * @param itemSpaceUUID
     */
    private static void sendItemSpaceDataPacket(RPGPlayer rpgPlayer, UUID itemSpaceUUID){
        //当前查看的界面数据
        ItemSpaceMainUi.ViewUiData viewUiData = getViewUiData(rpgPlayer);
        if(viewUiData.spaceUUID != null && viewUiData.spaceUUID.toString().equals(itemSpaceUUID.toString())) return;
        ItemSpaceData itemSpaceData = viewUiData.getTargetRpgPlayer().getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return;
        viewUiData.spaceUUID = itemSpaceUUID;
        Map<String, Object> itemSpaceDataPacket = new HashMap<>();
        itemSpaceDataPacket.put("uuid", itemSpaceUUID);
        itemSpaceDataPacket.put("isAutoPickup", itemSpaceData.isAutoPickup());
        //添加物品列表
        itemSpaceDataPacket.put("items", getItems(itemSpaceData, viewUiData));
        //添加条件情况
        Map<String, Object> conditions = new HashMap<>();
        itemSpaceData.getItemSpaceConfigData().getItemConditionList().keySet().forEach(conditionId -> {
            conditions.put(conditionId, itemSpaceData.getEnableItemConditionList().contains(conditionId));
        });
        itemSpaceDataPacket.put("conditions", conditions);
        itemSpaceDataPacket.put("name", itemSpaceData.getSpaceName());
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "ItemSpaceDataPacket", itemSpaceDataPacket));
    }

    /**
     * 单独更新槽位信息
     * 数据结构
     *      Map
     *          refresh 是否刷新整个槽位
     *          items 物品合集
     *              List
     *                  Map
     *                      槽位id
     *                      物品json
     * @param rpgPlayer
     * @param slotId
     * @param itemStack
     */
    private static void sendUpdateSlotDataPacket(RPGPlayer rpgPlayer, boolean refresh, int slotId, ItemStack itemStack){
        Map<String, Object> packet = new HashMap<>();
        packet.put("refresh", refresh);
        List<Map<String, Object>> items = new ArrayList<>();
        Map<String, Object> map = new HashMap<>();
        map.put("slotId", slotId);
        String itemJson = ItemSerializer.serialize(itemStack);
        map.put("item", itemJson);
        items.add(map);
        packet.put("items", items);
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "UpdateSlotDataPacket", packet));
    }
    private static void sendUpdateSlotDataPacket(RPGPlayer rpgPlayer, boolean refresh, List<Map<String, Object>> items){
        Map<String, Object> packet = new HashMap<>();
        packet.put("refresh", refresh);
        packet.put("items", items);
        arcartXUI.sendPacket(rpgPlayer, new BasePacket(200, "UpdateSlotDataPacket", packet));
    }

    /**
     * 事务提交后刷新当前正在查看的仓库槽位。
     * 只有界面正在展示该空间且槽位位于当前页时才发送更新包。
     *
     * @param rpgPlayer 正在查看界面的玩家
     * @param itemSpaceUUID 发生变化的空间 UUID
     * @param slotId 发生变化的槽位
     */
    public static void refreshSlot(RPGPlayer rpgPlayer, UUID itemSpaceUUID, int slotId){
        if(rpgPlayer == null || itemSpaceUUID == null) return;
        ViewUiData viewUiData = viewUiDataMap.get(rpgPlayer.getUuid());
        if(viewUiData == null || viewUiData.spaceUUID == null
                || !viewUiData.spaceUUID.equals(itemSpaceUUID)) return;
        ItemSpaceData itemSpaceData = viewUiData.getTargetRpgPlayer().getItemSpaceMap().get(itemSpaceUUID);
        if(itemSpaceData == null) return;
        int displayQuantity = itemSpaceData.getItemSpaceConfigData().getDisplayQuantity();
        int startIndex = (viewUiData.page - 1) * displayQuantity;
        if(startIndex != 0){
            startIndex ++;
        }
        int endIndex = startIndex + displayQuantity;
        if(slotId < startIndex || slotId > endIndex) return;
        ItemStack itemStack = itemSpaceData.getSlotItem(slotId);
        if(itemStack == null) return;
        sendUpdateSlotDataPacket(rpgPlayer, false, slotId, itemStack);
    }



    /**
     * 获取物品列表
     * @param itemSpaceData
     * @param viewUiData
     * @return
     */
    private static List<Map<String, Object>> getItems(ItemSpaceData itemSpaceData, ViewUiData viewUiData){
        List<Map<String, Object>> items = new ArrayList<>();
        int displayQuantity = itemSpaceData.getItemSpaceConfigData().getDisplayQuantity();
        int startIndex = (viewUiData.page - 1) * displayQuantity;
        if(startIndex != 0){
            startIndex ++;
        }
        int endIndex = startIndex + displayQuantity;
        for (int i = startIndex; i <= endIndex; i++) {
            ItemStack itemStack = itemSpaceData.getSlotItem(i);
            if(itemStack == null) continue;
            Map<String, Object> map = new HashMap<>();
            map.put("slotId", i);
            String itemJson = ItemSerializer.serialize(itemStack);
            map.put("item", itemJson);
            items.add(map);
        }
        return items;
    }




    /**
     * 获取查看的界面数据
     * @param rpgPlayer
     * @return
     */
    private static ViewUiData getViewUiData(RPGPlayer rpgPlayer){
        return viewUiDataMap.computeIfAbsent(rpgPlayer.getUuid(), k -> new ViewUiData(rpgPlayer));
    }




    private static class ViewUiData {

        private final RPGPlayer rpgPlayer;

        /**
         * 被查看的目标
         */
        private RPGPlayer targetRpgPlayer;

        /**
         * 当前查看的空间UUID
         */
        private UUID spaceUUID;

        /**
         * 当前查看的页码
         */
        private int page = 1;

        public ViewUiData(RPGPlayer rpgPlayer){
            this.rpgPlayer = rpgPlayer;
        }

        public RPGPlayer getTargetRpgPlayer(){
            if(targetRpgPlayer == null){
                return rpgPlayer;
            }
            return targetRpgPlayer;
        }


    }


}
