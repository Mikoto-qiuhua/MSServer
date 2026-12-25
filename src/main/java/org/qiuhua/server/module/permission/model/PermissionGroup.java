package org.qiuhua.server.module.permission.model;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * 权限组，组与组之间支持单继承以上的父组关系。
 *
 * <p>组本身也是权限持有者，拥有自己的节点列表；父组关系单独保存，
 * 解析时会把父组的节点一并合并进来，因此子组自动获得父组的全部权限。</p>
 *
 * <p>组只在启动或重载时由配置构建，运行期视为只读对象；
 * 修改组定义请编辑 {@code permission/groups.yml} 后重载。</p>
 *
 * <p>注意：{@link #hasPermission(String)} 依赖解析结果，直接调用前需要先执行
 * {@link #recalculate(Function)}；用户解析过程中会自动完成这一步。</p>
 */
public final class PermissionGroup extends AbstractPermissionHolder {

    /** 组名称，全局唯一，对应 {@code group.<名称>} 节点。 */
    private final String name;

    /** 组权重，仅用于展示与排序，不影响权限合并结果。 */
    private final int weight;

    /** 父组名称，来自配置文件，保持配置顺序。 */
    private final Set<String> parentNames;

    /** 解析结果：全部父组，包含多级继承。 */
    private volatile Set<PermissionGroup> parents = Collections.emptySet();

    /**
     * 创建权限组。
     *
     * @param name 组名称，不能为空白
     * @param weight 组权重
     * @param parentNames 父组名称集合，允许为 null 或空
     */
    public PermissionGroup(String name, int weight, Collection<String> parentNames) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("组名称不能为空");
        }
        this.name = name;
        this.weight = weight;
        this.parentNames = parentNames == null || parentNames.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<>(parentNames));
    }

    /**
     * 获取组名称。
     *
     * @return 组名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取组权重。
     *
     * @return 权重值，数值越大表示级别越高
     */
    public int getWeight() {
        return weight;
    }

    /**
     * 获取配置中声明的父组名称。
     *
     * @return 不可变集合，未配置父组时为空集合
     */
    public Set<String> getParentNames() {
        return parentNames;
    }

    /**
     * 获取解析后的全部父组。
     *
     * @return 不可变集合，包含直接父组与多级继承的祖先组；未解析时为空集合
     */
    public Set<PermissionGroup> getParents() {
        return parents;
    }

    /**
     * 重新解析组的权限，合并自身节点与全部父组节点。
     *
     * @param groupSource 组查询函数，按名称返回组，找不到时返回 null
     */
    public void recalculate(Function<String, PermissionGroup> groupSource) {
        PermissionResolver.resolve(this, groupSource);
    }

    /**
     * 替换父组解析结果。
     *
     * <p>仅供 {@link PermissionResolver} 在包内调用。</p>
     *
     * @param parents 解析出的父组集合
     */
    void setResolvedParents(Collection<PermissionGroup> parents) {
        if (parents == null || parents.isEmpty()) {
            this.parents = Collections.emptySet();
            return;
        }
        this.parents = Collections.unmodifiableSet(new LinkedHashSet<>(parents));
    }

    /**
     * 判断两个组是否同名。
     *
     * @param obj 对比对象
     * @return 名称相同时返回 true
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PermissionGroup other)) return false;
        return name.equals(other.name);
    }

    /**
     * 使用名称作为哈希值，保证组在集合中按名称去重。
     *
     * @return 名称的哈希值
     */
    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        return "PermissionGroup{name=" + name + ", weight=" + weight + "}";
    }
}
