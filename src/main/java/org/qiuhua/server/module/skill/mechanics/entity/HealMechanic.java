package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.combat.CombatAttackerSnapshot;
import org.qiuhua.server.module.combat.CombatData;
import org.qiuhua.server.module.combat.CombatManager;
import org.qiuhua.server.module.combat.config.CombatConfigData;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class HealMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill {


    /**
     * 战斗组 ID。
     */
    @ConfigField(value = "combat", defaultValue = "")
    @Getter @Setter @Accessors(chain = true)
    private String key = "";

    /**
     * 数据快照的key
     */
    @ConfigField(value = "snapshot", defaultValue = "")
    @Getter @Setter @Accessors(chain = true)
    private String snapshotKey = "";

    /**
     * 预编译后的全部机制参数。
     */
    private Map<String, PlaceholderString> parameterPlaceholders = Collections.emptyMap();

    /**
     * 加载并预编译全部机制参数。
     *
     * @param config 技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        Map<String, PlaceholderString> placeholders = new HashMap<>();
        config.getParams().forEach((name, value) -> {
            if (!name.equals("combat") && !name.equals("snapshot")) {
                placeholders.put(name, PlaceholderManager.string(value, ""));
            }
        });
        parameterPlaceholders = Collections.unmodifiableMap(placeholders);
    }

    /**
     * 当整个技能被取消时调用。
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 对实体释放伤害，并将当前目标上下文解析后的全部参数写入战斗数据。
     *
     * @param skillExecution 技能执行实例
     * @param entity 目标实体
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        Map<String, Object> parameters = new HashMap<>();
        parameterPlaceholders.forEach((name, placeholder) -> parameters.put(name, placeholder.get(skillExecution.getMetadata(), entity)));

        CombatConfigData combatConfigData = CombatManager.getCombatConfigData(key);
        if (combatConfigData == null) {
            return;
        }

        CombatData combatData;

        if(!snapshotKey.isEmpty() && skillExecution.getMetadata().getMeta().get("CombatSnapshot." + snapshotKey) instanceof CombatAttackerSnapshot combatAttackerSnapshot){
            combatData = new CombatData(combatAttackerSnapshot, entity, entity.getPosition(), combatConfigData);
        }else {
            combatData = new CombatData(skillExecution.getMetadata().getCaster(), entity, entity.getPosition(), combatConfigData);
        }

        combatData.setSkillExecution(skillExecution);
        combatData.getMeta().putAll(parameters);
        if(entity instanceof RPGPlayer rpgPlayer) {
            rpgPlayer.restoreHealth(combatData);
        }else if(entity instanceof AbstractMonsterEntity<?> monsterEntity) {
            monsterEntity.restoreHealth(combatData);
        }

    }
}
