package org.qiuhua.server.arcartx.core.keybind;

import net.minestom.server.entity.Player;
import org.qiuhua.server.arcartx.core.config.key.client.ClientKeyElement;
import org.qiuhua.server.arcartx.core.config.key.group.KeyGroupElement;
import org.qiuhua.server.arcartx.core.config.key.simple.SimpleKeyElement;
import org.qiuhua.server.arcartx.util.collections.KeyCallBack;
import org.qiuhua.server.arcartx.util.collections.PlayerCallBack;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.*;

public class ArcartXKeyBindRegistry {

    /** 客户端按键绑定映射表 (键名 -> 客户端按键元素) */
    public static final LinkedHashMap<String, ClientKeyElement> clientKeyBind = new LinkedHashMap<>();

    /** 简单按键绑定映射表 (键名 -> 简单按键元素) */
    public static final Map<String, SimpleKeyElement> simpleKeyBind = new HashMap<>();

    /** 按键组映射表 */
    public static final HashMap<String, KeyGroupElement> keyGroupBind = new HashMap<>();

    /**
     * 注册简单按键绑定（仅按键组合）
     *
     * @param keyName 按键名称
     * @param keys 按键组合列表
     */
    public static void registerSimpleKeyBind(String keyName, List<String> keys) {
        SimpleKeyElement simpleKeyElement = new SimpleKeyElement(keyName, keys);
        simpleKeyBind.put(keyName, simpleKeyElement);
        MSLogger.debug("注册AX简单按键, 按键名称 {}, 按键列表 {}", keyName, keys);
    }

    /**
     * 注册简单按键绑定（带回调）
     *
     * @param keyName 按键名称
     * @param keys 按键组合列表
     * @param callBack 按键回调
     */
    public static void registerSimpleKeyBind(String keyName, List<String> keys, KeyCallBack callBack) {
        SimpleKeyElement simpleKeyElement = new SimpleKeyElement(keyName, keys);
        simpleKeyElement.setCallBack(callBack);
        simpleKeyBind.put(keyName, simpleKeyElement);
    }


    /**
     * 注册简单按键绑定（带按下和释放回调）
     *
     * @param keyName 按键名称
     * @param keys 按键组合列表
     * @param onPress 按下回调
     * @param onRelease 释放回调（可为null）
     */
    public static void registerSimpleKeyBind(String keyName, List<String> keys, PlayerCallBack onPress, PlayerCallBack onRelease) {
        SimpleKeyElement simpleKeyElement = new SimpleKeyElement(keyName,keys);
        simpleKeyElement.setCallBack(new KeyCallBack() {
            @Override
            public void onPress(RPGPlayer rpgPlayer){
                onPress.call(rpgPlayer);
            }

            @Override
            public void onRelease(RPGPlayer rpgPlayer){
                if(onRelease != null){
                    onRelease.call(rpgPlayer);
                }
            }
        });
        simpleKeyBind.put(keyName, simpleKeyElement);
    }

    /**
     * 注册客户端按键绑定（仅基本配置）
     *
     * @param keyName 按键名称
     * @param category 分类
     * @param defaultKey 默认按键
     */
    public static void registerClientKeyBind(String keyName, String category, String defaultKey) {
        ClientKeyElement clientKeyElement = new ClientKeyElement(keyName, category, defaultKey);
        clientKeyBind.put(keyName, clientKeyElement);
    }

    /**
     * 注册客户端按键绑定（带回调）
     *
     * @param keyName 按键名称
     * @param category 分类
     * @param defaultKey 默认按键
     * @param callBack 按键回调
     */
    public static void registerClientKeyBind(String keyName, String category, String defaultKey, KeyCallBack callBack) {
        ClientKeyElement clientKeyElement = new ClientKeyElement(keyName, category, defaultKey);
        clientKeyElement.setCallBack(callBack);
        clientKeyBind.put(keyName, clientKeyElement);
    }


    /**
     * 注册客户端按键绑定（带按下和释放回调）
     *
     * @param keyName 按键名称
     * @param category 分类
     * @param defaultKey 默认按键
     * @param onPress 按下回调
     * @param onRelease 释放回调（可为null）
     */
    public static void registerClientKeyBind(String keyName, String category, String defaultKey, PlayerCallBack onPress, PlayerCallBack onRelease) {
        ClientKeyElement clientKeyElement = new ClientKeyElement(keyName, category, defaultKey);
        clientKeyElement.setCallBack(new KeyCallBack(){
            @Override
            public void onPress(RPGPlayer rpgPlayer) {
                onPress.call(rpgPlayer);
            }

            @Override
            public void onRelease(RPGPlayer rpgPlayer) {
                if (onRelease != null) {
                    onRelease.call(rpgPlayer);
                }
            }
        });
        clientKeyBind.put(keyName, clientKeyElement);
    }

    /**
     * 注册按键组绑定
     *
     * @param id 按键组id
     * @param keys 按键列表
     * @param interval 间隔
     */
    public static void registerKeyGroupBind(String id, List<String> keys, int interval){
        KeyGroupElement keyGroupElement = new KeyGroupElement(id, keys, interval);
        keyGroupBind.put(id, keyGroupElement);
    }

    /**
     * 注册按键组绑定（带回调）
     *
     * @param id 按键组id
     * @param keys 按键列表
     * @param interval 间隔
     * @param callBack 按键回调
     */
    public static void registerKeyGroupBind(String id, List<String> keys, int interval, KeyCallBack callBack){
        KeyGroupElement keyGroupElement = new KeyGroupElement(id, keys, interval);
        keyGroupElement.setCallBack(callBack);
        keyGroupBind.put(id, keyGroupElement);
    }

    /**
     * 注册按键组绑定（带按下和释放回调）
     *
     * @param id 按键组id
     * @param keys 按键列表
     * @param interval 间隔
     * @param onPress 按下回调
     * @param onRelease 释放回调（可为null）
     */
    public static void registerKeyGroupBind(String id, List<String> keys, int interval, PlayerCallBack onPress, PlayerCallBack onRelease){
        KeyGroupElement keyGroupElement = new KeyGroupElement(id, keys, interval);
        keyGroupElement.setCallBack(new KeyCallBack(){
            @Override
            public void onPress(RPGPlayer rpgPlayer) {
                onPress.call(rpgPlayer);
            }

            @Override
            public void onRelease(RPGPlayer rpgPlayer) {
                if (onRelease != null) {
                    onRelease.call(rpgPlayer);
                }
            }
        });
        keyGroupBind.put(id, keyGroupElement);
    }


    /**
     * 注销简单按键绑定
     *
     * @param keyName 按键名称
     */
    public static void unRegisterSimpleKeyBind(String keyName) {
        simpleKeyBind.remove(keyName);
    }

    /**
     * 注销客户端按键绑定
     *
     * @param keyName 按键名称
     */
    public static void unRegisterClientKeyBind(String keyName) {
        clientKeyBind.remove(keyName);
    }



}
