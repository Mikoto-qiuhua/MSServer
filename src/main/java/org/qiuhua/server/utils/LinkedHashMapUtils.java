package org.qiuhua.server.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

public class LinkedHashMapUtils {

    /**
     * 将指定key在LinkedHashMap中的顺序向上移动一位
     * @param map LinkedHashMap对象
     * @param key 需要移动的key
     * @return 是否成功移动
     */
    public static <K, V> boolean moveKeyUp(LinkedHashMap<K, V> map, K key) {
        if (map == null || !map.containsKey(key)) {
            return false;
        }

        List<K> keyList = new ArrayList<>(map.keySet());
        int index = keyList.indexOf(key);

        if (index <= 0) { // 已经在第一个位置
            return false;
        }

        // 交换key位置
        Collections.swap(keyList, index, index - 1);

        // 重新构建LinkedHashMap
        LinkedHashMap<K, V> newMap = new LinkedHashMap<>();
        for (K k : keyList) {
            newMap.put(k, map.get(k));
        }

        map.clear();
        map.putAll(newMap);
        return true;
    }

    /**
     * 将指定key在LinkedHashMap中的顺序向下移动一位
     * @param map LinkedHashMap对象
     * @param key 需要移动的key
     * @return 是否成功移动
     */
    public static <K, V> boolean moveKeyDown(LinkedHashMap<K, V> map, K key) {
        if (map == null || !map.containsKey(key)) {
            return false;
        }

        List<K> keyList = new ArrayList<>(map.keySet());
        int index = keyList.indexOf(key);

        if (index >= keyList.size() - 1) { // 已经在最后一个位置
            return false;
        }

        Collections.swap(keyList, index, index + 1);

        LinkedHashMap<K, V> newMap = new LinkedHashMap<>();
        for (K k : keyList) {
            newMap.put(k, map.get(k));
        }

        map.clear();
        map.putAll(newMap);
        return true;
    }

    /**
     * 将指定key移动到指定位置
     * @param map LinkedHashMap对象
     * @param key 需要移动的key
     * @param newIndex 新位置索引
     * @return 是否成功移动
     */
    public static <K, V> boolean moveKeyToPosition(LinkedHashMap<K, V> map, K key, int newIndex) {
        if (map == null || !map.containsKey(key)) {
            return false;
        }

        List<K> keyList = new ArrayList<>(map.keySet());
        int oldIndex = keyList.indexOf(key);

        if (oldIndex == newIndex) {
            return true;
        }

        if (newIndex < 0 || newIndex >= keyList.size()) {
            return false;
        }

        keyList.remove(oldIndex);
        keyList.add(newIndex, key);

        LinkedHashMap<K, V> newMap = new LinkedHashMap<>();
        for (K k : keyList) {
            newMap.put(k, map.get(k));
        }

        map.clear();
        map.putAll(newMap);
        return true;
    }

    /**
     * 获取 LinkedHashMap 中指定 key 的下一个元素（循环获取）
     * @param map LinkedHashMap 对象
     * @param currentKey 当前 key
     * @return 下一个元素的值，如果 map 为空或 key 不存在则返回 null
     */
    public static <K, V> V getNextValue(LinkedHashMap<K, V> map, K currentKey) {
        if (map == null || map.isEmpty() || !map.containsKey(currentKey)) {
            return null;
        }

        List<K> keyList = new ArrayList<>(map.keySet());
        int currentIndex = keyList.indexOf(currentKey);
        int nextIndex = (currentIndex + 1) % keyList.size();

        return map.get(keyList.get(nextIndex));
    }



}
