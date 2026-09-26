package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.ItemUtils;

import java.util.List;

/**
 * 检查玩家指定自定义槽位物品的 NBT 路径值。
 */
public class SlotItemNbtCondition implements IEntityCondition {

    /**
     * RPGPlayer 自定义槽位 ID，对应 slotDataMap 的键。
     */
    @ConfigField("slot")
    @Getter @Setter
    private String slotId = "";

    /**
     * 物品自定义 NBT 路径，使用点号分隔，例如 weapon.type。
     */
    @ConfigField("path")
    @Getter @Setter
    private String tagPath = "";

    /**
     * 期望的 NBT 标量值；字符串和数值精确匹配，布尔值忽略大小写。
     */
    @ConfigField("value")
    @Getter @Setter
    private String expectedValue;

    /**
     * 仅检查 RPGPlayer 指定槽位中非空物品的 NBT 值；配置或数据缺失时返回 false。
     *
     * @param entity 当前被检查的实体
     * @param metadata 技能执行上下文
     * @return 指定路径的 NBT 值符合条件时为 true
     */
    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        if (!(entity instanceof RPGPlayer player)
                || slotId == null || slotId.isBlank()
                || tagPath == null || tagPath.isBlank()
                || expectedValue == null) {
            return false;
        }

        AbstractSlotData slotData = player.getSlotDataMap().get(slotId);
        if (slotData == null) {
            return false;
        }

        ItemStack itemStack = slotData.getItemStack();
        if (itemStack == null || itemStack.isAir()) {
            return false;
        }

        return matchesValue(ItemUtils.getTag(itemStack, tagPath), expectedValue);
    }

    private boolean matchesValue(Object actualValue, String expectedValue) {
        if (actualValue instanceof List<?> values) {
            return values.stream().anyMatch(value -> matchesValue(value, expectedValue));
        }
        if (actualValue instanceof String stringValue) {
            return stringValue.equals(expectedValue);
        }
        if (actualValue instanceof Number number) {
            return number.toString().equals(expectedValue);
        }
        return actualValue instanceof Boolean booleanValue
                && booleanValue.toString().equalsIgnoreCase(expectedValue);
    }
}
