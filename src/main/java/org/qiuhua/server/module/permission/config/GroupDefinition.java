package org.qiuhua.server.module.permission.config;

import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.List;

/**
 * 权限组的配置文件定义，只承担 YAML 到内存的转换。
 *
 * <p>字段含义与 {@code permission/groups.yml} 一一对应，解析失败时使用安全默认值，
 * 具体校验（空名称、循环继承、父组缺失）由 {@link GroupConfig} 负责。</p>
 */
public final class GroupDefinition {

    /** 组名称，已统一转为小写。 */
    @Getter
    private final String name;

    /** 组权重，仅用于展示排序。 */
    @Getter
    private final int weight;

    /** 父组名称列表。 */
    @Getter
    private final List<String> parents;

    /** 权限节点列表。 */
    @Getter
    private final List<String> permissions;

    /** 否定节点列表，用于压制本组或其他组授予的权限。 */
    @Getter
    private final List<String> denied;

    /**
     * 从配置分节读取组定义。
     *
     * @param name 组名称
     * @param section 对应的配置分节
     */
    public GroupDefinition(String name, ConfigurationSection section) {
        this.name = name;
        this.weight = section.getInt("weight", 0);

        List<String> parentList = section.getStringList("parents");
        this.parents = parentList == null ? List.of() : List.copyOf(parentList);

        List<String> permissionList = section.getStringList("permissions");
        this.permissions = permissionList == null ? List.of() : List.copyOf(permissionList);

        List<String> deniedList = section.getStringList("denied");
        this.denied = deniedList == null ? List.of() : List.copyOf(deniedList);
    }

}
