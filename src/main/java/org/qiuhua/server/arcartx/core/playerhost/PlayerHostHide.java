package org.qiuhua.server.arcartx.core.playerhost;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.Collections;
import java.util.List;

/**
 * 穿戴该时装时需要隐藏的宿主部位或骨骼。
 */
@Getter
@EqualsAndHashCode
public final class PlayerHostHide {

    /** 身体部位：HEAD / BODY / LEGS / FEET / OTHER */
    private final List<String> parts;

    /** 精确骨骼名称 */
    private final List<String> bones;

    public PlayerHostHide() {
        this(Collections.emptyList(), Collections.emptyList());
    }

    public PlayerHostHide(List<String> parts, List<String> bones) {
        this.parts = parts;
        this.bones = bones;
    }
}
