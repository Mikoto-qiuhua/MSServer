package org.qiuhua.server.module.buff;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.attribute.IAttribute;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.module.attribute.AttributeCompileGroup;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.script.evalex.EvalExContext;

import org.qiuhua.server.module.attribute.AttributeNBTData;
import org.qiuhua.server.module.attribute.ReadPattern;

import java.util.ArrayList;
import java.util.List;

/**
 * 属性Buff：为持有实体叠加指定持续时间的属性加成，属性值复用物品公式解析，以单一属性源 buff:<id> 按层数线性放大。
 */
public class AttributeBuffEffect extends AbstractBuffEffect {

    /**
     * 属性列表
     */
    @Getter
    private final List<String> attributes = new ArrayList<>();

    /**
     * 当前已注册的属性源key，格式 buff:<id>
     */
    @Getter
    private final String sourceKey;


    /**
     * 构造属性Buff。
     * @param source 持有者实体
     * @param id buff标识
     * @param duration 持续tick
     * @param attributes 属性表
     * @param maxStacks 最大层数
     * @param interval 刷新间隔
     * @param refreshDuration 叠加后是否刷新时长
     * @param persist 是否持久化
     */
    public AttributeBuffEffect(Entity source, String id, int duration, List<String> attributes,
                               int maxStacks, int interval, boolean refreshDuration, boolean persist) {
        super(source, id, duration);
        this.attributes.addAll(attributes);
        this.maxStacks = maxStacks;
        this.interval = interval;
        this.refreshDuration = refreshDuration;
        this.persist = persist;
        sourceKey = "buff:" + id;
    }

    @Override
    protected void onStart(){
        if(source instanceof IAttribute attribute){
            EvalExContext context = new EvalExContext();
            context.addBuffEffect(this);
            context.addEntity(source).addAttributes(attribute);
            AttributeCompileGroup attributeCompileGroup = AttributeManager.getStringAttributeGroup(attributes, context);
            attribute.addAttribute(attributeCompileGroup, sourceKey);
            attribute.updateAttribute();
        }
    }

    @Override
    protected void onEnd(){
        if(source instanceof IAttribute attribute){
            attribute.removeAttribute(sourceKey);
            attribute.updateAttribute();
        }
    }

    @Override
    protected void onTick(int ticks) {
    }


    /**
     * 刷新buff
     */
    @Override
    protected void onStacksChanged() {
        if(source instanceof IAttribute attribute){
            attribute.removeAttribute(sourceKey);

            EvalExContext context = new EvalExContext();
            context.addBuffEffect(this);
            context.addEntity(source).addAttributes(attribute);
            AttributeCompileGroup attributeCompileGroup = AttributeManager.getStringAttributeGroup(attributes, context);
            attribute.addAttribute(attributeCompileGroup, sourceKey);
            attribute.updateAttribute();
        }
    }


}