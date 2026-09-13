package org.qiuhua.server.module.skill.selector.entity;

import net.minestom.server.coordinate.Pos;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择技能原点环形范围内指定类别目标的选择器。
 */
public class EntitiesInRingNearOriginSelector extends EntitiesInRingSelector {

    /**
     * 获取技能原点作为范围中心。
     *
     * @param metadata 技能元数据
     * @return 技能原点，缺失时使用施法者坐标
     */
    @Override
    protected Pos getCenter(SkillMetadata metadata) {
        return metadata.getOriginPos() == null ? metadata.getCaster().getPosition() : metadata.getOriginPos();
    }
}
