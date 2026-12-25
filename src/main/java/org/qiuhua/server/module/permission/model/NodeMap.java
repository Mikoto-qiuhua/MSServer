package org.qiuhua.server.module.permission.model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 节点容器，负责保存 {@link PermissionUser} 或 {@link PermissionGroup} 的原始节点。
 *
 * <p>去重规则：以「键 + 值」为唯一标识。同一个键可以同时存在授予与否定两条节点，
 * 重复添加相同键值的节点视为覆盖（用于更新过期时间）。</p>
 *
 * <p>线程安全：所有读写方法均加锁。{@link #toCollection()} 返回不可变快照，
 * 调用方可以安全地在异步线程遍历，不会影响容器后续变更。</p>
 */
public final class NodeMap {

    /** 内部存储，保持插入顺序，便于命令按录入顺序展示。 */
    private final Map<NodeKey, Node> nodes = new LinkedHashMap<>();

    /**
     * 添加单个节点。
     *
     * @param node 待添加节点，不能为 null
     * @return 当前容器，便于链式调用
     */
    public synchronized NodeMap add(Node node) {
        Objects.requireNonNull(node, "node");
        nodes.put(new NodeKey(node.getKey(), node.isValue()), node);
        return this;
    }

    /**
     * 批量添加节点。
     *
     * @param nodes 待添加节点集合，null 或空集合时不做任何操作
     * @return 当前容器，便于链式调用
     */
    public synchronized NodeMap addAll(Collection<Node> nodes) {
        if (nodes == null || nodes.isEmpty()) return this;
        for (Node node : nodes) add(node);
        return this;
    }

    /**
     * 移除节点。
     *
     * <p>只按「键 + 值」匹配，忽略过期时间。因此可以用
     * {@code Node.builder("group.vip").build()} 移除任意期限的同名节点。</p>
     *
     * @param node 待移除节点，不能为 null
     * @return 当前容器，便于链式调用
     */
    public synchronized NodeMap remove(Node node) {
        Objects.requireNonNull(node, "node");
        nodes.remove(new NodeKey(node.getKey(), node.isValue()));
        return this;
    }

    /**
     * 清空全部节点。
     */
    public synchronized void clear() {
        nodes.clear();
    }

    /**
     * 获取当前全部节点的不可变快照。
     *
     * @return 节点列表，顺序与添加顺序一致
     */
    public synchronized List<Node> toCollection() {
        return List.copyOf(nodes.values());
    }

    /**
     * 获取节点数量。
     *
     * @return 当前节点数量
     */
    public synchronized int size() {
        return nodes.size();
    }

    /**
     * 判断容器是否为空。
     *
     * @return 没有节点时返回 true
     */
    public synchronized boolean isEmpty() {
        return nodes.isEmpty();
    }

    /**
     * 节点去重键，只包含权限键与节点值。
     *
     * @param key 权限键
     * @param value 节点值
     */
    private record NodeKey(String key, boolean value) {
    }
}
