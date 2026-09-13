package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 向目标玩家发送消息的技能机制。
 */
public class MessageMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    @ConfigField(value = "msg", defaultValue = "")
    @Getter @Setter
    private String meg = "";

    private PlaceholderString megPlaceholder;



    @Override
    public void init(SkillConfig config) {
        super.init(config);
        megPlaceholder = PlaceholderManager.string(meg, "");
    }

    /**
     * 对实体发送消息。
     *
     * @param execution 技能执行实例
     * @param entity 目标实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        if (entity instanceof RPGPlayer rpgPlayer) {
            rpgPlayer.sendMessage(megPlaceholder.get(execution.getMetadata(), entity));
        }
    }

    /**
     * 处理技能取消。
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }
}
