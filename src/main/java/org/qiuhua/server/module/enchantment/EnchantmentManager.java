package org.qiuhua.server.module.enchantment;


import net.kyori.adventure.nbt.*;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.trait.EntityEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.enchantment.IEnchantment;
import org.qiuhua.server.base.trigger.ITriggerProfile;
import org.qiuhua.server.base.trigger.TriggerRegistry;
import org.qiuhua.server.module.enchantment.config.EnchantmentsConfig;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.*;

public class EnchantmentManager {

    public static Map<String, EnchantmentDefinition> enchantments = new HashMap<>();

    public static void init(){
        ConfigManager.loadConfig("enchantment", "enchantments", new EnchantmentsConfig());
    }


    /**
     * 给实体设置一个附魔 会覆盖同类型的附魔
     * @param enchantmentId 附魔id
     * @param level 附魔等级
     * @param entity 实体对象
     */
    public static void setEntityEnchantment(String enchantmentId, int level, Entity entity) {
        EnchantmentDefinition enchantmentDefinition = enchantments.get(enchantmentId);
        if (enchantmentDefinition == null) {
            MSLogger.warn("尝试给实体添加未注册的附魔 {}", enchantmentId);
            return;
        }
        List<TriggerRegistry.TriggerTemplate<EntityEvent>> triggerTemplates = enchantmentDefinition.getTriggerTemplates();
        if (triggerTemplates.isEmpty()) {
            MSLogger.warn("附魔 {} 未实现指定js脚本", enchantmentId);
            return;
        }
        if(entity instanceof IEnchantment iEnchantment){
            iEnchantment.getEnchantmentMap().put(enchantmentId, level);
            if(entity instanceof ITriggerProfile triggerProfile){
                for (TriggerRegistry.TriggerTemplate<EntityEvent> triggerTemplate : triggerTemplates) {
                    triggerProfile.getTriggerProfile().register(triggerTemplate);
                }
            }
            MSLogger.debug("为实体 {} 添加附魔 {} | 等级 {}", entity.getUuid(), enchantmentId, level);
        }
    }

    /**
     * 移除实体身上的某一个附魔
     * @param enchantmentId
     * @param entity
     */
    public static void removeEntityEnchantment(String enchantmentId, Entity entity) {
        EnchantmentDefinition enchantmentDefinition = enchantments.get(enchantmentId);
        if (enchantmentDefinition == null) {
            MSLogger.warn("尝试给实体移除未注册的附魔 {}", enchantmentId);
            return;
        }

        List<TriggerRegistry.TriggerTemplate<EntityEvent>> triggerTemplates = enchantmentDefinition.getTriggerTemplates();
        if (triggerTemplates.isEmpty()) {
            MSLogger.warn("附魔 {} 未实现指定js脚本", enchantmentId);
            return;
        }
        if(entity instanceof IEnchantment iEnchantment){
            iEnchantment.getEnchantmentMap().remove(enchantmentId);
            if(entity instanceof ITriggerProfile triggerProfile){
                for (TriggerRegistry.TriggerTemplate<EntityEvent> triggerTemplate : triggerTemplates) {
                    triggerProfile.getTriggerProfile().unregister(triggerTemplate);
                }
            }
            MSLogger.debug("为实体 {} 移除附魔 {}", entity.getUuid(), enchantmentId);
        }
    }

    /**
     * 清理玩家身上的全部附魔
     * @param entity
     */
    public static void clearEntityEnchantment(Entity entity) {
        if(entity instanceof IEnchantment enchantment){
            Set<String> enchantmentIds = enchantment.getEnchantmentMap().keySet();
            if(entity instanceof ITriggerProfile triggerProfile){
                for(String enchantmentId : enchantmentIds){
                    EnchantmentDefinition enchantmentDefinition = enchantments.get(enchantmentId);
                    if(enchantmentDefinition == null) continue;
                    for (TriggerRegistry.TriggerTemplate<EntityEvent> triggerTemplate : enchantmentDefinition.getTriggerTemplates()) {
                        triggerProfile.getTriggerProfile().unregister(triggerTemplate);
                    }
                }
            }
            enchantment.getEnchantmentMap().clear();
        }
    }

    /**
     * 更新实体身上的附魔状态
     */
    public static void updateEnchantment(Entity entity){
        if(entity instanceof IEnchantment iEnchantment){
            iEnchantment.updateEnchantment();
        }
    }

    /**
     * 属性附魔 NBT 标签。
     */
    public static final Tag<BinaryTag> ENCHANTMENT_DATA = Tag.NBT("enchantment_data");


    /**
     * 按列表顺序添加附魔
     * 如果列表为空则清空附魔
     * @param itemStack
     * @param enchantments
     * @return
     */
    public static ItemStack writeEnchantment(ItemStack itemStack, List<EnchantmentNBTData> enchantments) {
        if (itemStack == null) {
            return null;
        }
        if (enchantments == null || enchantments.isEmpty()) {
            return itemStack.withTag(ENCHANTMENT_DATA, null);
        }

        List<BinaryTag> tags = new ArrayList<>(enchantments.size());
        for (EnchantmentNBTData enchantmentData : enchantments) {
            tags.add(encodeAttribute(enchantmentData));
        }
        return itemStack.withTag(ENCHANTMENT_DATA, ListBinaryTag.listBinaryTag(BinaryTagTypes.COMPOUND, tags));
    }

    /**
     * 按列表顺序添加附魔
     * 如果列表为空时不写入内容
     * @param builder
     * @param enchantments
     * @return
     */
    public static void writeEnchantment(ItemStack.Builder builder, List<EnchantmentNBTData> enchantments) {
        if (builder == null || enchantments == null || enchantments.isEmpty()) {
            return;
        }
        List<BinaryTag> tags = new ArrayList<>(enchantments.size());
        for (EnchantmentNBTData enchantmentData : enchantments) {
            tags.add(encodeAttribute(enchantmentData));
        }
        builder.setTag(ENCHANTMENT_DATA, ListBinaryTag.listBinaryTag(BinaryTagTypes.COMPOUND, tags));
    }


    /**
     * 删除物品上指定 UUID 的附魔并返回新物品。
     *
     * @param itemStack 物品
     * @param uuid 附魔 UUID
     * @return 删除后的新物品
     */
    public static ItemStack removeEnchantmentFromItem(ItemStack itemStack, String uuid) {
        if (itemStack == null || uuid == null) {
            return itemStack;
        }
        List<EnchantmentNBTData> enchantments = getItemEnchantmentNBTData(itemStack);
        enchantments.removeIf(enchantmentNBTData -> uuid.equals(enchantmentNBTData.getUuid()));
        return writeEnchantment(itemStack, enchantments);
    }

    /**
     * 修改物品上指定 UUID 的附魔并返回新物品。
     *
     * <p>UUID 已存在时替换对应附魔，不存在时追加为新附魔。</p>
     *
     * @param itemStack 物品
     * @param uuid 附魔 UUID
     * @param enchantmentNBTData 新的附魔数据
     * @return 修改后的新物品
     */
    public static ItemStack modifyEnchantmentOnItem(ItemStack itemStack, String uuid, EnchantmentNBTData enchantmentNBTData){
        if (itemStack == null || uuid == null || enchantmentNBTData == null) {
            return itemStack;
        }

        List<EnchantmentNBTData> enchantments = getItemEnchantmentNBTData(itemStack);
        boolean replaced = false;
        for (int index = 0; index < enchantments.size(); index++) {
            if (uuid.equals(enchantments.get(index).getUuid())) {
                enchantments.set(index, enchantmentNBTData);
                replaced = true;
                break;
            }
        }

        if (!replaced) {
            enchantments.add(enchantmentNBTData);
        }
        return writeEnchantment(itemStack, enchantments);
    }

    /**
     * 在物品附魔数据上追加一条附魔并返回新物品。
     *
     * @param itemStack 物品
     * @param enchantmentNBTData 附魔数据
     * @return 追加后的新物品
     */
    public static ItemStack addAttributeToItem(ItemStack itemStack, EnchantmentNBTData enchantmentNBTData) {
        if (itemStack == null || enchantmentNBTData == null) {
            return itemStack;
        }
        List<EnchantmentNBTData> enchantments = getItemEnchantmentNBTData(itemStack);
        enchantments.add(enchantmentNBTData);
        return writeEnchantment(itemStack, enchantments);
    }


    /**
     * 从物品上面重新获取附魔属性
     * @param itemStack
     * @return
     */
    public static List<EnchantmentNBTData> getItemEnchantmentNBTData(ItemStack itemStack) {
        List<EnchantmentNBTData> enchantments = new ArrayList<>();
        //获取物品的 NBT 标签
        BinaryTag binaryTag = itemStack == null ? null : itemStack.getTag(ENCHANTMENT_DATA);
        if(binaryTag instanceof ListBinaryTag listTag){
            for(BinaryTag element : listTag){
                if(element instanceof CompoundBinaryTag compoundTag){
                    EnchantmentNBTData enchantmentNBTData = parseAttributeTag(compoundTag);
                    if(enchantmentNBTData != null){
                        enchantments.add(enchantmentNBTData);
                    }
                }
            }
        }
        return enchantments;
    }

    /**
     * 编码单条附魔为复合标签。
     *
     * <p>uuid 为 null 时使用随机 UUID 编码，避免写入无效身份。</p>
     *
     * @param enchantmentNBTData 附魔数据
     * @return 属性复合标签
     */
    private static CompoundBinaryTag encodeAttribute(EnchantmentNBTData enchantmentNBTData) {
        EnchantmentDefinition enchantmentDefinition = enchantments.get(enchantmentNBTData.getEnchantmentId());
        List<String> descriptionList = new ArrayList<>();
        String icon = "";
        if (enchantmentDefinition != null) {
            descriptionList.addAll(enchantmentDefinition.getDescription());
            icon = enchantmentDefinition.getIcon();
        }
        ListBinaryTag descriptionListBinary= descriptionList.stream()
                .map(StringBinaryTag::stringBinaryTag)
                .collect(ListBinaryTag.toListTag());
        return CompoundBinaryTag.builder()
                .putString("uuid", enchantmentNBTData.getUuid())
                .putString("enchantment_id", enchantmentNBTData.getEnchantmentId())
                .putInt("level", enchantmentNBTData.getLevel())
                .put("description", descriptionListBinary)
                .putString("icon", icon)
                .build();
    }

    /**
     * 解析单个自定义属性标签
     * @param compoundTag
     * @return
     */
    @Nullable
    private static EnchantmentNBTData parseAttributeTag(CompoundBinaryTag compoundTag) {
        String uuid = compoundTag.getString("uuid");
        int level = compoundTag.getInt("level");
        String enchantmentId = compoundTag.getString("enchantment_id");
        if(uuid.isEmpty() || level == 0 || enchantmentId.isEmpty()) return null;
        return new EnchantmentNBTData(enchantmentId, level, uuid);
    }

}
