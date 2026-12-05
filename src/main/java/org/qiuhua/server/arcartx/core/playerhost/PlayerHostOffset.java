package org.qiuhua.server.arcartx.core.playerhost;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 时装绑定偏移。
 * 位置单位为模型像素（16 像素 = 1 格），旋转单位为度，缩放不允许为 0。
 */
public final class PlayerHostOffset {

    /**
     * 位置偏移，固定三个值：[x, y, z]
     */
    private final List<Double> position;

    /**
     * 旋转偏移，固定三个值：[pitch, yaw, roll]，单位为度
     */
    private final List<Double> rotation;

    /**
     * 缩放，固定三个值：[x, y, z]，任一轴都不能接近 0
     */
    private final List<Double> scale;

    /**
     * 创建默认偏移：位置和旋转为 0，缩放为 1。
     */
    public PlayerHostOffset() {
        this(List.of(0.0, 0.0, 0.0), List.of(0.0, 0.0, 0.0), List.of(1.0, 1.0, 1.0));
    }

    /**
     * 创建指定偏移。
     *
     * @param position 位置偏移，三个值
     * @param rotation 旋转偏移，三个值
     * @param scale    缩放，三个值
     */
    public PlayerHostOffset(List<Double> position, List<Double> rotation, List<Double> scale) {
        this.position = freeze(position);
        this.rotation = freeze(rotation);
        this.scale = freeze(scale);
    }

    /**
     * 获取位置偏移。
     *
     * @return 不可变的三元位置列表
     */
    public List<Double> getPosition() {
        return position;
    }

    /**
     * 获取旋转偏移。
     *
     * @return 不可变的三元旋转列表
     */
    public List<Double> getRotation() {
        return rotation;
    }

    /**
     * 获取缩放。
     *
     * @return 不可变的三元缩放列表
     */
    public List<Double> getScale() {
        return scale;
    }

    /**
     * 复制并冻结向量，避免外部修改内部状态。
     *
     * @param values 原始向量
     * @return 不可变副本
     */
    private static List<Double> freeze(List<Double> values) {
        return Collections.unmodifiableList(new ArrayList<>(values));
    }
}
