package org.qiuhua.server.module.skill.selector.entity;

import java.util.List;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择范围内指定类别目标的选择器。
 */
public class EntitiesInRadiusSelector extends AbstractSortedEntityRangeSelector {

    @ConfigField(value = "r", defaultValue = "5.0")
    private String radius = "5.0";

    private PlaceholderDouble radiusPlaceholder;

    /**
     * 初始化半径配置。
     */
    @Override
    public void init() {
        super.init();
        radiusPlaceholder = PlaceholderManager.doubleValue(radius, 5.0);
    }

    /**
     * 选择球形范围内的实体。
     *
     * @param metadata 技能元数据
     * @return 命中的实体列表
     */
    @Override
    public List<Entity> selectEntities(SkillMetadata metadata) {
        Pos center = getCenter(metadata);
        double radiusValue = Math.max(0.0, radiusPlaceholder.get(metadata, null));
        return selectEntitiesInRange(metadata, center, radiusValue);
    }

    /**
     * 判断实体碰撞箱是否与球形范围相交。
     *
     * @param entity 待判断实体
     * @param metadata 技能元数据
     * @param center 球心
     * @return 是否命中球形范围
     */
    @Override
    protected boolean isInShape(Entity entity, SkillMetadata metadata, Pos center) {
        double radiusValue = Math.max(0.0, radiusPlaceholder.get(metadata, null));
        return EntitySelectionGeometry.intersectsSphereShell(entity, center, 0.0, radiusValue);
    }
}
