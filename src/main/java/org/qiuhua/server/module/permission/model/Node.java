package org.qiuhua.server.module.permission.model;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * 权限节点，权限系统的最小数据单位。
 *
 * <p>一个节点由三部分组成：</p>
 * <ul>
 *     <li>键：点分格式的权限标识，例如 {@code command.fly}、{@code group.vip}</li>
 *     <li>值：{@code true} 表示授予，{@code false} 表示否定</li>
 *     <li>过期时间：{@code null} 表示永久有效，否则为绝对时间戳</li>
 * </ul>
 *
 * <p>节点实例不可变，统一通过 {@link #builder(String)} 创建。相等性比较同时考虑
 * 键、值与过期时间；如果只关心「同一个权限」，应使用键与值组合判断，
 * 参见 {@link NodeMap#remove(Node)}。</p>
 */
public final class Node {

    /**
     * 权限键
     */
    @Getter
    private final String key;

    /**
     * 节点值，true 授予、false 否定。
     */
    @Getter
    private final boolean value;

    /**
     * 过期时间，null 表示永久有效。
     */
    @Getter
    private final @Nullable Instant expiry;

    /** 预先计算并缓存的哈希值，节点不可变因此可以安全缓存。 */
    private final int hashCode;

    private Node(String key, boolean value, @Nullable Instant expiry) {
        this.key = key;
        this.value = value;
        this.expiry = expiry;
        this.hashCode = Objects.hash(key, value, expiry);
    }

    /**
     * 创建节点构建器。
     *
     * @param key 权限键，不能为空白
     * @return 节点构建器
     * @throws IllegalArgumentException 键为 null 或只包含空白字符
     */
    public static Builder builder(String key) {
        return new Builder(key);
    }

    /**
     * 判断节点是否设置了过期时间。
     *
     * @return 设置了过期时间时返回 true
     */
    public boolean hasExpiry() {
        return expiry != null;
    }


    /**
     * 判断节点当前是否已经过期。
     *
     * <p>恰好等于过期时间的瞬间视为已过期，避免出现「已到点但仍生效」的边界。</p>
     *
     * @return 已过期返回 true
     */
    public boolean hasExpired() {
        return expiry != null && !expiry.isAfter(Instant.now());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Node other)) return false;
        return value == other.value
                && key.equals(other.key)
                && Objects.equals(expiry, other.expiry);
    }

    @Override
    public int hashCode() {
        return hashCode;
    }

    @Override
    public String toString() {
        return "Node{key=" + key + ", value=" + value + ", expiry=" + expiry + "}";
    }

    /**
     * 节点构建器。
     *
     * <p>默认值：{@code value} 为 true，无过期时间。</p>
     */
    public static final class Builder {

        private final String key;
        private boolean value = true;
        private @Nullable Instant expiry = null;

        private Builder(String key) {
            if (key == null || key.isBlank()) {
                throw new IllegalArgumentException("权限键不能为空");
            }
            this.key = key;
        }

        /**
         * 设置节点值。
         *
         * @param value true 授予，false 否定
         * @return 当前构建器
         */
        public Builder value(boolean value) {
            this.value = value;
            return this;
        }

        /**
         * 设置绝对过期时间。
         *
         * @param expiry 过期时间，传 null 表示永久有效
         * @return 当前构建器
         */
        public Builder expiry(@Nullable Instant expiry) {
            this.expiry = expiry;
            return this;
        }

        /**
         * 设置相对过期时间，从当前时刻开始计算。
         *
         * @param duration 有效时长，不能为负数
         * @return 当前构建器
         * @throws IllegalArgumentException 时长为负数
         */
        public Builder expiry(Duration duration) {
            Objects.requireNonNull(duration, "duration");
            if (duration.isNegative()) {
                throw new IllegalArgumentException("有效时长不能为负数");
            }
            this.expiry = Instant.now().plus(duration);
            return this;
        }

        /**
         * 构建节点实例。
         *
         * @return 不可变的权限节点
         */
        public Node build() {
            return new Node(key, value, expiry);
        }
    }
}
