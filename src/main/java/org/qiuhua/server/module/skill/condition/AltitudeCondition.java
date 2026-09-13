package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.base.skill.condition.IPosCondition;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 高度条件，实际值为实体所在的 Y 坐标。
 */
public class AltitudeCondition implements IEntityCondition, IPosCondition {

    /**
     * 高度比较或范围表达式。
     */
    @ConfigField(value = "y", defaultValue = ">=0")
    @Getter @Setter
    private String altitudeExpr = ">=0";

    private NumericConditionValue numericValue;
    private boolean validExpression;

    /**
     * 解析高度条件配置。
     */
    @Override
    public void init() {
        numericValue = NumericConditionValue.parse(altitudeExpr, "=");
        validExpression = numericValue.isValid();
        if (!validExpression) {
            MSLogger.warn("高度条件表达式无效: {}", altitudeExpr);
        }
    }
    /**
     * 检查实体高度是否满足条件。
     *
     * @param entity 当前实体
     * @param metadata 技能元数据
     * @return 条件是否满足
     */
    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        return entity != null && check(entity.getPosition(), metadata, entity);
    }

    /**
     * 检查坐标高度是否满足条件。
     *
     * @param position 当前坐标目标
     * @param metadata 技能元数据
     * @return 条件是否满足
     */
    @Override
    public boolean check(Pos position, SkillMetadata metadata) {
        return check(position, metadata, null);
    }

    private boolean check(Pos position, SkillMetadata metadata, Entity entity) {
        return validExpression && position != null && numericValue.matches(position.y(), metadata, entity);
    }
}
