package org.qiuhua.server.base.skill.selector;

import net.minestom.server.coordinate.Pos;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

import java.util.List;

public interface IPosSelector extends ISelector {

    /**
     * 选择目标坐标
     * @param metadata 技能元数据
     * @return 目标坐标列表
     */
    List<Pos> selectPos(SkillMetadata metadata);

    /**
     * 获取中心位置前后偏移（单位: 格方块 基于视角）
     * <p>默认返回0.0，子类可覆盖以提供实际值</p>
     * @return 前后偏移量
     */
    default double getForwardOffset() {
        return 0.0;
    }

    /**
     * 获取中心位置左右偏移（单位: 格方块 基于视角）
     * <p>默认返回0.0，子类可覆盖以提供实际值</p>
     * @return 左右偏移量
     */
    default double getSideOffset() {
        return 0.0;
    }

    /**
     * 应用基于视角的前后和左右偏移
     * <p>
     * 前后偏移沿视角水平方向投影，左右偏移沿视角水平方向的垂直方向投影。
     * 此偏移仅在水平面（XZ平面）上进行，不影响Y轴。
     * </p>
     * @param pos 原始位置
     * @param fwdOffset 前后偏移（正=前，负=后）
     * @param sdOffset 左右偏移（正=右，负=左）
     * @return 偏移后的位置
     */
    default Pos applyOffset(Pos pos, double fwdOffset, double sdOffset) {
        if (fwdOffset == 0.0 && sdOffset == 0.0) {
            return pos;
        }
        float yaw = pos.yaw();
        double yawRad = Math.toRadians(yaw);

        double sinYaw = Math.sin(yawRad);
        double cosYaw = Math.cos(yawRad);

        // 前后偏移: 沿视角方向在XZ平面的投影
        // 左右偏移: 沿视角垂直方向在XZ平面的投影（右为正）
        double offsetX = (-sinYaw * fwdOffset) + (-cosYaw * sdOffset);
        double offsetZ = (cosYaw * fwdOffset) + (-sinYaw * sdOffset);

        return pos.add(offsetX, 0, offsetZ);
    }

}