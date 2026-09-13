package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.placeholder.PlaceholderBoolean;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 潜行条件
 * <p>
 * 检查施法者是否处于潜行（蹲下）状态。
 * 参数 s 为布尔值：
 * <ul>
 *   <li>s=true → 施法者正在潜行时条件满足</li>
 *   <li>s=false → 施法者不在潜行时条件满足</li>
 * </ul>
 * </p>
 *
 * <p>YAML 示例：</p>
 * <pre>
 * Conditions: "sneaking"
 * </pre>
 */
public class SneakingCondition implements IEntityCondition {


    /**
     * 检查实体是否符合潜行状态。
     *
     * @param entity 当前实体
     * @param metadata 技能元数据
     * @return 条件是否满足
     */
    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        if (entity instanceof RPGPlayer rpgPlayer) {
            return rpgPlayer.isSneaking();
        }
        return false;
    }
}
