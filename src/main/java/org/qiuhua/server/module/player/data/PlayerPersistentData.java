package org.qiuhua.server.module.player.data;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * 玩家自定义持久化数据的内存容器。SQL 和 Redis 的读写由玩家数据模块负责。
 * 与技能和占位符使用的临时元数据独立；每个玩家实例拥有一个初始为空的容器。
 * <p>
 * 业务写入在玩家的 tick 线程执行，数据库线程可以安全地提取快照或在登录加载时恢复数据。
 * 快照创建后不再随容器变化。
 */
public final class PlayerPersistentData {

    /** 内部存储，仅通过本类的方法访问，避免绕过键和值的校验。 */
    private final HashMap<String, Object> values = new HashMap<>();

    /**
     * 按键读取数据，保留写入时的值类型。
     *
     * @param key 非空白键，按原样匹配，区分大小写
     * @return 已存储的值；键不存在时返回 {@code null}
     * @throws IllegalArgumentException 键为 {@code null}、空字符串或只含空白字符
     */
    @Nullable
    public synchronized Object get(String key) {
        validateKey(key);
        return values.get(key);
    }

    /**
     * 写入或覆盖指定键的值。仅支持 {@link String}、{@link Boolean}、{@link Integer}、
     * {@link Long} 和有限的 {@link Double}，不做隐式类型转换，也不接受 {@code null}。
     * 校验失败时不会修改原有数据；删除请使用 {@link #remove(String)}。
     *
     * @param key 非空白键，按原样保存，区分大小写
     * @param value 要存储的基础类型值
     * @throws IllegalArgumentException 键无效，或值为空、类型不受支持、浮点值为 NaN 或无穷大
     */
    public synchronized void set(String key, Object value) {
        validateEntry(key, value);
        values.put(key, value);
    }

    /**
     * 删除指定键。键不存在时不修改数据。
     *
     * @param key 非空白键，按原样匹配，区分大小写
     * @throws IllegalArgumentException 键为 {@code null}、空字符串或只含空白字符
     */
    public synchronized void remove(String key) {
        validateKey(key);
        values.remove(key);
    }

    /**
     * 获取当前数据的只读副本。支持的键和值都是不可变对象，无需逐个深拷贝；
     * 容器的后续写入或删除不会影响已创建的快照，快照也不保证迭代顺序。
     *
     * @return 可传递给异步任务的不可修改快照
     */
    public synchronized Map<String, Object> snapshot() {
        return Map.copyOf(values);
    }

    /**
     * 原子替换登录加载的全部自定义数据，校验失败时保留原有数据。
     * @param snapshot 持久化快照
     */
    public synchronized void restoreSnapshot(Map<String, Object> snapshot) {
        snapshot.forEach(PlayerPersistentData::validateEntry);
        values.clear();
        values.putAll(snapshot);
    }

    private static void validateEntry(String key, Object value) {
        validateKey(key);
        if (value == null) {
            throw new IllegalArgumentException("持久化数据的值不能为 null，请使用 remove 删除键");
        }
        if (value instanceof Double number) {
            if (!Double.isFinite(number)) {
                throw new IllegalArgumentException("持久化数据的 Double 值必须有限，键: " + key);
            }
        } else if (!(value instanceof String || value instanceof Boolean || value instanceof Integer || value instanceof Long)) {
            throw new IllegalArgumentException("不支持的持久化数据类型，键: " + key + "，类型: " + value.getClass().getName());
        }
    }

    private static void validateKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("持久化数据的键不能为空或只含空白字符");
        }
    }
}
