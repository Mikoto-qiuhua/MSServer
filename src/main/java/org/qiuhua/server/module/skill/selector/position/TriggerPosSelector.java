package org.qiuhua.server.module.skill.selector.position;

import java.util.List;

import net.minestom.server.coordinate.Pos;
import org.qiuhua.server.base.skill.selector.IPosSelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择触发者坐标的选择器。
 */
public class TriggerPosSelector extends AbstractPosSelector {

    /**
     * 预编译三轴偏移参数。
     */
    @Override
    public void init() {
        initOffsets();
    }

    /**
     * 获取触发者当前位置。
     *
     * @param metadata 技能元数据
     * @return 触发者不存在时返回空列表
     */
    @Override
    public List<Pos> selectPos(SkillMetadata metadata) {
        return metadata.getTrigger() == null ? List.of()
                : List.of(applyConfiguredOffset(metadata.getTrigger().getPosition(), metadata));
    }
}
