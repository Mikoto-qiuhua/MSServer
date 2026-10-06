package org.qiuhua.server.base.trigger;

import lombok.Getter;
import org.qiuhua.server.base.trigger.listener.TriggerListener;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 触发器类型。
 * <p>
 * 一个 TriggerChannel 实例代表一种"事件通道"，例如"受到伤害"、"死亡"、"tick"。
 * 内部维护一个 id -> 监听器 的映射，并支持按 weight（权重）决定监听器的执行顺序。
 * <p>
 * 设计要点：
 * <ul>
 *     <li>写入（register / unregister / clear）只操作 ConcurrentHashMap，O(1)。</li>
 *     <li>排序被推迟到 trigger 时才做，并用 sortedCache 缓存排序结果。</li>
 *     <li>只有当监听器集合发生变更时，缓存才会失效，下次 trigger 时重新排序。</li>
 * </ul>
 * 这样在"写少读多"的场景（装备变化才注册、受伤时高频触发）下性能最优。
 *
 * @param <T> 事件上下文类型，例如 DamageTakenContext
 */
public class TriggerChannel<T> {

    static {
        new TriggerListener();
    }



    /** 事件名称，例如 "damage_taken"，用于调试和日志 */
    @Getter
    private final TriggerType triggerType;

    /**
     * 单条监听记录。
     *
     * @param weight   权重，越小越先执行
     * @param id       监听器唯一标识，用于覆盖注册与精确卸载
     * @param listener 回调逻辑
     * @param <T>      事件上下文类型
     */
    private record Entry<T>(int weight, String id, Consumer<T> listener) {}

    /**
     * 主存储：id -> Entry。
     * 使用 ConcurrentHashMap 保证增删改都是 O(1)，且线程安全。
     */
    private final ConcurrentHashMap<String, Entry<T>> map = new ConcurrentHashMap<>();

    /**
     * 排序后的监听器快照缓存。
     * <ul>
     *     <li>为 null 表示缓存已失效，下次 trigger 需要重建。</li>
     *     <li>volatile 保证多线程下能看到最新值（最坏情况也只是重复排一次序）。</li>
     * </ul>
     */
    private volatile Entry<T>[] sortedCache = null;

    /**
     * 构造一个触发器类型。
     *
     * @param triggerType 事件名称，例如 "damage_taken"
     */
    @SuppressWarnings("unchecked")
    public TriggerChannel(TriggerType triggerType) {
        this.triggerType = triggerType;
    }

    /**
     * 注册监听器（带权重）。
     * <p>
     * 若 id 已存在，会直接覆盖旧监听器。
     * 注册后会使排序缓存失效，下次 trigger 时重新排序。
     *
     * @param id       监听器唯一标识，例如 "equip:fire_armor"
     * @param listener 回调
     * @param weight   权重，越小越先执行
     */
    public void register(String id, Consumer<T> listener, int weight) {
        map.put(id, new Entry<>(weight, id, listener));
        sortedCache = null; // 缓存失效
    }

    /**
     * 注册监听器（默认权重 0，等价于 NORMAL）。
     *
     * @param id       监听器唯一标识
     * @param listener 回调
     */
    public void register(String id, Consumer<T> listener) {
        register(id, listener, 0);
    }

    /**
     * 取消指定 id 的监听器。
     * 若该 id 不存在则什么也不做。
     *
     * @param id 监听器唯一标识
     */
    public void unregister(String id) {
        if (map.remove(id) != null) {
            sortedCache = null; // 只有真的移除了才失效缓存
        }
    }

    /**
     * 清空所有监听器。
     * 常用于玩家装备刷新时全量重建监听器列表。
     */
    public void clear() {
        map.clear();
        sortedCache = null;
    }

    /**
     * 触发事件：按 weight 升序依次执行所有监听器。
     * <p>
     * 性能要点：
     * <ul>
     *     <li>若缓存有效，直接遍历快照数组，无排序、无锁。</li>
     *     <li>若缓存失效，则先重建（一次排序），再遍历。</li>
     * </ul>
     *
     * @param event 事件上下文
     */
    public void trigger(T event) {
        if(map.isEmpty()) return;
        Entry<T>[] cache = sortedCache;
        if (cache == null) {
            cache = rebuildCache();
        }
        for (Entry<T> e : cache) {
            e.listener().accept(event);
        }
    }

    /**
     * 重建排序缓存。
     * <p>
     * 从 map 拷贝当前所有 Entry，按 weight 升序排序，并写回 sortedCache。
     * 由于 sortedCache 是 volatile 的，重建过程中即使有其他线程
     * 触发 register/unregister，也只是造成一次多余的排序，不影响正确性。
     *
     * @return 排序后的 Entry 数组
     */
    @SuppressWarnings("unchecked")
    private Entry<T>[] rebuildCache() {
        Entry<T>[] arr = map.values().toArray(new Entry[0]);
        Arrays.sort(arr, Comparator.comparingInt(Entry::weight));
        sortedCache = arr;
        return arr;
    }

    @Override
    public String toString() {
        return "TriggerChannel{" + triggerType + "}";
    }
}