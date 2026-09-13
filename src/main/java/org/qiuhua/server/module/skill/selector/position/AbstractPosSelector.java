package org.qiuhua.server.module.skill.selector.position;

import net.minestom.server.coordinate.Pos;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.selector.IPosSelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 单坐标选择器的公共偏移实现。
 */
abstract class AbstractPosSelector implements IPosSelector {

    /** 基于坐标朝向的前后偏移。 */
    @ConfigField(value = "of", defaultValue = "0.0")
    private String forwardOffset = "0.0";

    /** 基于坐标朝向的左右偏移。 */
    @ConfigField(value = "os", defaultValue = "0.0")
    private String sideOffset = "0.0";

    /** 基于世界 Y 轴的上下偏移。 */
    @ConfigField(value = "ou", defaultValue = "0.0")
    private String upOffset = "0.0";

    private PlaceholderDouble forwardOffsetPlaceholder;
    private PlaceholderDouble sideOffsetPlaceholder;
    private PlaceholderDouble upOffsetPlaceholder;

    /**
     * 预编译三轴偏移参数。
     */
    protected void initOffsets() {
        forwardOffsetPlaceholder = PlaceholderManager.doubleValue(forwardOffset, 0.0);
        sideOffsetPlaceholder = PlaceholderManager.doubleValue(sideOffset, 0.0);
        upOffsetPlaceholder = PlaceholderManager.doubleValue(upOffset, 0.0);
    }

    /**
     * 应用前后、左右和上下偏移。
     *
     * @param pos 原始坐标
     * @param metadata 技能元数据
     * @return 偏移后的坐标
     */
    protected Pos applyConfiguredOffset(Pos pos, SkillMetadata metadata) {
        Pos offsetPos = applyOffset(pos, forwardOffsetPlaceholder.get(metadata, null), sideOffsetPlaceholder.get(metadata, null));
        return offsetPos.add(0.0, upOffsetPlaceholder.get(metadata, null), 0.0);
    }

    /**
     * 获取静态前后偏移量。
     *
     * @return 静态偏移量，动态参数返回零
     */
    @Override
    public double getForwardOffset() {
        return forwardOffsetPlaceholder == null || !forwardOffsetPlaceholder.isStatic() ? 0.0 : forwardOffsetPlaceholder.get(null, null);
    }

    /**
     * 获取静态左右偏移量。
     *
     * @return 静态偏移量，动态参数返回零
     */
    @Override
    public double getSideOffset() {
        return sideOffsetPlaceholder == null || !sideOffsetPlaceholder.isStatic() ? 0.0 : sideOffsetPlaceholder.get(null, null);
    }
}
