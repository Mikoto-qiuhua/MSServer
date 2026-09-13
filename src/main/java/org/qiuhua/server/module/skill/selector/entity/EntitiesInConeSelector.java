package org.qiuhua.server.module.skill.selector.entity;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择施法者前方扇形范围内指定类别目标的选择器。
 */
public class EntitiesInConeSelector extends AbstractSortedEntityRangeSelector {

    /** 扇形最大半径配置。 */
    @ConfigField(value = "r", defaultValue = "16.0")
    private String radius = "16.0";

    /** 扇形总角度配置。 */
    @ConfigField(value = "a", defaultValue = "90.0")
    private String angle = "90.0";

    /** 是否将俯仰角纳入扇形计算。 */
    @ConfigField(value = "p", defaultValue = "false")
    private boolean usePitch = false;

    private PlaceholderDouble radiusPlaceholder;
    private PlaceholderDouble anglePlaceholder;

    /**
     * 预编译扇形角度配置。
     */
    @Override
    public void init() {
        super.init();
        radiusPlaceholder = PlaceholderManager.doubleValue(radius, 16.0);
        anglePlaceholder = PlaceholderManager.doubleValue(angle, 90.0);
    }

    /**
     * 选择施法者前方扇形内的实体。
     *
     * @param metadata 技能元数据
     * @return 命中的实体列表
     */
    @Override
    public java.util.List<Entity> selectEntities(SkillMetadata metadata) {
        Pos center = getCenter(metadata);
        double radiusValue = Math.max(0.0, radiusPlaceholder.get(metadata, null));
        return selectEntitiesInRange(metadata, center, radiusValue);
    }

    /**
     * 判断实体是否命中扇形半径与方向范围。
     *
     * @param entity 待判断实体
     * @param metadata 技能元数据
     * @param center 扇形顶点
     * @return 是否命中扇形
     */
    @Override
    protected boolean isInShape(Entity entity, SkillMetadata metadata, Pos center) {
        double radiusValue = Math.max(0.0, radiusPlaceholder.get(metadata, null));
        if (!EntitySelectionGeometry.intersectsSphereShell(entity, center, 0.0, radiusValue)) {
            return false;
        }
        Pos coneOrigin = center;
        Vec direction = getDirection(coneOrigin).normalize();
        double maximumAngle = Math.max(0.0, Math.min(360.0, anglePlaceholder.get(metadata, null))) / 2.0;
        return EntitySelectionGeometry.intersectsCone(entity, coneOrigin, direction, maximumAngle, usePitch);
    }

    private Vec getDirection(Pos position) {
        double yawRadians = Math.toRadians(position.yaw());
        double pitchRadians = usePitch ? Math.toRadians(position.pitch()) : 0.0;
        return new Vec(-Math.sin(yawRadians) * Math.cos(pitchRadians), -Math.sin(pitchRadians),
                Math.cos(yawRadians) * Math.cos(pitchRadians));
    }
}
