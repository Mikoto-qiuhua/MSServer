package org.qiuhua.server.arcartx.core.playerhost;

import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 宿主几何隐藏范围。
 * parts 隐藏整个部位（HEAD/BODY/LEGS/FEET/OTHER），bones 只隐藏精确骨骼自身。
 */
public class PlayerHostHide {

    /**
     * 需要隐藏的宿主部位，只允许 HEAD、BODY、LEGS、FEET、OTHER
     */
    @Getter
    private final List<String> parts;

    /**
     * 需要隐藏的精确骨骼名称，不会自动扩大到子骨骼
     */
    @Getter
    private final List<String> bones;

    /**
     * 创建空隐藏配置，不隐藏任何宿主几何。
     */
    public PlayerHostHide() {
        this(Collections.emptyList(), Collections.emptyList());
    }

    /**
     * 创建指定隐藏配置。
     *
     * @param parts 需要隐藏的部位
     * @param bones 需要隐藏的精确骨骼
     */
    public PlayerHostHide(List<String> parts, List<String> bones) {
        this.parts = parts;
        this.bones = bones;
    }

    /**
     * 明确不隐藏任何宿主几何。
     *
     * @return 空隐藏配置
     */
    public static PlayerHostHide none() {
        return new PlayerHostHide();
    }
}
