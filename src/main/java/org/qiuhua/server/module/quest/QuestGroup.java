package org.qiuhua.server.module.quest;

import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.HashSet;
import java.util.Set;

/**
 * 任务模板的接取限制组。
 */
public class QuestGroup {

    @Getter
    private final String groupId;

    @Getter
    private final int maxActive;

    @Getter
    private final boolean exclusive;

    @Getter
    private final Set<String> tags;

    /**
     * 从配置节点创建任务组。
     *
     * @param groupId 任务组 ID
     * @param config 任务组配置
     */
    public QuestGroup(String groupId, ConfigurationSection config) {
        this.groupId = groupId;
        this.maxActive = config.getInt("maxActive", 1);
        this.exclusive = config.getBoolean("exclusive", false);
        this.tags = new HashSet<>(config.getStringList("tags"));
        if(groupId.isEmpty()) throw new IllegalArgumentException("任务组 ID 不能为空");
        if(maxActive == 0 || maxActive < -1) throw new IllegalArgumentException("任务组 " + groupId + " 的 maxActive 必须为 -1 或正数");
    }

    /**
     * 判断当前组是否与另一个任务组产生互斥。
     *
     * @param other 另一个任务组
     * @return 产生互斥返回 {@code true}
     */
    public boolean conflictsWith(QuestGroup other) {
        if(groupId.equals(other.groupId)) return exclusive || other.exclusive;
        return exclusive && other.exclusive && tags.stream().anyMatch(other.tags::contains);
    }
}
