package org.qiuhua.server.module.buff;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.buff.AbstractBuffEffect;

/**
 * 光环 Buff 的基础类型，用于区分光环与属性 Buff。
 */
public abstract class AuraBuffEffect extends AbstractBuffEffect {

    /**
     * 创建光环 Buff。
     *
     * @param source  持有者实体
     * @param id      Buff 标识
     * @param duration 持续 tick 数
     */
    protected AuraBuffEffect(Entity source, String id, int duration) {
        super(source, id, duration);
    }
}
