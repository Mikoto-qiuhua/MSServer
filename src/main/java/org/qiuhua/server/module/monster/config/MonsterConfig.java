package org.qiuhua.server.module.monster.config;

import lombok.Getter;
import net.minestom.server.collision.BoundingBox;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.arcartx.util.AxBaseModelData;
import org.qiuhua.server.base.config.ConfigMapper;
import org.qiuhua.server.base.loot.LootTable;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.base.trigger.TriggerType;
import org.qiuhua.server.module.monster.MonsterType;
import org.qiuhua.server.module.monster.settings.IMonsterSettings;
import org.qiuhua.server.module.skill.config.TriggerSkillConfig;
import org.qiuhua.server.utils.StringUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MonsterConfig {


    /**
     * 怪物类型和Settings类的映射
     */
    private static final Map<MonsterType, Class<? extends IMonsterSettings>> settingsClassMap = new HashMap<>();

    /**
     * 注册一个怪物settings数据
     * @param monsterType
     * @param settingsClass
     */
    public static void registerSettings(MonsterType monsterType, Class<? extends IMonsterSettings> settingsClass){
        settingsClassMap.put(monsterType, settingsClass);
    }

    /**
     * 怪物ID
     */
    @Getter
    private final String monsterId;

    /**
     * 展示名称
     */
    @Getter
    private final String displayName;

    /**
     * ax的模型数据
     */
    @Getter @Nullable
    private final AxBaseModelData axBaseModelData;

    /**
     * 怪物类型
     */
    @Getter
    private final MonsterType monsterType;

    /**
     * 等级
     */
    @Getter
    private final int level;

    /**
     * 受击间隔
     */
    @Getter
    private final int hitInterval;

    /**
     * 服务端攻击检测碰撞箱
     */
    @Getter
    private final BoundingBox boundingBox;

    /**
     * 是否播放受伤动画
     */
    @Getter
    private final boolean playDamageAnimation;

    /**
     * 是否播放受伤音效
     */
    @Getter
    private final boolean playDamageSound;

    /**
     * Settings配置
     * 会是具体的Settings对象如TrainingDummySettings
     */
    @Getter @Nullable
    private final IMonsterSettings settings;

    /**
     * 属性数据
     */
    @Getter
    private final List<String> attributes;

    /**
     * 记录了全部的AI信息
     */
    @Getter
    private final List<AIGroupConfig> aiGroupConfigList = new ArrayList<>();

    /**
     * AI可追踪和寻路的最大范围
     */
    @Getter
    private final int followRange;

    /**
     * 包含全部触发器的配置
     */
    @Getter
    private final List<TriggerSkillConfig> triggerSkillConfigList = new ArrayList<>();

    @Getter @Nullable
    private LootTable lootTable = null;

    public MonsterConfig(String monsterId, MonsterType monsterType, YamlConfiguration config){
        this.monsterId = monsterId;
        this.monsterType = monsterType;

        displayName = config.getString("DisplayName", "未配置名称");
        ConfigurationSection modelSection = config.getConfigurationSection("Model");
        if(modelSection != null){
            axBaseModelData = new AxBaseModelData(modelSection);
        }else {
            axBaseModelData = null;
        }
        level = config.getInt("Level", 1);
        hitInterval = config.getInt("HitInterval", 10);
        String boundingBox = config.getString("BoundingBox", "0,0,0");
        String[] boundingBoxSplit = boundingBox.split(",");
        if(boundingBoxSplit.length == 3){
            Double width = StringUtils.stringToDouble(boundingBoxSplit[0]);
            Double height = StringUtils.stringToDouble(boundingBoxSplit[1]);
            Double depth = StringUtils.stringToDouble(boundingBoxSplit[2]);
            this.boundingBox = new BoundingBox(width,height,depth);
        }else {
            this.boundingBox = new BoundingBox(1,2,1);
        }
        playDamageAnimation = config.getBoolean("PlayDamageAnimation", true);
        playDamageSound = config.getBoolean("PlayDamageSound", true);

        attributes = config.getStringList("Attributes");

        Map<String, Object> settingsMap = config.sectionToMap("Settings");
        Class<? extends IMonsterSettings> settingsClass = settingsClassMap.get(monsterType);
        if(settingsClass != null){
            //使用注解自动映射
            this.settings = ConfigMapper.mapToClass(settingsMap, settingsClass);
        }else {
            throw new IllegalArgumentException("怪物 " + monsterId + " 使用了未注册的settings配置,应注册对应settings配置");
        }

        //加载战利品表
        ConfigurationSection dropSection = config.getConfigurationSection("Drops");
        if(dropSection != null){
            lootTable=  new LootTable(dropSection);
        }

        //加载AI配置
        List<Map<?, ?>> aiMapList = config.getMapList("AIGroup");
        for(Map<?, ?> aiMap : aiMapList){
            try {
                AIGroupConfig aiGroupConfig = new AIGroupConfig(aiMap);
                aiGroupConfigList.add(aiGroupConfig);
            }catch(IllegalArgumentException exception){
                MSLogger.error("怪物 {} 中的AI配置加载失败,第 {} 个配置", exception, monsterId, aiMapList.indexOf(aiMap));
            }
        }

        followRange = config.getInt("FollowRange", 64);

        loadInlineTriggerSkills(config.getStringList("Skills"));
    }

    /**
     * 加载带有 {@code ~触发器} 后缀的单行触发器技能。
     *
     * @param skillLines 技能文本列表
     */
    private void loadInlineTriggerSkills(List<String> skillLines) {
        for (String skillLine : skillLines) {
            int triggerIndex = skillLine.lastIndexOf('~');
            if (triggerIndex < 0) {
                continue;
            }
            String triggerKey = skillLine.substring(triggerIndex + 1).trim();
            TriggerType triggerType = TriggerType.parse(triggerKey);
            if (triggerType == null) {
                MSLogger.warn("怪物 {} 未支持的技能触发器 {}", monsterId, triggerKey);
                continue;
            }
            String parsedSkillLine = skillLine.substring(0, triggerIndex).trim();
            if (parsedSkillLine.isEmpty()) {
                MSLogger.warn("怪物 {} 触发器 {} 未配置技能内容", monsterId, triggerKey);
                continue;
            }
            triggerSkillConfigList.add(new TriggerSkillConfig(parsedSkillLine, triggerType));
        }
    }



    public static class AIGroupConfig {

        @Getter
        private final List<AISelectorConfig> targetSelectors = new ArrayList<>();
        @Getter
        private final List<AISelectorConfig> goalSelectors = new ArrayList<>();

        /**
         * 从配置 Map 中解析整个 AI 组
         * @param aiMap
         */
        public AIGroupConfig(Map<?, ?> aiMap){
            Object targetObj = aiMap.get("target_selectors");
            if(targetObj instanceof List<?> targetList){
                for(Object item : targetList){
                    if(item instanceof Map){
                        targetSelectors.add(new AISelectorConfig((Map<?, ?>) item));
                    }
                }
            }

            Object goalObj = aiMap.get("goal_selectors");
            if(goalObj instanceof List<?> goalList){
                for(Object item : goalList){
                    if(item instanceof Map){
                        goalSelectors.add(new AISelectorConfig((Map<?, ?>) item));
                    }
                }
            }
        }

    }


    public static class AISelectorConfig implements IMeta {
        @Getter
        private final String type;

        private final Map<String, Object> meta = new HashMap<>();

        public AISelectorConfig(Map<?, ?> configMap){
            //遍历并存入 meta
            for(Map.Entry<?, ?> entry : configMap.entrySet()) {
                String key = entry.getKey().toString();
                Object value = entry.getValue();
                meta.put(key, value);
            }
            type = getMetaString("type");
            if(this.type == null) {
                throw new IllegalArgumentException("AI配置中的type没有定义");
            }
        }

        /**
         * 获取原始数据存储的 Map。
         * <p>
         * 该 Map 中的值必须符合接口注释中定义的类型规则（基础类型、嵌套 Map、嵌套 List）。
         * 实现类应尽量返回不可修改的视图，以保证数据不被意外改变。
         * </p>
         *
         * @return 存储键值对的 Map
         */
        @Override
        public Map<String, Object> getMeta() {
            return meta;
        }
    }



}
