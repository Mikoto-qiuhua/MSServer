package org.qiuhua.server.module.skill.selector.position;

import java.util.List;

import net.minestom.server.coordinate.Pos;
import org.qiuhua.server.base.skill.selector.IPosSelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择技能原点坐标的选择器。
 */
public class OriginPosSelector extends AbstractPosSelector {

    /**
     * 预编译三轴偏移参数。
     */
    @Override
    public void init() {
        initOffsets();
    }

    /**
     * 获取技能原点，缺失时回退至施法者当前位置。
     *
     * @param metadata 技能元数据
     * @return 技能原点坐标列表
     */
    @Override
    public List<Pos> selectPos(SkillMetadata metadata) {
        Pos origin = metadata.getOriginPos() == null ? metadata.getCaster().getPosition() : metadata.getOriginPos();
        return List.of(applyConfiguredOffset(origin, metadata));
    }
}
