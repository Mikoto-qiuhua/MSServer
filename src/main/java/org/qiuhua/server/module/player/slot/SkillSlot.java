package org.qiuhua.server.module.player.slot;

import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.config.PlayerConfig;
import org.qiuhua.server.module.skill.SkillData;
import org.qiuhua.server.module.skill.SkillDataCodec;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class SkillSlot extends AbstractSlotData {

    /**
     * 技能组件
     */
    @Getter @Setter
    private SkillData skillData;

    public SkillSlot(SlotDefinition slotDefinition, RPGPlayer rpgPlayer) {
        super(slotDefinition, rpgPlayer);
    }

    /**
     * 放入后执行的东西
     */
    @Override
    public void onPut() {
        skillData = SkillDataCodec.read(itemStack);
        //设置技能惩罚冷却
        setSkillCooldowns();
    }

    /**
     * 拿出后执行的动作
     */
    @Override
    public void onTake() {
        skillData = null;
    }

    /**
     * 装备技能时给这个槽位设置一个默认的技能时间
     */
    private void setSkillCooldowns(){
        if(skillData == null || skillData.getSkillId() == null || skillData.getSkillId().isEmpty()) return;
        //获取技能当前的冷却
        double nowCd = SkillManager.getCooldowns(skillData.getSkillId(), rpgPlayer);
        //如果当前的冷却小于槽位切换的惩罚冷却 则使用槽位切换的惩罚冷却，否则仅重新发送技能cd包
        if(nowCd <= PlayerConfig.skillSlotCoolDown){
            SkillManager.setCooldowns(skillData.getSkillId(), rpgPlayer, PlayerConfig.skillSlotCoolDown);
        }
    }

    /**
     * 释放技能
     * @return
     */
    public boolean castSkill(){
        if(skillData == null) return false;
        SkillGroup skillGroup = SkillManager.skillGroupMap.get(skillData.getSkillId());
        if(skillGroup == null) return false;
        SkillMetadata skillMetadata = new SkillMetadata(rpgPlayer, rpgPlayer);
        skillMetadata.setTargets(List.of(rpgPlayer));
        skillMetadata.getMeta().putAll(skillData.getMeta());
        return skillGroup.execute(skillMetadata);
    }


}
