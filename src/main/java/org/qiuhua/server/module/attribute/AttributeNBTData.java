package org.qiuhua.server.module.attribute;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.UUID;

@ToString
public class AttributeNBTData {

    /**
     * 属性名称
     */
    @Getter
    private final String attributeName;

    /**
     * 属性key名称
     */
    @Getter
    private final String attributeKey;

    /**
     * 计算方式
     */
    @Getter
    private final ReadPattern readPattern;

    /**
     * 属性值
     */
    @Getter
    private final Double amount;

    /**
     * 附魔次数 简单来说就是这个属性被外部修改的次数
     */
    @Getter
    @Setter
    private Integer enchantmentCount = 0;

    /**
     * 属性 UUID，作为写入 attribute_data 时的键；为空时写回随机生成
     */
    @Getter
    private final String uuid;


    public AttributeNBTData(String attributeKey, String attributeName, ReadPattern readPattern, Double amount){
        this.attributeName = attributeName;
        this.attributeKey = attributeKey;
        this.readPattern = readPattern;
        this.amount = amount;
        uuid = UUID.randomUUID().toString();
    }

    public AttributeNBTData(String attributeKey, String attributeName, ReadPattern readPattern, Double amount, Integer enchantmentCount){
        this.attributeName = attributeName;
        this.attributeKey = attributeKey;
        this.readPattern = readPattern;
        this.amount = amount;
        this.enchantmentCount = enchantmentCount;
        uuid = UUID.randomUUID().toString();
    }

    public AttributeNBTData(String attributeKey, String attributeName, ReadPattern readPattern, Double amount, Integer enchantmentCount, String uuid){
        this.attributeName = attributeName;
        this.attributeKey = attributeKey;
        this.readPattern = readPattern;
        this.amount = amount;
        this.enchantmentCount = enchantmentCount;
        this.uuid = uuid;
    }



}
