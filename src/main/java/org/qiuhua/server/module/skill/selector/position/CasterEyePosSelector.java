package org.qiuhua.server.module.skill.selector.position;

import java.util.List;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.skill.selector.IPosSelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择施法者眼睛坐标的选择器。
 */
public class CasterEyePosSelector extends AbstractPosSelector {

    /**
     * 预编译三轴偏移参数。
     */
    @Override
    public void init() {
        initOffsets();
    }

    /**
     * 获取施法者眼睛位置并保留朝向。
     *
     * @param metadata 技能元数据
     * @return 仅包含施法者眼睛坐标的列表
     */
    @Override
    public List<Pos> selectPos(SkillMetadata metadata) {
        Entity caster = metadata.getCaster();
        return List.of(applyConfiguredOffset(caster.getPosition().add(0.0, caster.getEyeHeight(), 0.0), metadata));
    }
}
