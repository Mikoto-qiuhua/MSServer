package org.qiuhua.server.module.permission.model;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * 玩家权限对象，在线与离线共用同一套模型。
 *
 * <p>在线时由 {@code RPGPlayer} 持有，离线时由 {@code PermissionManager} 临时创建，
 * 两者在结构上没有区别，因此判定逻辑只需要维护一份。</p>
 *
 * <p>对象本身只保存数据，不负责持久化。加载与保存由数据模块和管理器负责。</p>
 */
public final class PermissionUser extends AbstractPermissionHolder {



    /**
     * 解析结果 所属的组 包含直接加入的组与通过父组继承到的组。
     */
    private Set<PermissionGroup> groups = Collections.emptySet();

    /**
     * 创建权限用户。

     */
    public PermissionUser() {
    }


    /**
     * 获取解析后的所属组。
     *
     * @return 不可变集合，包含直接加入的组与继承到的父组
     */
    public Set<PermissionGroup> getGroups() {
        return groups;
    }

    /**
     * 重新解析权限，刷新生效、否定与所属组三个结果。
     *
     * <p>每次修改节点后都需要调用，否则判定结果仍是旧快照。</p>
     *
     * @param groupSource 组查询函数，按名称返回组，找不到时返回 null
     */
    public void recalculate(Function<String, PermissionGroup> groupSource) {
        PermissionResolver.resolve(this, groupSource);
    }

    /**
     * 替换所属组结果。
     *
     * <p>仅供 {@link PermissionResolver} 在包内调用。</p>
     *
     * @param groups 解析出的组集合
     */
    void setResolvedGroups(Collection<PermissionGroup> groups) {
        if (groups == null || groups.isEmpty()) {
            this.groups = Collections.emptySet();
            return;
        }
        this.groups = Collections.unmodifiableSet(new LinkedHashSet<>(groups));
    }
}
