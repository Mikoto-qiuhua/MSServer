package org.qiuhua.server.module.player.data;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 玩家核心数据的持久化 DTO，供 SQL 和 Redis 共用。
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

    /** 货币余额，键为货币 ID。旧 Redis 快照缺少此字段时为 null。 */
    private Map<String, Long> currencyDataMap;

    /** 自定义持久化数据，保存值的原始类型。旧 Redis 快照缺少此字段时为 null。 */
    private Map<String, PersistentEntry> persistentDataMap;

    /** 使用空的货币和自定义数据构造玩家快照。 */
    public PlayerData(Map<String, LevelEntry> levelDataMap, Map<String, String> slotDataMap,
                      Map<Integer, String> inventoryDataMap, float health, double magic) {
        this(levelDataMap, slotDataMap, inventoryDataMap, health, magic, new HashMap<>(), new HashMap<>());
    }

    /** 自定义值以类型和字符串保存，避免 JSON 数字丢失 Java 类型或 long 精度。 */
    public record PersistentEntry(PersistentType type, String value) {
        public PersistentEntry {
            Objects.requireNonNull(type, "持久化数据缺少类型");
            Objects.requireNonNull(value, "持久化数据缺少值");
        }

        /** 将容器支持的值转换为持久化格式。 */
        public static PersistentEntry fromValue(Object value) {
            return switch (value) {
                case String text -> new PersistentEntry(PersistentType.STRING, text);
                case Boolean flag -> new PersistentEntry(PersistentType.BOOLEAN, flag.toString());
                case Integer number -> new PersistentEntry(PersistentType.INTEGER, number.toString());
                case Long number -> new PersistentEntry(PersistentType.LONG, number.toString());
                case Double number -> new PersistentEntry(PersistentType.DOUBLE, number.toString());
                default -> throw new IllegalArgumentException("不支持的持久化数据类型: " + value.getClass().getName());
            };
        }

        /** 将持久化值恢复为写入时的 Java 类型。 */
        public Object toValue() {
            return switch (type) {
                case STRING -> value;
                case BOOLEAN -> switch (value) {
                    case "true" -> true;
                    case "false" -> false;
                    default -> throw new IllegalArgumentException("无效的持久化布尔值: " + value);
                };
                case INTEGER -> Integer.valueOf(value);
                case LONG -> Long.valueOf(value);
                case DOUBLE -> Double.valueOf(value);
            };
        }
    }

    /** 自定义持久化值在 SQL 和 Redis 中使用的类型标记。 */
    public enum PersistentType {
        STRING, BOOLEAN, INTEGER, LONG, DOUBLE
    }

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