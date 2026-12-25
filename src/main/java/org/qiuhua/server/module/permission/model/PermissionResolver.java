package org.qiuhua.server.module.permission.model;

import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * 权限解析器，把原始节点展开成可直接判定的结果。
 *
 * <p>解析分三步：</p>
 * <ol>
 *     <li>跳过已过期的节点</li>
 *     <li>把 {@code group.<名称>} 节点解析成组成员关系，递归合并组与父组的节点</li>
 *     <li>剩余节点按值分别进入生效集合与否定集合</li>
 * </ol>
 *
 * <p>继承使用访问集合防环，配置里出现 {@code a → b → a} 时会直接终止，
 * 不会栈溢出，也不会重复合并节点。</p>
 */
public final class PermissionResolver {

    /** 组成员关系节点前缀，例如 {@code group.vip}。 */
    private static final String GROUP_PREFIX = "group.";

    /**
     * 解析玩家权限。
     *
     * <p>玩家节点中 {@code group.<名称>} 且值为 true 的节点视为加入该组，
     * 值为 false 的节点不产生成员关系。组解析完成后，组节点与个人节点
     * 合并为最终的生效集合与否定集合。</p>
     *
     * @param user 待解析的玩家权限对象，不能为 null
     * @param groupSource 组查询函数，按名称返回组，找不到时返回 null
     */
    public static void resolve(PermissionUser user, Function<String, PermissionGroup> groupSource) {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(groupSource, "groupSource");

        Set<String> granted = new HashSet<>();
        Set<String> denied = new HashSet<>();
        Set<PermissionGroup> groups = new LinkedHashSet<>();

        for (Node node : user.data().toCollection()) {
            // 过期节点不再参与解析，等清理任务移除。
            if (node.hasExpired()) continue;

            String groupName = groupName(node);
            if (groupName != null) {
                // 值为 false 的组节点不表示成员关系，直接跳过。
                if (!node.isValue()) continue;

                PermissionGroup group = groupSource.apply(groupName);
                if (group == null) continue;

                // 先解析组自身，保证父组节点已经合并完成。
                group.recalculate(groupSource);
                // 共享组可能被其他玩家同时解析，合并时固定使用同一份成对快照。
                AbstractPermissionHolder.ResolvedPermissions resolved = group.resolvedPermissions();
                granted.addAll(resolved.granted());
                denied.addAll(resolved.denied());
                groups.add(group);
                // 父组也加入所属组集合，便于命令展示完整继承链。
                groups.addAll(group.getParents());
                continue;
            }

            (node.isValue() ? granted : denied).add(node.getKey());
        }

        user.applyResolved(granted, denied);
        user.setResolvedGroups(groups);
    }

    /**
     * 解析单个组，合并自身节点与全部父组节点。
     *
     * @param group 待解析的组，不能为 null
     * @param groupSource 组查询函数，按名称返回组，找不到时返回 null
     */
    public static void resolve(PermissionGroup group, Function<String, PermissionGroup> groupSource) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(groupSource, "groupSource");

        Set<String> granted = new HashSet<>();
        Set<String> denied = new HashSet<>();
        Set<PermissionGroup> parents = new LinkedHashSet<>();

        // 起始组也加入访问集合，父组链再次指回自己时直接终止。
        Set<String> visiting = new HashSet<>();
        visiting.add(group.getName());

        collect(group, groupSource, visiting, granted, denied, parents);

        group.applyResolved(granted, denied);
        group.setResolvedParents(parents);
    }

    /**
     * 收集单个组的节点，并递归处理父组。
     *
     * @param group 当前组
     * @param groupSource 组查询函数
     * @param visiting 已访问的组名称，用于防环
     * @param granted 生效集合
     * @param denied 否定集合
     * @param parents 父组收集结果
     */
    private static void collect(PermissionGroup group,
                                Function<String, PermissionGroup> groupSource,
                                Set<String> visiting,
                                Set<String> granted,
                                Set<String> denied,
                                Set<PermissionGroup> parents) {
        for (Node node : group.data().toCollection()) {
            if (node.hasExpired()) continue;

            String parentName = groupName(node);
            if (parentName != null) {
                // 配置里把组写成节点时同样视为继承关系。
                if (node.isValue()) {
                    collectByName(parentName, groupSource, visiting, granted, denied, parents);
                }
                continue;
            }

            (node.isValue() ? granted : denied).add(node.getKey());
        }

        for (String parentName : group.getParentNames()) {
            collectByName(parentName, groupSource, visiting, granted, denied, parents);
        }
    }

    /**
     * 按名称查找并收集父组。
     *
     * @param name 父组名称
     * @param groupSource 组查询函数
     * @param visiting 已访问的组名称
     * @param granted 生效集合
     * @param denied 否定集合
     * @param parents 父组收集结果
     */
    private static void collectByName(String name,
                                      Function<String, PermissionGroup> groupSource,
                                      Set<String> visiting,
                                      Set<String> granted,
                                      Set<String> denied,
                                      Set<PermissionGroup> parents) {
        // 访问集合同时承担防环与去重两个作用。
        if (!visiting.add(name)) return;

        PermissionGroup parent = groupSource.apply(name);
        if (parent == null) return;

        parents.add(parent);
        collect(parent, groupSource, visiting, granted, denied, parents);
    }

    /**
     * 提取组节点中的组名称。
     *
     * @param node 待检查的节点
     * @return 组名称；不是组节点时返回 null
     */
    private static @Nullable String groupName(Node node) {
        String key = node.getKey();
        if (key.length() <= GROUP_PREFIX.length() || !key.startsWith(GROUP_PREFIX)) return null;
        return key.substring(GROUP_PREFIX.length());
    }
}
