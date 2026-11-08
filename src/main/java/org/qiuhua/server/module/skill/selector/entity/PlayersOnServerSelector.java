package org.qiuhua.server.module.skill.selector.entity;

import java.util.ArrayList;
import java.util.List;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择服务端全部在线玩家的选择器。
 */
public class PlayersOnServerSelector implements IEntitySelector {

    /**
     * 选择跨实例的全部在线玩家。
     *
     * @param metadata 技能元数据
     * @return 在线玩家列表
     */
    @Override
    public List<Entity> selectEntities(SkillMetadata metadata) {
        return MinecraftServer.getConnectionManager().getOnlinePlayers().stream()
                .filter(AbstractTargetTypeSelector::isPlayerTargetEligible)
                .map(player -> (Entity) player)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }
}
