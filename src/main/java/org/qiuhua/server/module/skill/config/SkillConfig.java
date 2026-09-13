package org.qiuhua.server.module.skill.config;

import lombok.Getter;
import lombok.ToString;

import java.util.HashMap;
import java.util.Map;

/**
 * 单行技能配置的数据结构
 * <p>
 * 解析格式：技能名{参数1=值1;参数2=值2} @目标选择器{选择器参数1=值1} ?条件表达式
 * 例如：Damage{a=9999;i=True} @self ?health{h=<50}  ?!hasAura{n=fire}
 * 条件表达式支持：!（取反）、&&（与）、||（或）、()（括号分组）
 * 例如：Damage{a=10} @Target ?(hasAura{n=fire} && distance{d=<10}) || isPlayer
 * </p>
 */
@ToString
public class SkillConfig {

    /**
     * 例如 Damage、Delay、Message、Totem
     */
    @Getter
    private final String skillId;

    /**
     * 技能参数 Map
     * key 为参数名，value 为参数值（均为字符串）
     * 例如 {a=9999, i=True}
     */
    @Getter
    private final Map<String, String> params;

    /**
     * 单行条件表达式树（支持取反和组合）
     * 该行技能执行前需要评估的条件表达式，全部满足才执行
     * 可为 null（表示无条件）
     */
    @Getter
    private final ConditionExpression conditionExpression;

    /**
     * 失败类型过滤器，只在 Fail 技能机制中生效。
     */
    @Getter
    private final String failureType;

    /**
     * 目标选择器ID
     * 例如 self、Target、Forward、Caster
     * 可为 null（表示不需要目标选择器，如 DelayMechanic）
     */
    @Getter
    private final String selectorId;

    /**
     * 目标选择器参数 Map
     * key 为参数名，value 为参数值（均为字符串）
     * 例如 {f=2, lockPitch=true}
     * 可为 null
     */
    @Getter
    private final Map<String, String> selectorParams;

    /**
     * 构造一个技能配置
     *
     * @param skillId             技能ID
     * @param params              技能参数
     * @param conditionExpression 单行条件表达式树
     * @param selectorId          目标选择器ID
     * @param selectorParams      目标选择器参数
     * @param failureType         失败类型过滤器
     */
    public SkillConfig(String skillId, Map<String, String> params, ConditionExpression conditionExpression,
                       String selectorId, Map<String, String> selectorParams, String failureType) {
        this.skillId = skillId;
        this.params = params != null ? params : new HashMap<>();
        this.conditionExpression = conditionExpression;
        this.selectorId = selectorId;
        this.selectorParams = selectorParams != null ? selectorParams : new HashMap<>();
        this.failureType = failureType;
    }
}