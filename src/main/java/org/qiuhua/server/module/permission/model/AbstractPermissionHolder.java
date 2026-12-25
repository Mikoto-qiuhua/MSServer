package org.qiuhua.server.module.permission.model;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 权限持有者基类，为玩家与组提供统一的节点容器和判定能力。
 *
 * <p>职责划分：</p>
 * <ul>
 *     <li>持有原始节点 {@link NodeMap}，即持久化的内容</li>
 *     <li>持有解析结果 {@code granted} / {@code denied}，用于快速判定</li>
 *     <li>提供通配符逐级回退的 {@link #hasPermission(String)}</li>
 * </ul>
 *
 * <p>解析结果由 {@link PermissionResolver} 统一填充，判定时否定优先：
 * 只要命中 {@code denied} 就返回 false，不会再去查 {@code granted}。</p>
 *
 * <p>线程安全：解析结果整体替换为不可变集合，判定方法可跨线程调用。</p>
 */
public abstract class AbstractPermissionHolder {

    /** 原始节点容器，持久化的就是这里的节点。 */
    private final NodeMap nodes = new NodeMap();

    /** 授权与否定组成同一份不可变快照，通过一次 volatile 写入整体发布。 */
    private volatile ResolvedPermissions resolved =
            new ResolvedPermissions(Collections.emptySet(), Collections.emptySet());

    /**
     * 获取原始节点容器。
     *
     * @return 节点容器，可直接增删节点
     */
    public final NodeMap data() {
        return nodes;
    }

    /**
     * 获取解析后的生效权限键集合。
     *
     * @return 不可变集合，未解析时为空集合
     */
    public final Set<String> getGranted() {
        return resolved.granted();
    }

    /**
     * 获取解析后的否定权限键集合。
     *
     * @return 不可变集合，未解析时为空集合
     */
    public final Set<String> getDenied() {
        return resolved.denied();
    }

    /**
     * 判断是否拥有指定权限。
     *
     * <p>匹配顺序：精确匹配 → {@code a.b.*} → {@code a.*} → {@code *}。
     * 否定集合优先，命中即返回 false。</p>
     *
     * @param permission 权限键，例如 {@code command.fly}
     * @return 拥有该权限返回 true
     */
    public final boolean hasPermission(@Nullable String permission) {
        if (permission == null || permission.isBlank()) return false;
        // 一次判定只读取一次快照引用，使授权与否定始终来自同一次解析。
        ResolvedPermissions current = resolved;
        if (matches(current.denied(), permission)) return false;
        return matches(current.granted(), permission);
    }

    /**
     * 用解析结果替换当前的判定快照。
     *
     * <p>仅由 {@link PermissionResolver} 在包内调用，外部应通过重新解析来更新，
     * 不要直接修改判定结果。</p>
     *
     * @param granted 生效的权限键
     * @param denied 否定的权限键
     */
    final void applyResolved(Collection<String> granted, Collection<String> denied) {
        resolved = new ResolvedPermissions(immutableCopy(granted), immutableCopy(denied));
    }

    /** 获取同一次解析的成对结果，供解析器合并组权限时使用。 */
    final ResolvedPermissions resolvedPermissions() {
        return resolved;
    }

    /** 仅在包内传递，两个集合均由发布入口复制为不可变集合。 */
    record ResolvedPermissions(Set<String> granted, Set<String> denied) {
    }

    /**
     * 复制为不可变集合并保持插入顺序，便于命令展示。
     *
     * @param source 来源集合，允许为 null
     * @return 不可变集合
     */
    private static Set<String> immutableCopy(Collection<String> source) {
        if (source == null || source.isEmpty()) return Collections.emptySet();
        return Collections.unmodifiableSet(new LinkedHashSet<>(source));
    }

    /**
     * 判断目标权限是否命中集合中的某个键，支持通配符逐级回退。
     *
     * @param source 权限键集合
     * @param permission 待判断的权限键
     * @return 命中返回 true
     */
    private static boolean matches(Set<String> source, String permission) {
        if (source.isEmpty()) return false;
        // 全局通配符直接命中，避免继续拆分。
        if (source.contains("*")) return true;
        if (source.contains(permission)) return true;

        String current = permission;
        while (true) {
            int index = current.lastIndexOf('.');
            // 已经没有更上一级时结束，避免产生空前缀的通配符。
            if (index <= 0) return false;
            current = current.substring(0, index);
            if (source.contains(current + ".*")) return true;
        }
    }
}
