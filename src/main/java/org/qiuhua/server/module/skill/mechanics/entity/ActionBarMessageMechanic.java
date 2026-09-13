package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 向目标玩家发送动作栏消息的技能机制。
 */
public class ActionBarMessageMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    /**
     * 动作栏消息的持续时间，单位为秒。
     */
    @ConfigField(value = "second", defaultValue = "5")
    @Getter @Setter
    private int second = 5;

    /**
     * 发送给目标玩家的动作栏文本，支持占位符。
     */
    @ConfigField(value = "msg", defaultValue = "")
    @Getter @Setter
    private String message = "";

    private PlaceholderString messagePlaceholder;

    /**
     * 初始化动作栏消息的占位符文本。
     *
     * @param config 所属技能组配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        messagePlaceholder = PlaceholderManager.string(message, "");
    }

    /**
     * 向实体目标发送动作栏消息。
     *
     * @param execution 技能执行实例
     * @param entity 目标实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        String meg = messagePlaceholder.get(execution.getMetadata(), entity);
        if(meg.isEmpty()) return;
        if(entity instanceof RPGPlayer rpgPlayer){
            rpgPlayer.sendActionBarMessage(second, meg);
        }
    }

    /**
     * 技能取消时无需清理状态。
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }
}
