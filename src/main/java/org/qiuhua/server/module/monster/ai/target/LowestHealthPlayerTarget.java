package org.qiuhua.server.module.monster.ai.target;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityCreature;
import net.minestom.server.entity.ai.TargetSelector;
import org.jetbrains.annotations.Nullable;

public class LowestHealthPlayerTarget extends TargetSelector {

    /**
     * 血量最低的玩家
     * @param entityCreature
     */
    public LowestHealthPlayerTarget(EntityCreature entityCreature) {
        super(entityCreature);
    }

    /**
     * @return
     */
    @Override
    public @Nullable Entity findTarget() {
        return null;
    }
}
