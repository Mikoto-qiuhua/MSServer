package org.qiuhua.server.module.player.data;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

/**
 * 玩家核心数据的持久化 DTO，包含等级数据、槽位数据、背包物品、生命值和当前魔力值。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PlayerData {

    /** 等级数据，key 为等级 ID，value 为等级状态 */
    private Map<String, LevelEntry> levelDataMap = new HashMap<>();

    /** 槽位数据，key 为槽位 ID，value 为序列化后的物品 JSON */
    private Map<String, String> slotDataMap = new HashMap<>();

    /** 玩家背包物品，key 为原版背包可用槽位，排除已配置的装备映射槽位 */
    private Map<Integer, String> inventoryDataMap = new HashMap<>();

    /** 玩家当前生命值 */
    private float health;

    /** 玩家当前魔力值 */
    private double magic;

    /**
     * 单个等级的持久化状态。
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LevelEntry {
        /** 等级 ID */
        private String levelId;
        /** 当前等级 */
        private int level;
        /** 当前经验 */
        private int exp;
    }
}