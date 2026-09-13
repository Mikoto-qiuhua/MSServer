package org.qiuhua.server.module.skill.selector.entity;

import java.util.Collection;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 范围类实体选择器的公共实现。
 */
abstract class AbstractEntityRangeSelector extends AbstractTargetTypeSelector {

    @ConfigField(value = "q", defaultValue = "4.0")
    private String queryMargin = "4.0";

    private PlaceholderDouble queryMarginPlaceholder;

    /**
     * 预编译运行时数值参数。
     */
    public void init() {
        initTargetTypeSelector();
        queryMarginPlaceholder = PlaceholderManager.doubleValue(queryMargin, 4.0);
    }

    /**
     * 查询指定中心和半径附近的候选实体。
     *
     * @param metadata 技能元数据
     * @param center 查询中心
     * @param queryRadius 几何范围半径
     * @return 候选实体集合；施法者没有所在实例时返回空集合
     */
    protected Collection<Entity> getNearbyEntities(SkillMetadata metadata, Pos center, double queryRadius) {
        Entity caster = metadata.getCaster();
        if (caster.getInstance() == null) {
            return java.util.List.of();
        }
        double queryMarginValue = Math.max(0.0, queryMarginPlaceholder.get(metadata, null));
        return caster.getInstance().getNearbyEntities(center, Math.max(0.0, queryRadius) + queryMarginValue);
    }

    /**
     * 获取本次范围查询的中心坐标。
     *
     * @param metadata 技能元数据
     * @return 范围中心坐标
     */
    protected Pos getCenter(SkillMetadata metadata) {
        return metadata.getCaster().getPosition();
    }
}
