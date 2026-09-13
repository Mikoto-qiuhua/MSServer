package org.qiuhua.server.module.skill.selector.position;

import java.util.List;

import net.minestom.server.coordinate.Pos;
import org.qiuhua.server.base.skill.selector.IPosSelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择施法者脚底坐标的选择器。
 */
public class CasterPosSelector extends AbstractPosSelector {

    /**
     * 预编译三轴偏移参数。
     */
    @Override
    public void init() {
        initOffsets();
    }

    /**
     * 获取施法者当前位置。
     *
     * @param metadata 技能元数据
     * @return 仅包含施法者坐标的列表
     */
    @Override
    public List<Pos> selectPos(SkillMetadata metadata) {
        return List.of(applyConfiguredOffset(metadata.getCaster().getPosition(), metadata));
    }
}
