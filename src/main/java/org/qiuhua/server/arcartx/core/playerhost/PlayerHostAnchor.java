package org.qiuhua.server.arcartx.core.playerhost;

import org.jetbrains.annotations.Nullable;

/**
 * 宿主骨骼锚点。
 * locator 为空时表示直接挂到骨骼的 pivot。
 */
public final class PlayerHostAnchor {

    /**
     * 宿主骨骼名称
     */
    private final String bone;

    /**
     * 宿主骨骼上的定位器名称，为空表示直接使用骨骼 pivot
     */
    @Nullable
    private final String locator;

    /**
     * 创建只指定骨骼的锚点。
     *
     * @param bone 宿主骨骼名称
     */
    public PlayerHostAnchor(String bone) {
        this(bone, null);
    }

    /**
     * 创建完整锚点。
     *
     * @param bone    宿主骨骼名称
     * @param locator 定位器名称，可为空
     */
    public PlayerHostAnchor(String bone, @Nullable String locator) {
        this.bone = bone;
        this.locator = locator;
    }

    /**
     * 获取宿主骨骼名称。
     *
     * @return 宿主骨骼名称
     */
    public String getBone() {
        return bone;
    }

    /**
     * 获取定位器名称。
     *
     * @return 定位器名称，可能为空
     */
    @Nullable
    public String getLocator() {
        return locator;
    }
}
