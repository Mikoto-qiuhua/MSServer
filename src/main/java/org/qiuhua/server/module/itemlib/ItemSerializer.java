package org.qiuhua.server.module.itemlib;

import com.google.gson.JsonParser;

import net.minestom.server.codec.Transcoder;
import net.minestom.server.item.ItemStack;

import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 提供物品的 JSON 序列化与反序列化。
 */
public class ItemSerializer {


    /**
     * 将物品编码为 JSON 字符串。
     *
     * @param itemStack 物品
     * @return JSON 字符串，编码失败时返回空气物品的 JSON
     */
    public static String serialize(ItemStack itemStack) {
        return serialize(itemStack, null);
    }

    /**
     * 将物品编码为 JSON 字符串。
     * 通常不会在转换成json的时候检查更新
     *
     * @param itemStack 物品
     * @param rpgPlayer 玩家对象 提供玩家对象的话 视为需要根据配置文件刷新
     * @return JSON 字符串，编码失败时返回空气物品的 JSON
     */
    public static String serialize(ItemStack itemStack, RPGPlayer rpgPlayer) {
        try {
            ItemStack actualItemStack = itemStack == null ? ItemStack.AIR : itemStack;
            if (rpgPlayer != null) {
                actualItemStack = ItemManager.updateIfNeeded(actualItemStack, rpgPlayer);
            }
            return ItemStack.CODEC.encode(Transcoder.JSON, actualItemStack)
                    .orElseThrow()
                    .toString();
        } catch (RuntimeException exception) {
            MSLogger.error("物品 JSON 序列化失败", exception);
            return ItemStack.CODEC.encode(Transcoder.JSON, ItemStack.AIR).orElseThrow().toString();
        }
    }

    /**
     * 从 JSON 字符串解码物品。
     *
     * @param json JSON 字符串
     * @return 物品，解码失败时返回空气
     */
    public static ItemStack deserialize(String json) {
        return deserialize(json, null);
    }

    /**
     * 从 JSON 字符串解码物品。
     * 从数据中读取时一定要检查更新
     *
     * @param json JSON 字符串
     * @param rpgPlayer 玩家对象 提供玩家对象的话 视为需要根据配置文件刷新
     * @return 物品，解码失败时返回空气
     */
    public static ItemStack deserialize(String json, RPGPlayer rpgPlayer) {
        try {
            if (json == null || json.isEmpty()) {
                return ItemStack.AIR;
            }
            ItemStack itemStack = ItemStack.CODEC.decode(Transcoder.JSON, JsonParser.parseString(json)).orElseThrow();
            return rpgPlayer != null ? ItemManager.updateIfNeeded(itemStack, rpgPlayer) : itemStack;
        } catch (RuntimeException exception) {
            MSLogger.error("物品 JSON 反序列化失败", exception);
            return ItemStack.AIR;
        }
    }
}
