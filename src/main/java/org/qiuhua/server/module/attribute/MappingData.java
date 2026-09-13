package org.qiuhua.server.module.attribute;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.script.evalex.EvalExUtil;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    private final String expression;

    @Getter
    private final String value;

    public MappingData(String string){
        if(string.endsWith("%")){
            this.readPattern = ReadPattern.PERCENT;
        }else {
            this.readPattern = ReadPattern.DEFAULT;
        }
        string = string.replace("%", "");
        String[] parts = string.split(":");
        if(parts.length == 2){
            this.attributeName = parts[0];
            this.value = parts[1];
            Pattern pattern = Pattern.compile("\\{([^}]*)}");
            Matcher matcher = pattern.matcher(parts[1]);
            if(matcher.find()) {
                this.expression = matcher.group(1); // 获取第一个捕获组的内容
            }else {
                this.expression = null;
            }
        }else {
            this.attributeName = null;
            this.expression = null;
            this.value = null;
        }

    }

    /**
     * 计算结果
     * @param map 计算使用的上下文
     * @return
     */
    public Double total(Map<String, Object> map){
        if(expression == null) return 0.0;
        return EvalExUtil.evalEvalEx(expression, map);
    }

    /**
     * 获取计算后的属性
     * @param map 计算使用的上下文
     * @return
     */
    @Nullable
    public AttributeCompileGroup.CompileData getCompileData(Map<String, Object> map){
        AttributeDataConfig mappingAttributeDataConfig = AttributeManager.getAttributeDataConfig(this.attributeName);
        if(mappingAttributeDataConfig != null){
            String mappingAttributeKey = mappingAttributeDataConfig.getAttributeKey();
            AttributeCompileGroup.CompileData compileData = new AttributeCompileGroup.CompileData(mappingAttributeKey);
            Double total = total(map);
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
