package org.qiuhua.server.module.attribute;

import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;

public class AttributeDataConfig {

    /**
     * 这个属性配置允许使用的属性名称
     */
    @Getter
    private final List<String> names = new ArrayList<>();

    /**
     * 属性的配置key
     */
    @Getter
    private final String attributeKey;

    /**
     * 属性显示时使用的图标文本。
     */
    @Getter
    private final String icon;

    /**
     * 属性映射列表
     */
    @Getter
    private final List<MappingData> mappingDataList = new ArrayList<>();

    /**
     * DEFAULT 先加算 在乘算百分比  PERCENT仅加算百分比
     */
    @Getter
    private final ReadPattern readPattern;

    /**
     * 属性的最大值 在最后计算的时候是不会超过这个值
     */
    @Getter
    private Double max = null;

    /**
     * 属性的最小值 在最后计算的时候不会低于这个值
     */
    @Getter
    private Double min = null;


    /**
     * 是否不发送给玩家展示这个属性
     */
    @Getter
    private final boolean noDisplay;


    public AttributeDataConfig(ConfigurationSection config, String attributeKey){
        this.attributeKey = attributeKey;
        this.icon = config.getString("icon", "");
        this.readPattern = ReadPattern.valueOf(config.getString("read_pattern", "DEFAULT").toUpperCase());
        this.noDisplay = config.getBoolean("noDisplay", false);
        if(config.contains("max")){
            this.max = config.getDouble("max");
        }
        if(config.contains("min")){
            this.min = config.getDouble("min");
        }
        List<String> names = config.getStringList("names");
        if(names.isEmpty()){
            this.names.add(attributeKey);
        }else {
            this.names.addAll(names);
        }
        List<String> mapping = config.getStringList("mapping");
        if(!mapping.isEmpty()){
            mapping.forEach(s -> {
                mappingDataList.add(new MappingData(s));
            });
        }
    }







}
