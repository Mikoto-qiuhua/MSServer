package org.qiuhua.server.module.monster.ai;

import net.minestom.server.entity.ai.EntityAIGroup;
import net.minestom.server.entity.ai.GoalSelector;
import net.minestom.server.entity.ai.TargetSelector;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.ai.goal.*;
import org.qiuhua.server.module.monster.ai.target.*;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.HashMap;
import java.util.Map;

public class AIFactory {


    /**
     * 行为AI类的映射
     */
    private static final Map<String, Class<? extends GoalSelector>> goalSelectorClassMap = new HashMap<>();

    /**
     * 目标AI类的映射
     */
    private static final Map<String, Class<? extends TargetSelector>> targetSelectorClassMap = new HashMap<>();


    static {
        goalSelectorClassMap.put("RandomStrollGoal", RandomStrollGoal.class);
        goalSelectorClassMap.put("RandomLookAroundGoal", RandomLookAroundGoal.class);
        goalSelectorClassMap.put("MoveTowardsTargetGoal", MoveTowardsTargetGoal.class);
        goalSelectorClassMap.put("CastSkillGoal", CastSkillGoal.class);
        goalSelectorClassMap.put("LookSelfTargetGoal", LookSelfTargetGoal.class);
        goalSelectorClassMap.put("BackHomeGoal", BackHomeGoal.class);
        goalSelectorClassMap.put("AvoidTargetGoal", AvoidTargetGoal.class);

        targetSelectorClassMap.put("LastEntityDamagerTarget", LastEntityDamagerTarget.class);
        targetSelectorClassMap.put("RandomPlayerTarget", RandomPlayerTarget.class);
        targetSelectorClassMap.put("NearestPlayerTarget", NearestPlayerTarget.class);
        targetSelectorClassMap.put("FarthestPlayerTarget", FarthestPlayerTarget.class);
        targetSelectorClassMap.put("SelfTarget", SelfTarget.class);
    }

    /**
     * 获取实体的ai组
     * @param entity
     * @param groupConfig
     * @return
     */
    public static EntityAIGroup getEntityAIGroup(AbstractAiEntity entity, MonsterConfig.AIGroupConfig groupConfig) {
        EntityAIGroup group = new EntityAIGroup();
        for(MonsterConfig.AISelectorConfig selectorConfig : groupConfig.getGoalSelectors()) {
            GoalSelector selector = createGoalSelector(entity, selectorConfig);
            if(selector != null){
                group.getGoalSelectors().add(selector);
            }
        }
        for(MonsterConfig.AISelectorConfig selectorConfig : groupConfig.getTargetSelectors()) {
            TargetSelector selector = createTargetSelector(entity, selectorConfig);
            if(selector != null){
                group.getTargetSelectors().add(selector);
            }
        }
        return group;
    }


    /**
     * 生成对应的行为AI
     * @param entity
     * @param selectorConfig
     * @return
     */
    @Nullable
    private static GoalSelector createGoalSelector(AbstractAiEntity entity, MonsterConfig.AISelectorConfig selectorConfig){
        String type = selectorConfig.getType();
        //获取对应的Class对象
        Class<? extends GoalSelector> goalClass = goalSelectorClassMap.get(type);
        if(goalClass == null){
            MSLogger.warn("未注册的行为AI {}", type);
            return null;
        }
        try{
            //使用反射调用构造函数创建实例
            return goalClass.getDeclaredConstructor(AbstractAiEntity.class, MonsterConfig.AISelectorConfig.class).newInstance(entity, selectorConfig);
        }catch(Exception e){
            MSLogger.error("实体 {} 行为AI生成失败", e, entity.getDisplayNameOrType());
        }
        return null;
    }

    /**
     * 生成对应的目标AI
     * @param entity
     * @param selectorConfig
     * @return
     */
    @Nullable
    private static TargetSelector createTargetSelector(AbstractAiEntity entity, MonsterConfig.AISelectorConfig selectorConfig){
        String type = selectorConfig.getType();
        //获取对应的Class对象
        Class<? extends TargetSelector> targetClass = targetSelectorClassMap.get(type);
        if(targetClass == null){
            MSLogger.warn("未注册的目标AI {}", type);
            return null;
        }
        try{
            //使用反射调用构造函数创建实例
            return targetClass.getDeclaredConstructor(AbstractAiEntity.class, MonsterConfig.AISelectorConfig.class).newInstance(entity, selectorConfig);
        }catch(Exception e){
            MSLogger.error("实体 {} 目标AI生成失败", e, entity.getDisplayNameOrType());
        }
        return null;
    }


}