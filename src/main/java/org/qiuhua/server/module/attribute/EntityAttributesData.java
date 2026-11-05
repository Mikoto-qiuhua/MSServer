package org.qiuhua.server.module.attribute;


import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class EntityAttributesData {

    /**
     * 属性所属实体，用作映射占位符的施法者。
     */
    @Nullable
    private final Entity entity;

    /**
     * 全部属性源
     */
    private final ConcurrentHashMap<String, AttributeCompileGroup> attributeSourceMap = new ConcurrentHashMap<>();

    /**
     * 全部属性数据的缓存
     */
    private final ConcurrentHashMap<String, AttributeCompileGroup.CompileData> attributeCompileDataMap = new ConcurrentHashMap<>();

    

    /**
     * 创建指定实体的属性数据。
     * @param entity 属性所属实体，可为空
     */
    public EntityAttributesData(@Nullable Entity entity){
        this.entity = entity;
        //生成全部属性的CompileData 每个属性只有一个CompileData
        AttributeManager.getAttributesDataConfigMap().keySet().forEach(key -> {
            AttributeCompileGroup.CompileData compileData = new AttributeCompileGroup.CompileData(key);
            this.attributeCompileDataMap.put(key, compileData);
        });
    }


    /**
     * 获取一个属性源
     * @param source
     * @return
     */
    @Nullable
    public AttributeCompileGroup getAttributeCompileGroup(String source){
        return attributeSourceMap.get(source);
    }

    /**
     * 获取全部属性来源及其属性数据的只读快照。
     */
    public Map<String, AttributeCompileGroup> getAttributeSourceMap(){
        return Map.copyOf(attributeSourceMap);
    }


    /**
     * 添加一个属性源
     * @param attributeCompileGroup
     * @param source
     */
    public void addAttribute(AttributeCompileGroup attributeCompileGroup, String source){
        this.attributeSourceMap.put(source, attributeCompileGroup);
    }

    /**
     * 移除一个属性源
     * @param source
     */
    public void removeAttribute(String source){
        this.attributeSourceMap.remove(source);
    }


    /**
     * 获取全部属性的最终计算值
     * @return
     */
    public Map<String, Double> getAttributeMap(){
        Map<String, Double> map = new HashMap<>();
        attributeCompileDataMap.forEach((key, value) -> {
            map.put(key, value.total());
        });
        return map;
    }


    /**
     * 或取指定属性总和
     * @param attributeKey
     * @return
     */
    public Double getAttributeTotal(String attributeKey){
        Double result = 0.0;
        if(attributeCompileDataMap.containsKey(attributeKey)){
            result = attributeCompileDataMap.get(attributeKey).total();
        }
        return result;
    }

    /**
     * 获取指定属性的加算值
     * @param attributeKey
     * @return
     */
    public Double getAttributeAmount(String attributeKey){
        Double result = 0.0;
        if(attributeCompileDataMap.containsKey(attributeKey)){
            result = attributeCompileDataMap.get(attributeKey).getAmount();
        }
        return result;
    }

    /**
     * 获取指定属性的乘算值
     * @param attributeKey
     * @return
     */
    public Double getAttributePercent(String attributeKey){
        Double result = 0.0;
        if(attributeCompileDataMap.containsKey(attributeKey)){
            result = attributeCompileDataMap.get(attributeKey).getPercent();
        }
        return result;
    }

    /**
     * 获取属性的最大值
     * @param attributeKey
     * @return
     */
    @Nullable
    public Double getAttributeMax(String attributeKey){
        return attributeCompileDataMap.get(attributeKey).getMax();
    }

    /**
     * 获取属性的最小值
     * @param attributeKey
     * @return
     */
    @Nullable
    public Double getAttributeMin(String attributeKey){
        return attributeCompileDataMap.get(attributeKey).getMin();
    }

    /**
     * 汇总全部属性源，再按依赖顺序计算映射，每条映射在一次刷新中至多执行一次。
     */
    public void update(){
        attributeCompileDataMap.clear();
        //生成全部属性的CompileData 每个属性只有一个CompileData
        AttributeManager.getAttributesDataConfigMap().keySet().forEach(key -> {
            AttributeCompileGroup.CompileData compileData = new AttributeCompileGroup.CompileData(key);
            this.attributeCompileDataMap.put(key, compileData);
        });
        Set<String> activeAttributes = new HashSet<>();
        //先处理全部基础属性
        attributeSourceMap.values().forEach(attributeCompileGroup -> {
            attributeCompileGroup.getCompileDataMap().values().forEach(compileData -> {
                String attributeKey = compileData.getAttributeKey();
                if(attributeCompileDataMap.containsKey(attributeKey)){
                    attributeCompileDataMap.get(attributeKey).addAttributeData(compileData);
                    activeAttributes.add(attributeKey);
                }
            });
        });
        //处理映射
        for(AttributeMappingPlan.MappingStep step : AttributeManager.getMappingPlan().steps()){
            for(AttributeMappingPlan.MappingRule rule : step.rules()){
                if(!activeAttributes.contains(rule.sourceKey())) continue;
                AttributeCompileGroup.CompileData mappedData = rule.mappingData().getCompileData(entity);
                if(mappedData == null) continue;
                AttributeCompileGroup.CompileData targetData = attributeCompileDataMap.get(mappedData.getAttributeKey());
                if(targetData != null){
                    targetData.addAttributeData(mappedData);
                    activeAttributes.add(mappedData.getAttributeKey());
                }
            }
        }
    }









}
