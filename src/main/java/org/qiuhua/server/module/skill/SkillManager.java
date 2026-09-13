package org.qiuhua.server.module.skill;

import net.minestom.server.entity.Entity;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.skill.command.SkillCommand;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.config.SkillFileConfig;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.module.skill.trigger.listener.TriggerSkillListener;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SkillManager {


    public static final Map<String, SkillGroup> skillGroupMap = new HashMap<>();


    public static void init(){
        ConfigManager.loadConfig("skill", "skills", new SkillFileConfig());
        new SkillCommand();
        new TriggerSkillListener();
    }


    /**
     * 释放一个技能
     * @param skillId 技能ID
     * @param caster 施法者
     * @return
     */
    public static boolean castSkill(String skillId, Entity caster){
        return castSkill(skillId, caster, caster, List.of(caster));
    }

    /**
     * 释放一个技能
     * @param skillId 技能ID
     * @param caster 施法者
     * @param trigger 触发者
     * @return
     */
    public static boolean castSkill(String skillId, Entity caster, Entity trigger){
        return castSkill(skillId, caster, trigger, List.of(caster));
    }

    /**
     * 释放一个技能
     * @param skillId
     * @param caster
     * @param trigger
     * @param target
     * @return
     */
    public static boolean castSkill(String skillId, Entity caster, Entity trigger, Entity target){
        return castSkill(skillId, caster, trigger, List.of(target));
    }

    /**
     * 释放一个技能
     * @param skillId 技能ID
     * @param caster 施法者
     * @param trigger 触发者
     * @param targets 技能目标
     * @return
     */
    public static boolean castSkill(String skillId, Entity caster, Entity trigger, List<Entity> targets){
        SkillGroup skillGroup = SkillManager.skillGroupMap.get(skillId);
        if(skillGroup == null) return false;
        return skillGroup.execute(new SkillMetadata(caster, trigger).setTargets(targets));
    }

    /**
     * 释放物品绑定的技能。
     *
     * @param itemStack 技能物品
     * @param caster 施法者
     * @return 是否成功释放
     */
    public static boolean castItemSkill(ItemStack itemStack, Entity caster) {
        return castItemSkill(itemStack, caster, caster, List.of());
    }

    /**
     * 释放物品绑定的技能。
     *
     * @param itemStack 技能物品
     * @param caster 施法者
     * @param trigger 触发者
     * @param targets 技能目标
     * @return 是否成功释放
     */
    public static boolean castItemSkill(ItemStack itemStack, Entity caster, Entity trigger, List<Entity> targets) {
        SkillData skillData = SkillDataCodec.read(itemStack);
        if (skillData == null || caster == null || trigger == null) {
            return false;
        }
        SkillGroup skillGroup = skillGroupMap.get(skillData.getSkillId());
        if (skillGroup == null) {
            return false;
        }
        SkillMetadata skillMetadata = new SkillMetadata(caster, trigger)
                .setTargets(targets == null ? List.of() : targets);
        skillMetadata.getMeta().putAll(skillData.getMeta());
        return skillGroup.execute(skillMetadata);
    }


    /**
     * 检查施法者的技能是否在冷却
     * @param skillId
     * @param caster
     * @return
     */
    public static boolean isCooldowns(String skillId, Entity caster){
        SkillGroup skillGroup = SkillManager.skillGroupMap.get(skillId);
        if(skillGroup == null) return true;
        return skillGroup.isCooldown(caster);
    }

    /**
     * 给技能设置冷却
     * 冷却为0时取消冷却
     * @param skillId
     * @param caster
     * @param cooldown
     */
    public static void setCooldowns(String skillId, Entity caster, double cooldown){
        SkillGroup skillGroup = SkillManager.skillGroupMap.get(skillId);
        if(skillGroup == null) return;
        skillGroup.setCooldown(caster, cooldown);
    }

    /**
     * 获取指定技能的冷却时间
     * @param skillId
     * @param caster
     * @return
     */
    public static double getCooldowns(String skillId, Entity caster){
        SkillGroup skillGroup = SkillManager.skillGroupMap.get(skillId);
        if(skillGroup == null) return 0;
        return skillGroup.getCooldown(caster);
    }








}
