package org.qiuhua.server.module.skill.selector.entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择施法者与当前目标连线附近指定类别目标的选择器。
 */
public class LivingInLineSelector extends AbstractEntityRangeSelector implements IEntitySelector {

    @ConfigField(value = "r", defaultValue = "1.0")
    private String radius = "1.0";

    @ConfigField(value = "o", defaultValue = "false")
    private boolean fromOrigin = false;

    private PlaceholderDouble radiusPlaceholder;

    /**
     * 预编译连线与目标类别配置。
     */
    @Override
    public void init() {
        super.init();
        radiusPlaceholder = PlaceholderManager.doubleValue(radius, 1.0);
    }

    /**
     * 选择当前连线附近符合目标类别的实体。
     *
     * @param metadata 技能元数据
     * @return 位于连线有效宽度内的实体列表
     */
    @Override
    public List<Entity> selectEntities(SkillMetadata metadata) {
        Entity caster = metadata.getCaster();
        if (caster.getInstance() == null || metadata.getTargets().isEmpty()) {
            return List.of();
        }
        Entity target = metadata.getTargets().getFirst();
        if (target.isRemoved() || target.getInstance() != caster.getInstance()) {
            return List.of();
        }
        Pos start = fromOrigin && metadata.getOriginPos() != null ? metadata.getOriginPos() : caster.getPosition();
        Pos end = target.getPosition();
        double radiusValue = Math.max(0.0, radiusPlaceholder.get(metadata, null));
        Collection<Entity> nearbyEntities = getNearbyEntities(metadata, start.add(end).div(2.0), start.distance(end) / 2.0 + radiusValue);
        List<Entity> result = new ArrayList<>();
        for (Entity entity : nearbyEntities) {
            if (!isEntityEligible(caster, entity)) {
                continue;
            }
            if (EntitySelectionGeometry.intersectsCapsule(entity, start, end, radiusValue)) {
                result.add(entity);
            }
        }
        return result;
    }

}
