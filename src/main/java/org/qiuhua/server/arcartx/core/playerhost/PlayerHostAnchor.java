package org.qiuhua.server.arcartx.core.playerhost;

import org.jetbrains.annotations.Nullable;

/**
 * 宿主骨骼锚点。
 * locator 为空时表示直接挂到骨骼的 pivot。
 */
public final class PlayerHostAnchor {

    private final String bone;

    @Nullable
    private final String locator;

    public PlayerHostAnchor(String bone) {
        this(bone, null);
    }

    public PlayerHostAnchor(String bone, @Nullable String locator) {
        this.bone = bone;
        this.locator = locator;
    }

    public String getBone() {
        return bone;
    }

    @Nullable
    public String getLocator() {
        return locator;
    }
}
