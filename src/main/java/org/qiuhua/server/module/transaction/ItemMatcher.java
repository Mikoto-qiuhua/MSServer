package org.qiuhua.server.module.transaction;

import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.utils.ItemUtils;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 物品匹配条件。
 *
 * <p>自定义物品按物品库 ID 匹配；原版物品按材质匹配且只计入未注册为自定义物品的实例。
 * 属性条件使用物品 NBT 路径匹配，实际值传 {@code null} 时只校验该路径存在。</p>
 *
 * @param itemId 物品库 ID，为 {@code null} 时按原版材质匹配
 * @param material 原版材质，仅在 {@code itemId} 为 {@code null} 时生效
 * @param attributes 额外的物品属性条件
 */
public record ItemMatcher(String itemId, Material material, Map<String, Object> attributes) {

    public ItemMatcher {
        attributes = attributes == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
    }

    /**
     * 创建一个按物品库 ID 匹配的条件。
     *
     * @param itemId 物品库 ID
     * @return 匹配条件
     */
    public static ItemMatcher ofItem(String itemId) {
        return new ItemMatcher(itemId, null, Map.of());
    }

    /**
     * 创建一个按原版材质匹配的条件。
     *
     * @param material 原版材质
     * @return 匹配条件
     */
    public static ItemMatcher ofMaterial(Material material) {
        return new ItemMatcher(null, material, Map.of());
    }

    /**
     * @return 是否至少指定了一种物品识别方式
     */
    public boolean isValid() {
        return (itemId != null && !itemId.isBlank()) || material != null;
    }

    /**
     * 判断物品是否满足当前条件。
     *
     * @param itemStack 待检查物品
     * @return 是否匹配
     */
    public boolean matches(ItemStack itemStack) {
        if (itemStack == null || itemStack.isAir()) {
            return false;
        }
        String stackItemId = ItemManager.getItemId(itemStack);
        if (itemId != null && !itemId.isBlank()) {
            if (!itemId.equals(stackItemId)) {
                return false;
            }
        } else if (material != null) {
            // 原版材质匹配只计入没有物品库实例数据的物品
            if (stackItemId != null || itemStack.material() != material) {
                return false;
            }
        } else {
            return false;
        }
        for (Map.Entry<String, Object> entry : attributes.entrySet()) {
            if (!ItemUtils.hasTag(itemStack, entry.getKey(), entry.getValue())) {
                return false;
            }
        }
        return true;
    }
}
