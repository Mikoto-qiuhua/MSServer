package org.qiuhua.server.module.itemlib.ui;

import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemMainUi implements IConfig {

    private final String UI_ID = "ItemManager:Main";

    /**
     * 界面对象
     */
    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;

    public static final Map<String, List<ItemDefinition>> items = new HashMap<>();

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "itemlib/ui.yml").exists())){
            FileUtils.saveResource("itemlib/ui.yml", false);
        }
        config = FileUtils.loadFile("itemlib/ui.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载物品管理界面UI | ID: {}", UI_ID);

    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "itemlib/ui.yml").exists())){
            FileUtils.saveResource("itemlib/ui.yml", false);
        }
        config = FileUtils.loadFile("itemlib/ui.yml");
        registerUi();
    }

    /**
     * 打开界面
     * @param rpgPlayer
     */
    public static void open(RPGPlayer rpgPlayer) {
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;
        arcartXUI.open(rpgPlayer, ()->{
            sendGroupListPacket(rpgPlayer);
        });
    }

    /**
     * 关闭界面
     * @param rpgPlayer
     */
    public static void close(RPGPlayer rpgPlayer) {
        arcartXUI.close(rpgPlayer);
    }

    /**
     * 发送分组列表包
     * 数据结构
     *      List<group>
     * @param rpgPlayer
     */
    public static void sendGroupListPacket(RPGPlayer rpgPlayer) {
        List<String> packet = new ArrayList<>(items.keySet());
        arcartXUI.sendPacket(rpgPlayer, "GroupListPacket", packet);
    }

    /**
     * 发送对应yml内的物品合集
     * 数据结构
     *      Map<itemId, itemJson>
     *
     * @param rpgPlayer
     * @param group
     */
    public static void sendItemListPacket(RPGPlayer rpgPlayer, String group){
        List<ItemDefinition> itemDefinitionList = items.get(group);
        if(itemDefinitionList == null) return;
        Map<String, Object> packet = new HashMap<>();
        itemDefinitionList.forEach(itemDefinition -> {
            String itemId = itemDefinition.getId();
            ItemStack itemStack = itemDefinition.getDefaultItemStack();
            String itemJson = ItemSerializer.serialize(itemStack);
            packet.put(itemId, itemJson);
        });
        arcartXUI.sendPacket(rpgPlayer, "ItemListPacket", packet);
    }

    /**
     * 给光标上设置一个物品
     * @param rpgPlayer
     * @param itemId
     */
    public static void getItem(RPGPlayer rpgPlayer, String itemId) {
        ItemStack itemStack = ItemManager.create(itemId).stream().findFirst().orElse(ItemStack.AIR);
        if (!itemStack.isAir()) {
            rpgPlayer.getInventory().setCursorItem(itemStack);
        }
    }

    private void registerUi() {
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);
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
                if(!rpgPlayer.isAdmin()) return;
                switch (identifier){
                    case "switchGroup":
                        if(data.size() == 1){
                            sendItemListPacket(rpgPlayer, data.getFirst());
                        }
                        break;
                    case "getItem":
                        if(data.size() == 1){
                            getItem(rpgPlayer, data.getFirst());
                        }
                        break;

                }
            }
        });
        MSLogger.info("已注册物品管理界面UI | ID: {}", UI_ID);
    }



    /**
     * 添加一个物品数据进去
     * @param itemDefinition
     */
    public static void addItemData(ItemDefinition itemDefinition){
        List<ItemDefinition> itemDefinitionList = items.computeIfAbsent(itemDefinition.getUiGroup(), k -> new ArrayList<>());
        itemDefinitionList.add(itemDefinition);
    }

}
