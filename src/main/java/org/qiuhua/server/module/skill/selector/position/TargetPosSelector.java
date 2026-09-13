package org.qiuhua.server.module.skill.selector.position;

import java.util.List;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.skill.selector.IPosSelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择当前第一个实体目标坐标的选择器。
 */
public class TargetPosSelector extends AbstractPosSelector {

    /**
     * 预编译三轴偏移参数。
     */
    @Override
    public void init() {
        initOffsets();
    }

    /**
     * 获取第一个未移除实体目标的位置。
     *
     * @param metadata 技能元数据
     * @return 目标不存在时返回空列表
     */
    @Override
    public List<Pos> selectPos(SkillMetadata metadata) {
        if (metadata.getTargets().isEmpty()) {
            return List.of();
        }
        Entity target = metadata.getTargets().getFirst();
        return target.isRemoved() ? List.of() : List.of(applyConfiguredOffset(target.getPosition(), metadata));
    }
}
