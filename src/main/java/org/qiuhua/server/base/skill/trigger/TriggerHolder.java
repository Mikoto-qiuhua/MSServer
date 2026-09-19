package org.qiuhua.server.base.skill.trigger;

import org.qiuhua.server.module.skill.trigger.TriggerType;

import java.util.List;

/**
 * 可承载触发器的对象。
 * <p>怪物、玩家等实体实现该接口并对外暴露按触发类型持有的 {@link TriggerHandler} 集合。
 * 新增触发类型只需扩展 {@link TriggerType}，本接口无需改动。</p>
 */
public interface TriggerHolder {

    /**
     * 获取指定触发类型下的全部触发器句柄。
     *
     * @param type 触发类型
     * @return 该类型的触发句柄列表
     */
    List<TriggerHandler> getTriggers(TriggerType type);
}