package org.qiuhua.server.module.relic;

import java.util.List;

import lombok.Getter;
import org.graalvm.polyglot.Source;
import org.qiuhua.server.module.skill.trigger.TriggerType;

/**
 * 遗物效果注册表条目。
 * <p>由 {@code relic} 效果 YAML 编译而来：效果 id → 触发类型 + 工具提示描述 + 预编译行内 JS。</p>
 */
public class RelicDefinition {

    /** 效果 ID。 */
    @Getter
    private final String id;

    /** 触发类型。 */
    @Getter
    private final TriggerType triggerType;

    /** 效果描述（配置层面的默认描述）。 */
    @Getter
    private final List<String> description;

    /** 行内 JS 匿名函数源码 {code holder, trigger, targets, stacks, event}。 */
    @Getter
    private final Source source;

    /**
     * 创建遗物效果定义。
     *
     * @param id 效果 ID
     * @param triggerType 触发类型
     * @param description 效果描述
     * @param source 行内 JS 源码
     */
    public RelicDefinition(String id, TriggerType triggerType, List<String> description, Source source) {
        this.id = id;
        this.triggerType = triggerType;
        this.description = List.copyOf(description == null ? List.of() : description);
        this.source = source;
    }
}