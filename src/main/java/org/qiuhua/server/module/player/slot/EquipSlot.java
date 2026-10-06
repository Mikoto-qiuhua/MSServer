package org.qiuhua.server.module.player.slot;

import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.entity.GameMode;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.config.PlayerConfig;
import org.qiuhua.server.utils.ItemUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;

public class EquipSlot extends AbstractSlotData {

    @Nullable
    private final String controllerPath;

    @Nullable
    private final String animationPacketPath;

    @Nullable
    private final String normalAttackPath;


    public EquipSlot(SlotDefinition slotDefinition, RPGPlayer rpgPlayer) {
        super(slotDefinition, rpgPlayer);
        controllerPath = slotDefinition.getMetaString("controllerPath", null);
        animationPacketPath = slotDefinition.getMetaString("animationPacketPath", null);
        normalAttackPath = slotDefinition.getMetaString("normalAttackPath",  null);
    }


    /**
     * 放入后执行的东西
     */
    @Override
    public void onPut() {
        rpgPlayer.updateAttribute();
        rpgPlayer.updateEnchantment();
        refreshMapping();
        refreshState();
    }

    /**
     * 拿出后执行的动作
     */
    @Override
    public void onTake() {
        rpgPlayer.updateAttribute();
        rpgPlayer.updateEnchantment();
        refreshMapping();
        refreshState();
    }

    /**
     * 将当前装备槽同步到配置的原版背包映射位置。
     * 创造模式清除映射展示物，其他模式写入装备展示物或填充物。
     */
    public void refreshMapping(){
        if(rpgPlayer.getGameMode() == GameMode.CREATIVE) return;
        ItemStack mappedItem = itemStack.isAir() ? ItemManager.fillItem : itemStack.withLore(new ArrayList<>());
        slotDefinition.getMappingSlot().forEach(slot -> rpgPlayer.getInventory().setItemStack(slot, mappedItem));
    }

    /**
     * 清除当前装备槽写入原版背包映射位置的展示物。
     */
    public void clearMapping(){
        slotDefinition.getMappingSlot().forEach(slot -> rpgPlayer.getInventory().setItemStack(slot, ItemStack.AIR));
    }


    /**
     * 刷新整个装备列表 保留最后一个有效的数据
     */
    public void refreshState(){
        String controllerId = PlayerConfig.defaultController;
        String animationPacketId = "";
        String normalAttackSkillId = "";
        var arcartXEntity = rpgPlayer.getArcartXEntity();

        for(AbstractSlotData slot : rpgPlayer.getSlotDataMap().values()){
            if(slot instanceof EquipSlot equipSlot){
                String controller = equipSlot.getController();
                String animationPacket = equipSlot.getAnimationPacket();
                String normalAttackSkill = equipSlot.getNormalAttackSkillId();
                if(!controller.isEmpty()){
                    controllerId = controller;
                }
                if(!animationPacket.isEmpty()){
                    animationPacketId = animationPacket;
                }
                if(!normalAttackSkill.isEmpty()){
                    normalAttackSkillId = normalAttackSkill;
                }
            }
        }
        if(!arcartXEntity.getController().equals(controllerId)){
            arcartXEntity.setController(controllerId);
        }
        if(!arcartXEntity.getAnimationPackId().equals(animationPacketId)){
            arcartXEntity.setAnimationPack(animationPacketId);
        }
        if(!rpgPlayer.getNormalAttackSkillId().equals(normalAttackSkillId)){
            rpgPlayer.setNormalAttackSkillId(normalAttackSkillId);
        }
    }




    /**
     * 获取当前槽位的动作控制器
     */
    public String getController(){
        if(controllerPath == null || itemStack.isAir()) return "";
        Object nbt = ItemUtils.getTag(itemStack, controllerPath);
        if(nbt instanceof String s){
            return s;
        }
        return "";
    }

    /**
     * 获取当前槽位的动作包
     */
    public String getAnimationPacket(){
        if(animationPacketPath == null || itemStack.isAir()) return "";
        Object nbt = ItemUtils.getTag(itemStack, animationPacketPath);
        if(nbt instanceof String s){
            return s;
        }
        return "";
    }

    /**
     * 获取当前槽位的基础攻击技能
     * @return
     */
    public String getNormalAttackSkillId(){
        if(normalAttackPath == null || itemStack.isAir()) return "";
        Object nbt = ItemUtils.getTag(itemStack, normalAttackPath);
        if(nbt instanceof String s){
            return s;
        }
        return "";
    }


}
