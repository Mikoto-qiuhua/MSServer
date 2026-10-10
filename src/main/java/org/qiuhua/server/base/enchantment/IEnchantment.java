package org.qiuhua.server.base.enchantment;

import net.minestom.server.entity.LivingEntity;
import org.qiuhua.server.module.enchantment.EnchantmentManager;

import java.util.HashMap;
import java.util.Map;

public interface IEnchantment {

    Map<String, Integer> getEnchantmentMap();

    /**
     * 获取当前实体
     * @return
     */
    LivingEntity getEntity();


    /**
     * 更新当前的附魔状态
     * 先清理旧状态，再逐项检查并恢复，避免尚未激活的候选附魔参与冲突检查。
     */
    default void updateEnchantment(){
        Map<String, Integer> map = new HashMap<>(getEnchantmentMap());
        EnchantmentManager.clearEntityEnchantment(getEntity());
        map.forEach((key, value) -> {
            EnchantmentManager.setEntityEnchantment(key, value, getEntity());
        });
    }

}
