package org.qiuhua.server.arcartx.core.playerhost;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 时装绑定偏移。
 * 位置单位为模型像素（16 像素 = 1 格），旋转单位为度，缩放不允许为 0。
 */
public final class PlayerHostOffset {

    private final List<Double> position;

    private final List<Double> rotation;

    private final List<Double> scale;

    public PlayerHostOffset() {
        this(List.of(0.0, 0.0, 0.0), List.of(0.0, 0.0, 0.0), List.of(1.0, 1.0, 1.0));
    }

    public PlayerHostOffset(List<Double> position, List<Double> rotation, List<Double> scale) {
        this.position = freeze(position);
        this.rotation = freeze(rotation);
        this.scale = freeze(scale);
    }

    public List<Double> getPosition() {
        return position;
    }

    public List<Double> getRotation() {
        return rotation;
    }

    public List<Double> getScale() {
        return scale;
    }

    private static List<Double> freeze(List<Double> values) {
        return Collections.unmodifiableList(new ArrayList<>(values));
    }
}
