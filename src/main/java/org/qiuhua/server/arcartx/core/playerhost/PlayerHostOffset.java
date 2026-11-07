package org.qiuhua.server.arcartx.core.playerhost;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;

/**
 * 时装相对宿主骨骼的位置、旋转和缩放偏移。
 */
@Getter
@EqualsAndHashCode
public final class PlayerHostOffset {

    /** 位置偏移，固定三个分量 */
    private final List<Double> position;

    /** 旋转偏移，固定三个分量 */
    private final List<Double> rotation;

    /** 缩放，固定三个分量，不能为零 */
    private final List<Double> scale;

    public PlayerHostOffset() {
        this(List.of(0.0, 0.0, 0.0), List.of(0.0, 0.0, 0.0), List.of(1.0, 1.0, 1.0));
    }

    public PlayerHostOffset(List<Double> position, List<Double> rotation, List<Double> scale) {
        this.position = position;
        this.rotation = rotation;
        this.scale = scale;
    }

    public static PlayerHostOffset zero() {
        return new PlayerHostOffset();
    }
}
