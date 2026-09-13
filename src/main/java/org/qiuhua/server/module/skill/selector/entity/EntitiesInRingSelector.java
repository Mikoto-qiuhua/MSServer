package org.qiuhua.server.module.skill.selector.entity;

import java.util.List;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择环形范围内指定类别目标的选择器。
 */
public class EntitiesInRingSelector extends AbstractSortedEntityRangeSelector {

    @ConfigField(value = "ri", defaultValue = "5.0")
    private String minRadius = "5.0";

    @ConfigField(value = "ro", defaultValue = "10.0")
    private String maxRadius = "10.0";

    private PlaceholderDouble minRadiusPlaceholder;
    private PlaceholderDouble maxRadiusPlaceholder;

    /**
     * 初始化圆环半径配置。
     */
    @Override
    public void init() {
        super.init();
        minRadiusPlaceholder = PlaceholderManager.doubleValue(minRadius, 5.0);
        maxRadiusPlaceholder = PlaceholderManager.doubleValue(maxRadius, 10.0);
    }

    /**
     * 选择圆环范围内的实体。
     *
     * @param metadata 技能元数据
     * @return 命中的实体列表
     */
    @Override
    public List<Entity> selectEntities(SkillMetadata metadata) {
        Pos center = getCenter(metadata);
        double maxRadiusValue = Math.max(0.0, maxRadiusPlaceholder.get(metadata, null));
        return selectEntitiesInRange(metadata, center, maxRadiusValue);
    }

    /**
     * 判断实体碰撞箱是否与圆环相交。
     *
     * @param entity 待判断实体
     * @param metadata 技能元数据
     * @param center 圆环中心
     * @return 是否命中圆环范围
     */
    @Override
    protected boolean isInShape(Entity entity, SkillMetadata metadata, Pos center) {
        double minRadiusValue = Math.max(0.0, minRadiusPlaceholder.get(metadata, null));
        double maxRadiusValue = Math.max(minRadiusValue, maxRadiusPlaceholder.get(metadata, null));
        return EntitySelectionGeometry.intersectsSphereShell(entity, center, minRadiusValue, maxRadiusValue);
    }
}
