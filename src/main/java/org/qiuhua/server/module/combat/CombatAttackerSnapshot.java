package org.qiuhua.server.module.combat;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.attribute.IAttribute;

import java.util.HashMap;
import java.util.Map;

public class CombatAttackerSnapshot {

    /**
     * 攻击者
     */
    @Getter
    private final Entity entity;


    /**
     * 属性缓存
     */
    @Getter
    private final Map<String, Double> attributeCache = new HashMap<>();


    public CombatAttackerSnapshot(Entity entity){
        this.entity = entity;
        if(entity instanceof IAttribute attribute){
            attributeCache.putAll(attribute.getEntityAttributesData().getAttributeMap());
        }
    }


}
