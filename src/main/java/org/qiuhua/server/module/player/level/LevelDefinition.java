package org.qiuhua.server.module.player.level;

import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.NavigableMap;

/**
 * 一个共享的等级规则定义，不保存任何玩家状态。
 */
public class LevelDefinition {
    @Getter
    private final String id;
    @Getter
    private final int baseLevel;
    private final NavigableMap<Integer, LevelExpData> levels = new java.util.TreeMap<>();

    /**
     * 从配置节点创建等级规则。
     * @param id 等级 ID
     * @param config 等级配置节点
     */
    public LevelDefinition(String id, ConfigurationSection config) {
        this.id = id;
        this.baseLevel = config.getInt("Base", 1);
        if(baseLevel < 1) throw new IllegalArgumentException("等级 " + id + " 的 Base 必须大于 0");
        ConfigurationSection levelSection = config.getConfigurationSection("Level");
        if(levelSection == null || levelSection.getKeys(false).isEmpty()) {
            throw new IllegalArgumentException("等级 " + id + " 至少需要一个 key 节点");
        }
        for(String levelKey : levelSection.getKeys(false)) {
            int level;
            try {
                level = Integer.parseInt(levelKey);
            }catch(NumberFormatException exception) {
                throw new IllegalArgumentException("等级 " + id + " 存在无效等级节点 " + levelKey, exception);
            }
            if(level < baseLevel) throw new IllegalArgumentException("等级 " + id + " 的关键等级不能低于 Base");
            ConfigurationSection levelConfig = levelSection.getConfigurationSection(levelKey);
            if(levelConfig == null) throw new IllegalArgumentException("等级 " + id + " 的节点 " + levelKey + " 无效");
            levels.put(level, new LevelExpData(levelConfig, level));
        }
    }


    /**
     * 获取不低于目标等级的规则节点。
     * @param level 目标等级
     * @return 规则节点，不存在更高等级时返回 null
     */
    public LevelExpData getLevelExpData(int level) {
        Integer key = levels.ceilingKey(level);
        return key == null ? null : levels.get(key);
    }
}
