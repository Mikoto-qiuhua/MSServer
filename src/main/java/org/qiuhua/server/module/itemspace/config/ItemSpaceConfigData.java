package org.qiuhua.server.module.itemspace.config;

import lombok.Getter;
import net.minestom.server.item.ItemStack;
import org.graalvm.polyglot.Value;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.HashMap;
import java.util.Map;

public class ItemSpaceConfigData {

    /**
     * 这个配置的id
     */
    @Getter
    private final String id;

    /**
     * 是否自动拾取物品
     */
    @Getter
    private final boolean autoPickup_enable;

    /**
     * 切换自动拾取的条件
     */
    private final String autoPickup_condition;


    /**
     * 这个可以存储物品的大小 -1=无限
     */
    @Getter
    private final int sizeMax;

    /**
     * 单次发送物品显示的数量上限  -1=无限
     */
    @Getter
    private final int displayQuantity;

    /**
     * 物品的条件合集
     */
    @Getter
    private final Map<String, String> itemConditionList = new HashMap<>();



    public ItemSpaceConfigData(String id , YamlConfiguration config){
        this.id = id;
        autoPickup_enable = config.getBoolean("AutoPickUp.enable", false);
        autoPickup_condition = config.getString("AutoPickUp.condition", "");
        sizeMax = config.getInt("SizeMax", -1);
        displayQuantity = config.getInt("DisplayQuantity", 99);
        //进行js条件预编译
        JavaScript.precompile(autoPickup_condition);
        //处理物品条件合集
        ConfigurationSection itemConditionListSection = config.getConfigurationSection("ItemConditionList");
        if(itemConditionListSection != null){
            for(String key : itemConditionListSection.getKeys(false)){
                String value = itemConditionListSection.getString(key);
                itemConditionList.put(key, value);
                JavaScript.precompile(value);
            }
        }
    }

    /**
     * 检查自动拾取条件
     * @param rpgPlayer
     * @return
     */
    public boolean checkAutoPickupCondition(RPGPlayer rpgPlayer){
        Boolean value = JavaScript.executeInline(autoPickup_condition, Map.of("player", rpgPlayer), Value::asBoolean);
        return value == null || value;
    }

    /**
     * 检查物品放入条件
     * @param conditionId
     * @param rpgPlayer
     * @param itemStack
     * @return
     */
    public boolean checkItemCondition(String conditionId, RPGPlayer rpgPlayer, ItemStack itemStack){
        String condition = itemConditionList.get(conditionId);
        if(condition == null) return false;
        Boolean value = JavaScript.executeInline(condition, Map.of(
                "player", rpgPlayer,
                "item", itemStack)
        , Value::asBoolean);
        return value == null || value;
    }





}
