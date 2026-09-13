package org.qiuhua.server.module.itemlib.node;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Getter;

/**
 * 节点定义。
 */
public class NodeDefinition {

    /**
     * 节点标识。
     */
    @Getter
    private final String id;

    /**
     * 节点类型。
     */
    @Getter
    private final String type;

    /**
     * 节点配置数据。
     */
    @Getter
    private final Map<String, Object> values;

    /**
     * 创建节点定义。
     *
     * @param id 节点标识
     * @param type 节点类型
     * @param values 节点配置数据
     */
    public NodeDefinition(String id, String type, Map<String, Object> values) {
        this.id = id;
        this.type = type;
        this.values = copyMap(values);
    }

    /**
     * 判断是否为带类型节点。
     *
     * @return 是否为带类型节点
     */
    public boolean isTyped() {
        return type != null && !type.isEmpty();
    }

    /**
     * 获取纯文本节点内容。
     *
     * @return 文本内容
     */
    public String getTextValue() {
        return getString("value", "");
    }

    /**
     * 获取字符串配置值。
     *
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 字符串配置值
     */
    public String getString(String key, String defaultValue) {
        Object value = values.get(key);
        return value == null ? defaultValue : String.valueOf(value);
    }

    /**
     * 获取列表配置值。
     *
     * @param key 配置键
     * @return 列表配置值，不存在时返回空列表
     */
    public List<?> getList(String key) {
        Object value = values.get(key);
        return value instanceof List<?> list ? List.copyOf(list) : List.of();
    }

    /**
     * 获取整数配置值。
     *
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 整数配置值
     */
    public int getInt(String key, int defaultValue) {
        Object value = values.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? defaultValue : Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }

    /**
     * 获取布尔配置值。
     *
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 布尔配置值
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        Object value = values.get(key);
        return value instanceof Boolean bool ? bool : value == null ? defaultValue
                : Boolean.parseBoolean(String.valueOf(value));
    }

    private static Map<String, Object> copyMap(Map<String, Object> values) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (values != null) {
            values.forEach((key, value) -> result.put(key, copyValue(value)));
        }
        return Map.copyOf(result);
    }

    private static Object copyValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, nestedValue) -> result.put(String.valueOf(key), copyValue(nestedValue)));
            return Map.copyOf(result);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(NodeDefinition::copyValue).toList();
        }
        return value;
    }
}
