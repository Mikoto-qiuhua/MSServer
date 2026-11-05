package org.qiuhua.server.module.attribute;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;

import java.util.Map;

/**
 * 属性的映射数据
 */
public class MappingData {

    /**
     * 映射的属性名称
     */
    @Getter
    private final String attributeName;

    /**
     * 计算方式
     */
    @Getter
    private final ReadPattern readPattern;

    /**
     * 属性值预编译公式
     */
    private final PlaceholderDouble placeholderValue;

    /**
     * 数值值字符串
     */
    @Getter
    private final String value;

    public MappingData(String string){
        if(string.endsWith("%")){
            this.readPattern = ReadPattern.PERCENT;
            string = string.substring(0, string.length() - 1);
        }else {
            this.readPattern = ReadPattern.DEFAULT;
        }
        String[] parts = string.split(":", 2);
        if(parts.length == 2 && !parts[1].isEmpty()){
            this.attributeName = parts[0];
            this.value = parts[1];
            this.placeholderValue = PlaceholderManager.doubleValue(this.value, 0.0);
        }else {
            this.attributeName = null;
            this.placeholderValue = null;
            this.value = null;
        }

    }


    /**
     * 使用属性所属实体和上下文计算映射值。
     * @param caster 属性所属实体，可为空
     * @return 计算结果，解析失败时为 0
     */
    public Double total(@Nullable Entity caster){
        if(placeholderValue == null) return 0.0;
        return placeholderValue.get(caster, caster, Map.of());
    }

    /**
     * 使用属性所属实体和上下文获取计算后的属性。
     * @param caster 属性所属实体，可为空
     * @return 映射属性数据，属性不存在时为 null
     */
    @Nullable
    public AttributeCompileGroup.CompileData getCompileData(@Nullable Entity caster){
        AttributeDataConfig mappingAttributeDataConfig = AttributeManager.getAttributeDataConfig(this.attributeName);
        if(mappingAttributeDataConfig != null){
            String mappingAttributeKey = mappingAttributeDataConfig.getAttributeKey();
            AttributeCompileGroup.CompileData compileData = new AttributeCompileGroup.CompileData(mappingAttributeKey);
            Double total = total(caster);
            if(this.readPattern == ReadPattern.PERCENT){
                compileData.setPercent(total / 100);
            }else {
                compileData.setAmount(total);
            }
            return compileData;
        }
        return null;
    }





}
