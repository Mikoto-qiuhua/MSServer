package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.attribute.Attribute;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 生命值条件，实际值为生命百分比。
 */
public class HealthCondition implements IEntityCondition {

    /**
     * 生命值比较或范围表达式。
     */
    @ConfigField(value = "h", defaultValue = "<=100")
    @Getter @Setter
    private String healthExpr = "<=100";

    private NumericConditionValue numericValue;
    private boolean validExpression;

    /**
     * 解析生命值条件配置。
     */
    @Override
    public void init() {
        numericValue = NumericConditionValue.parse(healthExpr, "=");
        validExpression = numericValue.isValid();
        if (!validExpression) {
            MSLogger.warn("生命值条件表达式无效: {}", healthExpr);
        }
    }

    /**
     * 检查实体生命百分比是否满足条件。
     *
     * @param entity 当前实体
     * @param metadata 技能元数据
     * @return 条件是否满足
     */
    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        if (!(entity instanceof LivingEntity living) || !validExpression) {
            return false;
        }
        double maxHealth = living.getAttribute(Attribute.MAX_HEALTH).getValue();
        if (maxHealth <= 0) {
            return false;
        }
        double actual = living.getHealth() / maxHealth * 100.0;
        return numericValue.matches(actual, metadata, entity);
    }
}
