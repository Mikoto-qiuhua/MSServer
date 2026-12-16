package org.qiuhua.server.base.loot.loots;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.loot.AbstractLoot;
import org.qiuhua.server.base.loot.LootType;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.Map;

/** 参与加权抽取，命中时消耗一次抽取机会。 */
public final class EmptyLoot extends AbstractLoot {

    public EmptyLoot(LootType lootType, Map<?, ?> data) {
        super(lootType, data);
    }

    @Override
    @Nullable
    public ILootResult result(RPGPlayer rpgPlayer, Map<String, Object> variables) {
        return null;
    }
}
