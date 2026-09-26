package org.qiuhua.server.module.skill.config;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigMapper;
import org.qiuhua.server.base.skill.condition.ICondition;
import org.qiuhua.server.module.skill.condition.AltitudeCondition;
import org.qiuhua.server.module.skill.condition.DistanceCondition;
import org.qiuhua.server.module.skill.condition.GameModeCondition;
import org.qiuhua.server.module.skill.condition.HasAuraCondition;
import org.qiuhua.server.module.skill.condition.HealthCondition;
import org.qiuhua.server.module.skill.condition.IsPlayerCondition;
import org.qiuhua.server.module.skill.condition.NearbyMonstersCondition;
import org.qiuhua.server.module.skill.condition.OnGroundCondition;
import org.qiuhua.server.module.skill.condition.SlotItemNbtCondition;
import org.qiuhua.server.module.skill.condition.WithinViewAngleCondition;
import org.qiuhua.server.module.skill.condition.SneakingCondition;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.HashMap;
import java.util.Map;

/**
 * 条件工厂
 * <p>
 * 根据条件ID查找对应的条件类，通过反射构建实例，
 * 并利用 @ConfigField 注解自动将参数 Map 填充到字段。
 * 与 SkillMechanicFactory 采用相同的类注册模式。
 * </p>
 */
public final class ConditionFactory {

    /**
     * 条件ID到条件类的映射
     * <p>
     * 注册的是类而非实例，每次构建时通过反射 new 新实例。
     * 这样不同位置的条件可以有不同参数，互不干扰。
     * </p>
     */
    private static final Map<String, Class<? extends ICondition>> conditionClassMap = new HashMap<>();

    static {
        // 注册条件（与技能机制、选择器完全一致的注册方式）
        registerCondition("hasAura", HasAuraCondition.class);
        registerCondition("health", HealthCondition.class);
        registerCondition("sneaking", SneakingCondition.class);
        registerCondition("isPlayer", IsPlayerCondition.class);
        registerCondition("gameMode", GameModeCondition.class);
        registerCondition("slotItemNbt", SlotItemNbtCondition.class);
        registerCondition("onGround", OnGroundCondition.class);
        registerCondition("altitude", AltitudeCondition.class);
        registerCondition("distance", DistanceCondition.class);
        registerCondition("nearbyMonsters", NearbyMonstersCondition.class);
        registerCondition("withinViewAngle", WithinViewAngleCondition.class);
    }

    /**
     * 私有构造函数，工具类禁止实例化
     */
    private ConditionFactory() {
    }

    /**
     * 注册一个条件
     *
     * @param conditionId    条件ID（与 YAML 中的条件名对应）
     * @param conditionClass 条件类
     */
    public static void registerCondition(String conditionId, Class<? extends ICondition> conditionClass) {
        conditionClassMap.put(conditionId.toLowerCase(), conditionClass);
        MSLogger.debug("注册条件: {} -> {}", conditionId, conditionClass.getSimpleName());
    }



    /**
     * 根据条件ID和参数Map构建条件实例
     * <p>
     * 与 buildCondition(ConditionConfig) 不同，此方法直接接收条件ID和参数Map，
     * 供 ConditionExpressionParser 在解析表达式时调用。
     * </p>
     *
     * @param conditionId 条件ID
     * @param params      条件参数Map
     * @return 构建好的条件实例，失败返回 null
     */
    public static ICondition buildCondition(String conditionId, Map<String, Object> params) {
        Class<? extends ICondition> conditionClass = conditionClassMap.get(conditionId.toLowerCase());
        if (conditionClass == null) {
            MSLogger.warn("未注册的条件: {}", conditionId);
            return null;
        }

        try {
            ICondition condition = ConfigMapper.mapToClass(params != null ? params : new HashMap<>(), conditionClass);
            condition.init();
            return condition;
        } catch (Exception e) {
            MSLogger.error("构建条件 {} 失败", e, conditionId);
            return null;
        }
    }

    /**
     * 根据条件表达式字符串构建 ConditionExpression 树
     * <p>
     * 委托给 ConditionExpressionParser 进行解析。
     * </p>
     *
     * @param expressionStr 条件表达式字符串，如 "!health{h=<50} || (hasAura{n=fire} && distance{d=<10})"
     * @return 条件表达式树，字符串为空时返回 null
     */
    public static ConditionExpression buildExpression(String expressionStr) {
        if (expressionStr == null || expressionStr.isEmpty()) {
            return null;
        }
        return ConditionExpressionParser.parse(expressionStr);
    }

    /**
     * 评估实体目标的条件表达式。
     *
     * @param entity 当前被检查的实体
     * @param expression 条件表达式树
     * @param metadata 技能元数据
     * @return 条件表达式满足时为 true
     */
    public static boolean evaluateExpression(Entity entity, ConditionExpression expression, SkillMetadata metadata) {
        if (expression == null) {
            return true;
        }
        return expression.evaluate(entity, metadata);
    }

    /**
     * 评估坐标目标的条件表达式。
     *
     * @param position 当前被检查的坐标
     * @param expression 条件表达式树
     * @param metadata 技能元数据
     * @return 条件表达式满足时为 true
     */
    public static boolean evaluateExpression(Pos position, ConditionExpression expression, SkillMetadata metadata) {
        if (expression == null) {
            return true;
        }
        return expression.evaluate(position, metadata);
    }

}
