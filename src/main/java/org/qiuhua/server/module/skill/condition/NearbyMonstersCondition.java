package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 附近怪物数量条件。
 * <p>
 * 以当前被检查实体的位置为基准，统计球形范围内符合怪物 ID 筛选的项目怪物实体数量，
 * 并按 {@code n} 数值比较表达式判断数量是否满足要求。
 * </p>
 */
public class NearbyMonstersCondition implements IEntityCondition {

    /**
     * 查询半径表达式，单位为方块，支持占位符；负数按 0 处理。
     */
    @ConfigField(value = "r", defaultValue = "5.0")
    @Getter @Setter
    private String radius = "5.0";

    /**
     * 怪物 ID 白名单，使用逗号或 {@code |} 分隔；为空时统计全部项目怪物。
     */
    @ConfigField(value = "m", defaultValue = "")
    @Getter @Setter
    private String monsterIds = "";

    /**
     * 怪物数量比较或闭区间表达式，支持占位符；未写比较符时默认要求数量大于等于该值。
     */
    @ConfigField(value = "n", defaultValue = ">=1")
    @Getter @Setter
    private String countExpr = ">=1";

    private PlaceholderDouble radiusPlaceholder;
    private NumericConditionValue countValue;
    private Set<String> monsterIdSet;
    private boolean validExpression;

    /**
     * 预编译范围、怪物 ID 白名单和数量比较配置。
     */
    @Override
    public void init() {
        radiusPlaceholder = PlaceholderManager.doubleValue(radius, 5.0);
        monsterIdSet = Arrays.stream(monsterIds.split("[,|]"))
                .map(String::trim)
                .filter(monsterId -> !monsterId.isEmpty())
                .collect(Collectors.toSet());
        countValue = NumericConditionValue.parse(countExpr, "=");
        validExpression = countValue.isValid();
    }

    /**
     * 检查当前实体周围符合怪物 ID 筛选的怪物数量是否满足数量表达式。
     * <p>
     * 此方法读取当前实例实体集合，必须由技能框架所在的 Minestom tick 线程调用。
     * </p>
     *
     * @param entity 当前被检查的基准实体
     * @param metadata 技能元数据，用于解析范围和数量表达式中的占位符
     * @return 附近匹配怪物数量满足 {@code n} 时为 true
     */
    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        if (!validExpression || entity.getInstance() == null) return false;
        double radiusValue = Math.max(0.0, radiusPlaceholder.get(metadata, entity));
        Pos center = entity.getPosition();
        long count = entity.getInstance().getNearbyEntities(center, radiusValue).stream()
                .filter(candidate -> !candidate.isRemoved())
                .filter(this::matchesMonster)
                .count();
        return countValue.matches(count, metadata, entity);
    }

    /**
     * 判断候选实体是否为配置允许的项目怪物。
     *
     * @param entity 候选实体
     * @return 候选实体是允许统计的怪物时为 true
     */
    private boolean matchesMonster(Entity entity) {
        if (!(entity instanceof AbstractMonsterEntity<?> monster)) return false;
        return monsterIdSet.isEmpty()
                || monsterIdSet.contains(monster.getMonsterId());
    }
}
