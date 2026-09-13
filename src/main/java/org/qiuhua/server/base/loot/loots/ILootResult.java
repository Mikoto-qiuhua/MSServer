package org.qiuhua.server.base.loot.loots;

import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.loot.LootType;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 已生成但尚未发放的战利品结果。
 */
public interface ILootResult {

    /**
     * 获取结果类型。
     * @return 战利品类型
     */
    LootType getLootType();

    /**
     * 获取用于界面或提示展示的图标。
     * @return 展示图标
     */
    ItemStack getDisplayItem();

    /**
     * 执行战利品结果
     * @param rpgPlayer
     * @return
     */
    boolean run(RPGPlayer rpgPlayer);

}
