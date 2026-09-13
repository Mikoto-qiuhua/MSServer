package org.qiuhua.server.module.skill.mechanics;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.arcartx.core.effect.ArcartXEffectManager;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.skills.SkillExecution;

import java.util.Collection;
import java.util.Set;

public class BedrockParticleMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill, ITargetedPosSkill {


    /**
     * 要释放的命名技能组 ID。
     */
    @ConfigField(value = "effect", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String id = "";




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
        if(id.isEmpty()) return;
        EffectPosition effectPosition = EffectPosition.Companion.followEntity(entity, 0, 0, 0, 0, 0, 0, false, true);
        entity.getViewers().forEach(player -> {
            RPGPlayer rpgPlayer = (RPGPlayer) player;
            rpgPlayer.getArcartXEntity().spawnBedrockParticle(id, effectPosition);
        });
    }

    /**
     * 对目标释放
     *
     * @param skillExecution
     * @param pos
     */
    @Override
    public void castAtLocation(SkillExecution skillExecution, Pos pos) {
        Entity caster = skillExecution.getMetadata().getCaster();
        EffectPosition effectPosition = EffectPosition.Companion.position(pos);
        caster.getInstance().getNearbyEntities(pos, 128).forEach(entity -> {
            if(entity instanceof RPGPlayer rpgPlayer){
                rpgPlayer.getArcartXEntity().spawnBedrockParticle(id, effectPosition);
            }
        });
    }
}
