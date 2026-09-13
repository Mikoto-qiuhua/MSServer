package org.qiuhua.server.utils;

import net.kyori.adventure.text.Component;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.itemlib.ItemManager;

import java.util.List;
import java.util.Map;

public class ItemUtils {

    /**
     * 获取物品自定义名称
     * @return
     */
    public static String getCustomName(ItemStack itemStack) {
        if(itemStack == null) return "";
        Component customName = itemStack.get(DataComponents.CUSTOM_NAME);
        return customName != null ? customName.toString() : "";
    }

    /**
     * 获取物品材质
     * @return
     */
    public static String getMaterial(ItemStack itemStack) {
        return itemStack.material().name();
    }

    /**
     * 物品是否存在
     * @return
     */
    public static boolean isExists(ItemStack itemStack) {
        return itemStack != null && !itemStack.isAir();
    }

    /**
     * 判断名称是否一样
     * @param name
     * @return
     */
    public static boolean hasCustomName(ItemStack itemStack, String name) {
        if(itemStack == null) return false;
        Component customName = itemStack.get(DataComponents.CUSTOM_NAME);
        return customName != null && customName.toString().equals(name);
    }

    /**
     * 判断材质是否一样
     * @param material
     * @return
     */
    public static boolean hasMaterial(ItemStack itemStack, String material) {
        return itemStack != null && itemStack.material().name().equals(material);
    }

    /**
     * 判断材质是否一样
     * @param material
     * @return
     */
    public static boolean hasMaterial(ItemStack itemStack, Material material) {
        return itemStack != null && itemStack.material() == material;
    }

    /**
     * 判断两个物品是否可堆叠。
     *
     * @param first 第一个物品
     * @param second 第二个物品
     * @return 是否可堆叠
     */
    public static boolean isStacking(ItemStack first, ItemStack second) {
        if (first == null || second == null || first.isAir() || second.isAir()) {
            return false;
        }
        return first.isSimilar(second);
    }

    /**
     * 判断是否有这个自定义tag
     * @param tagPath Tag 路径 (如 "equip.type" 或 "enchantment.slot1.level")
     * @param expectedValue 如果为 null 只检查是否存在
     * @return
     */
    public static boolean hasTag(ItemStack itemStack, String tagPath, Object expectedValue){
        Map<String, Object> tagMap = TagMapToNbtConverter.getItemTagMap(itemStack);
        if (tagMap.isEmpty()) {
            return false;
        }
        // 使用路径查找
        Object actualValue = TagMapToNbtConverter.getByPath(tagMap, tagPath);
        //如果为 null 只检查是否存在
        if(expectedValue == null) {
            return actualValue != null;
        }
        //如果都是字符串
        if(actualValue instanceof String && expectedValue instanceof String){
            return actualValue.equals(expectedValue);
        }
        //如果目标是列表
        if(actualValue instanceof List<?> list){
            return list.contains(expectedValue);
        }
        return actualValue == expectedValue;
    }

    /**
     * 查找指定的nbt值
     * @param itemStack
     * @param tagPath
     * @return
     */
    @Nullable
    public static Object getTag(ItemStack itemStack, String tagPath){
        Map<String, Object> tagMap = TagMapToNbtConverter.getItemTagMap(itemStack);
        return TagMapToNbtConverter.getByPath(tagMap, tagPath);
    }



}
