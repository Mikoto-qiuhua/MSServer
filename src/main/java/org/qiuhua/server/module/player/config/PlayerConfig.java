package org.qiuhua.server.module.player.config;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.slot.SlotDefinition;
import org.qiuhua.server.module.player.slot.SlotType;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.Collection;
import java.util.Map;

public class PlayerConfig implements IConfig {

    /**
     * 玩家模块消息配置，消息文件为 player/message.yml。
     */
    private static final PlayerMessageConfig MESSAGE_CONFIG = new PlayerMessageConfig();

    public static YamlConfiguration config;

    public static String mainLevel = "";

    /**
     * 玩家最大魔力值属性 Key。
     */
    public static String magicAttributeKey = "魔力值";

    /**
     * 玩家魔力恢复属性 Key，数值表示每秒恢复量。
     */
    public static String magicRestoreAttributeKey = "魔力恢复";

    /**
     * 玩家默认使用的模型
     */
    public static String defaultModel = "";

    /**
     * 玩家默认使用的控制器
     */
    public static String defaultController = "";

    /**
     * 当玩家装备技能后 技能的惩罚冷却时间 (秒)
     * 如果技能本身冷却超过这个时间则不触发
     */
    public static int skillSlotCoolDown = 10;

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "player/config.yml").exists())){
            FileUtils.saveResource("player/config.yml", false);
        }
        config = FileUtils.loadFile("player/config.yml");
        mainLevel = config.getString("MainLevel", "");
        magicAttributeKey = config.getString("MagicAttributeKey", "魔力值");
        magicRestoreAttributeKey = config.getString("MagicRestoreAttributeKey", "魔力恢复");
        defaultModel = config.getString("DefaultModel", "");
        defaultController = config.getString("DefaultController", "");
        skillSlotCoolDown = config.getInt("SkillSlotCoolDown", 10);

        //读取槽位
        SlotDefinition.slotDefinitionMap.clear();
        ConfigurationSection slotIdSection = config.getConfigurationSection("Slots");
        if(slotIdSection != null){
            for(String slotId : slotIdSection.getKeys(false)){
                if(SlotDefinition.slotDefinitionMap.containsKey(slotId)){
                    MSLogger.warn("出现重复的装备槽位ID {},本次跳过读取", slotId);
                    continue;
                }
                ConfigurationSection slotSection = slotIdSection.getConfigurationSection(slotId);
                SlotType slotType = SlotType.parse(slotSection.getString("type", null));
                if(slotType != null){
                    SlotDefinition slotDefinition = new SlotDefinition(slotType, slotId, slotSection);
                    SlotDefinition.slotDefinitionMap.put(slotId, slotDefinition);
                }
            }
        }
        MSLogger.info("加载玩家装备槽位 {} 个", SlotDefinition.slotDefinitionMap.size());
    }

    /**
     * 注册并加载玩家消息配置，由玩家模块初始化流程调用。
     */
    public static void loadMessageConfig() {
        ConfigManager.loadConfig("player", "message", MESSAGE_CONFIG);
    }

    /**
     * 向玩家发送顶部消息。
     * @param key 消息键
     * @param rpgPlayer 接收消息的玩家
     */
    public static void sendMessage(String key, RPGPlayer rpgPlayer){
        MESSAGE_CONFIG.sendMessage(key, rpgPlayer);
    }

    /**
     * 向玩家发送顶部消息。
     * @param key 消息键
     * @param rpgPlayer 接收消息的玩家
     * @param variables 额外占位符变量
     */
    public static void sendMessage(String key, RPGPlayer rpgPlayer, Map<String, Object> variables){
        MESSAGE_CONFIG.sendMessage(key, rpgPlayer, variables);
    }

    /**
     * 向一组玩家广播顶部消息。
     * @param key 消息键
     * @param contextPlayer 用于解析占位符的上下文玩家
     * @param receivers 接收消息的玩家
     */
    public static void sendMessage(String key, RPGPlayer contextPlayer, Collection<? extends RPGPlayer> receivers){
        MESSAGE_CONFIG.sendMessage(key, contextPlayer, receivers);
    }

    /**
     * 获取玩家装备槽操作消息。
     * @param key 消息键
     * @param rpgPlayer 接收消息的玩家
     * @return 解析后的消息，不存在时返回 null
     */
    @Nullable
    public static String getMessage(String key, RPGPlayer rpgPlayer){
        return MESSAGE_CONFIG.getMessage(key, rpgPlayer);
    }

    @Nullable
    public static String getMessage(String key, RPGPlayer rpgPlayer, Map<String, Object> variables){
        return MESSAGE_CONFIG.getMessage(key, rpgPlayer, variables);
    }
}
