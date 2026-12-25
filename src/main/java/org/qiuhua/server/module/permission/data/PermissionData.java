package org.qiuhua.server.module.permission.data;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.permission.model.Node;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 权限数据的持久化载体。
 *
 * <p>只保存与存储相关的字段，不参与判定：节点在落库前会转换为
 * {@link NodeRecord}，避免把 {@link Instant} 之类的运行时类型交给 Gson。</p>
 *
 * <p>该类同时用于 Redis 缓存与 SQL 读写，因此保留无参构造函数供反序列化使用。</p>
 */
public final class PermissionData {

    /**
     * 节点列表
     */
    @Setter @Getter
    private List<NodeRecord> nodes = new ArrayList<>();

    /**
     * 反序列化用构造函数。
     */
    public PermissionData() {
    }

    /**
     * 从运行时节点构建持久化数据。
     *
     * @param nodes 节点集合，允许为 null
     * @return 持久化数据
     */
    public static PermissionData of(Collection<Node> nodes) {
        PermissionData data = new PermissionData();
        if (nodes != null) {
            for (Node node : nodes) {
                //跳过管理员组 管理员组不能被保存
                if(node.getKey().equals("group.admin")) {continue;}
                data.nodes.add(NodeRecord.from(node));
            }
        }
        return data;
    }

    /**
     * 判断是否存在持久化节点。
     *
     * @return 没有任何节点时返回 true
     */
    public boolean isEmpty() {
        return nodes == null || nodes.isEmpty();
    }

    /**
     * 转换为运行时节点列表。
     *
     * @return 节点列表，非法记录会被跳过
     */
    public List<Node> toNodes() {
        if (nodes == null || nodes.isEmpty()) return List.of();

        List<Node> result = new ArrayList<>(nodes.size());
        for (NodeRecord record : nodes) {
            if (record == null || record.key == null || record.key.isBlank()) continue;
            //管理员组无法被加载
            if(record.key.equals("group.admin")) continue;

            Node.Builder builder = Node.builder(record.key).value(record.value);
            if(record.expiry != null) {
                builder.expiry(Instant.ofEpochMilli(record.expiry));
            }
            result.add(builder.build());
        }
        return result;
    }

    /**
     * 节点持久化记录。
     *
     * <p>过期时间使用毫秒时间戳，{@code null} 表示永久有效。</p>
     */
    public static final class NodeRecord {

        /**
         *  获取权限键。
         */
        @Getter
        private String key;

        /**
         * 节点值
         */
        @Getter
        private boolean value = true;

        /**
         * 过期时间戳，null 表示永久
         */
        @Getter
        private @Nullable Long expiry;


        /**
         * 创建节点记录。
         *
         * @param key 权限键
         * @param value 节点值
         * @param expiry 过期时间戳，null 表示永久
         */
        public NodeRecord(String key, boolean value, @Nullable Long expiry) {
            this.key = key;
            this.value = value;
            this.expiry = expiry;
        }

        /**
         * 从运行时节点构建记录。
         *
         * @param node 运行时节点
         * @return 持久化记录
         */
        public static NodeRecord from(Node node) {
            Long expiry = node.getExpiry() == null ? null : node.getExpiry().toEpochMilli();
            return new NodeRecord(node.getKey(), node.isValue(), expiry);
        }

    }
}
