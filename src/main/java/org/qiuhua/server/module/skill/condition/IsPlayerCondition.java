package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.module.placeholder.PlaceholderBoolean;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 玩家条件
 * <p>
 * 检查施法者是否为玩家。
 * 参数 p 为布尔值：
 * <ul>
 *   <li>p=true → 施法者是玩家时条件满足</li>
 *   <li>p=false → 施法者不是玩家时条件满足</li>
 * </ul>
 * </p>
 *
 * <p>YAML 示例：</p>
 * <pre>
 * Conditions: "isPlayer"
 * </pre>
 */
public class IsPlayerCondition implements IEntityCondition {



    /**
     * 检查实体是否符合玩家状态。
     *
     * @param entity 当前实体
     * @param metadata 技能元数据
     * @return 条件是否满足
     */
    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        return entity instanceof RPGPlayer;
    }
}
