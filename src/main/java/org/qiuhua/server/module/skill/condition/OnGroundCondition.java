package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.module.placeholder.PlaceholderBoolean;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 着地条件
 * <p>
 * 检查施法者是否站在地面上。
 * 参数 g 为布尔值：
 * <ul>
 *   <li>g=true → 施法者在地面时条件满足</li>
 *   <li>g=false → 施法者不在地面时条件满足（空中）</li>
 * </ul>
 * </p>
 *
 * <p>YAML 示例：</p>
 * <pre>
 * Conditions: "onGround"
 * </pre>
 *
 * <p>测试方式：站在地面释放 vs 跳跃后在空中释放</p>
 */
public class OnGroundCondition implements IEntityCondition {



    /**
     * 检查实体是否符合着地状态。
     *
     * @param entity 当前实体
     * @param metadata 技能元数据
     * @return 条件是否满足
     */
    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        return entity.isOnGround();
    }
}
