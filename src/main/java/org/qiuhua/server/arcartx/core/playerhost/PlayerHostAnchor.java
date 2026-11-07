package org.qiuhua.server.arcartx.core.playerhost;

import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * 玩家宿主的骨骼或定位器锚点。
 * 用于把时装挂接到自定义玩家骨架的指定位置。
 */
@Getter
@EqualsAndHashCode
public final class PlayerHostAnchor {

    /** 宿主骨骼名称 */
    private final String bone;

    /** 骨骼上的定位器名称，可为空 */
    private final String locator;

    public PlayerHostAnchor(String bone) {
        this(bone, null);
    }

    public PlayerHostAnchor(String bone, String locator) {
        this.bone = bone;
        this.locator = locator;
    }
}
