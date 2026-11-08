package org.qiuhua.server.module.skill.selector.entity;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 按目标类别筛选实体的公共实现。
 */
abstract class AbstractTargetTypeSelector {

    /** 目标类别：player 为玩家，ai 为智能实体。 */
    @ConfigField(value = "t", defaultValue = "ai")
    private String targetType = "ai";

    /** 智能实体允许的怪物 ID 列表。 */
    @ConfigField(value = "m", defaultValue = "")
    private String monsterIds = "";

    /** 是否排除施法者自身。 */
    @ConfigField(value = "x", defaultValue = "true")
    private boolean excludeCaster = true;

    private Set<String> monsterIdSet;

    /**
     * 预解析怪物 ID 配置。
     */
    protected void initTargetTypeSelector() {
        monsterIdSet = Arrays.stream(monsterIds.split("[,|]"))
                .map(String::trim)
                .filter(monsterId -> !monsterId.isEmpty())
                .map(monsterId -> monsterId.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }

    /**
     * 判断实体是否符合目标类别与怪物 ID 限制。
     *
     * @param entity 待判断实体
     * @return 是否可作为目标
     */
    protected boolean isTargetTypeEligible(Entity entity) {
        if ("player".equalsIgnoreCase(targetType)) {
            return entity instanceof RPGPlayer;
        }
        if (!(entity instanceof AbstractAiEntity)) {
            return false;
        }
        if (!(entity instanceof AbstractMonsterEntity<?> monsterEntity)) {
            return monsterIdSet.isEmpty();
        }
        return monsterIdSet.isEmpty() || monsterIdSet.contains(monsterEntity.getMonsterId().toLowerCase(Locale.ROOT));
    }

    /**
     * 判断实体能否进入需要排除施法者的目标选择结果。
     *
     * @param caster 技能施法者
     * @param entity 待判断实体
     * @return 是否满足存活、施法者过滤和目标类别条件
     */
    protected boolean isEntityEligible(Entity caster, Entity entity) {
        return !entity.isRemoved() && isPlayerTargetEligible(entity)
                && (!excludeCaster || !entity.equals(caster)) && isTargetTypeEligible(entity);
    }

    /**
     * 玩家目标仅允许生存或冒险模式。
     *
     * @param entity 待判断实体
     * @return 非玩家实体或生存、冒险模式玩家返回 true
     */
    static boolean isPlayerTargetEligible(Entity entity) {
        if (!(entity instanceof Player player)) {
            return true;
        }
        GameMode gameMode = player.getGameMode();
        return gameMode == GameMode.SURVIVAL || gameMode == GameMode.ADVENTURE;
    }
}
