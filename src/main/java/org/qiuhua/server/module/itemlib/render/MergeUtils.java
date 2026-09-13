package org.qiuhua.server.module.itemlib.render;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 双份存储（默认值 + 覆盖值）与物品实际值的合并工具。
 */
public final class MergeUtils {

    private MergeUtils() {
    }

    /**
     * 合并结果容器。
     */
    public static class MergeResult {

        private final Map<String, Object> actual = new LinkedHashMap<>();
        private final Map<String, Object> external = new LinkedHashMap<>();

        /**
         * 获取合并后的实际值。
         *
         * @return 合并后的实际值
         */
        public Map<String, Object> getActual() {
            return actual;
        }

        /**
         * 获取更新后的外部覆盖值。
         *
         * @return 更新后的外部覆盖值
         */
        public Map<String, Object> getExternal() {
            return external;
        }
    }

    /**
     * 合并结构化默认值、外部覆盖值与物品实际值。
     *
     * <p>reset 为 true 时清空外部数据并按新配置重建；否则外部覆盖优先，
     * 配置删除键同步删除（含外部覆盖）。</p>
     *
     * @param oldDefaults 旧默认值（配置管理范围）
     * @param newDefaults 新配置解析值
     * @param oldExternal 旧外部覆盖值
     * @param oldActual 物品当前实际值
     * @param reset 是否重置外部数据
     * @return 合并结果
     */
    @SuppressWarnings("unchecked")
    public static MergeResult mergeStructured(Map<String, Object> oldDefaults, Map<String, Object> newDefaults,
                                              Map<String, Object> oldExternal, Map<String, Object> oldActual,
                                              boolean reset) {
        MergeResult result = new MergeResult();
        Map<String, Object> actual = new LinkedHashMap<>(oldActual == null ? Map.of() : oldActual);
        Map<String, Object> external = new LinkedHashMap<>(oldExternal == null ? Map.of() : oldExternal);
        if (reset) {
            // 清空全部外部覆盖值，物品实际值完全按新配置重建（外部新增键一并清除）
            result.getActual().putAll(newDefaults);
            result.getExternal().putAll(Map.of());
            return result;
        }
        for (String key : new ArrayList<>(actual.keySet())) {
            if (oldDefaults.containsKey(key) && !newDefaults.containsKey(key)) {
                actual.remove(key);
                external.remove(key);
            }
        }
        for (Map.Entry<String, Object> entry : newDefaults.entrySet()) {
            String key = entry.getKey();
            Object newValue = entry.getValue();
            Object externalValue = external.get(key);
            if (externalValue != null) {
                if (externalValue instanceof Map && newValue instanceof Map
                        && actual.get(key) instanceof Map) {
                    actual.put(key, mergeNestedMap((Map<String, Object>) newValue,
                            oldDefaults.get(key) instanceof Map ? (Map<String, Object>) oldDefaults.get(key) : Map.of(),
                            (Map<String, Object>) externalValue, (Map<String, Object>) actual.get(key)));
                }else {
                    actual.put(key, externalValue);
                }
            }else {
                actual.put(key, newValue);
            }
        }
        for (Map.Entry<String, Object> entry : external.entrySet()) {
            String key = entry.getKey();
            if (!oldDefaults.containsKey(key) && !newDefaults.containsKey(key)) {
                actual.put(key, entry.getValue());
            }
        }
        result.getActual().putAll(actual);
        result.getExternal().putAll(external);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mergeNestedMap(Map<String, Object> newMap, Map<String, Object> oldMap,
                                                      Map<String, Object> externalMap, Map<String, Object> actualMap) {
        Map<String, Object> result = new LinkedHashMap<>(actualMap);
        for (String key : new ArrayList<>(result.keySet())) {
            if (oldMap.containsKey(key) && !newMap.containsKey(key)) {
                result.remove(key);
            }
        }
        for (Map.Entry<String, Object> entry : newMap.entrySet()) {
            String key = entry.getKey();
            Object newValue = entry.getValue();
            Object extValue = externalMap.get(key);
            if (extValue != null) {
                if (extValue instanceof Map && newValue instanceof Map && result.get(key) instanceof Map) {
                    result.put(key, mergeNestedMap((Map<String, Object>) newValue,
                            oldMap.get(key) instanceof Map ? (Map<String, Object>) oldMap.get(key) : Map.of(),
                            (Map<String, Object>) extValue, (Map<String, Object>) result.get(key)));
                }else {
                    result.put(key, extValue);
                }
            }else {
                result.put(key, newValue);
            }
        }
        return result;
    }
}
