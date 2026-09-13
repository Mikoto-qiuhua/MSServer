package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillGroup;

public class GlobalCooldownMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill {


    /**
     * 全局冷却时间，单位为 tick，支持占位符。
     */
    @ConfigField(value = "cd", defaultValue = "0")
    @Getter
    @Setter
    @Accessors(chain = true)
    private String cd = "0";

    private PlaceholderInt cdPlaceholder;

    /**
     * 在字段映射完成后解析回调行内技能组。
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        cdPlaceholder = PlaceholderManager.intValue(cd, 0);
    }

    /**
     * 当整个技能被取消时调用
     * 机制可以在此清理资源
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {

    }

    /**
     * 对实体释放
     *
     * @param skillExecution
     * @param entity
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        int ticks = cdPlaceholder.get(skillExecution.getMetadata(), entity);
        SkillGroup.setGlobalCooldown(entity, Math.max(0.0, ticks) * MinecraftServer.TICK_MS / 1000);
    }
}