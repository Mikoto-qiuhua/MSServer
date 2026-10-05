package org.qiuhua.server.module.skill.selector.position;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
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

    /** 沿坐标完整朝向（包含俯仰角）的偏移距离，单位为方块。 */
    @ConfigField(value = "ol", defaultValue = "0.0")
    private String lookOffset = "0.0";

    /** 基于坐标朝向的左右偏移。 */
    @ConfigField(value = "os", defaultValue = "0.0")
    private String sideOffset = "0.0";

    /** 基于世界 Y 轴的上下偏移。 */
    @ConfigField(value = "ou", defaultValue = "0.0")
    private String upOffset = "0.0";

    /**
     * 为 true 时，将最终坐标的 Y 轴向上取整到整数边界；整数值保持不变。
     */
    @ConfigField(value = "ceil", defaultValue = "false")
    private boolean snapYToSurface = false;

    private PlaceholderDouble forwardOffsetPlaceholder;
    private PlaceholderDouble lookOffsetPlaceholder;
    private PlaceholderDouble sideOffsetPlaceholder;
    private PlaceholderDouble upOffsetPlaceholder;

    /**
     * 预编译三轴偏移参数。
     */
    protected void initOffsets() {
        forwardOffsetPlaceholder = PlaceholderManager.doubleValue(forwardOffset, 0.0);
        lookOffsetPlaceholder = PlaceholderManager.doubleValue(lookOffset, 0.0);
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
        double lookOffsetValue = lookOffsetPlaceholder.get(metadata, null);
        if (lookOffsetValue != 0.0) {
            Vec direction = getDirectionVector(offsetPos.yaw(), offsetPos.pitch()).normalize().mul(lookOffsetValue);
            offsetPos = offsetPos.add(direction.x(), direction.y(), direction.z());
        }
        Pos finalPos = offsetPos.add(0.0, upOffsetPlaceholder.get(metadata, null), 0.0);
        if (snapYToSurface) {
            finalPos = finalPos.add(0.0, Math.ceil(finalPos.y()) - finalPos.y(), 0.0);
        }
        return finalPos;
    }

    /**
     * 根据偏航角和俯仰角计算完整朝向向量。
     *
     * @param yaw 偏航角，单位为度
     * @param pitch 俯仰角，单位为度
     * @return 朝向单位向量
     */
    protected Vec getDirectionVector(float yaw, float pitch) {
        double yawRadians = Math.toRadians(yaw);
        double pitchRadians = Math.toRadians(pitch);
        return new Vec(-Math.sin(yawRadians) * Math.cos(pitchRadians), -Math.sin(pitchRadians), Math.cos(yawRadians) * Math.cos(pitchRadians));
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
