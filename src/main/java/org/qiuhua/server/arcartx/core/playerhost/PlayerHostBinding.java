package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.annotations.SerializedName;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 时装到宿主骨架的绑定方式。
 *
 * <p>mapped：按 bone_map（时装骨名 -> 宿主骨名）绑定，未填写时按同名骨绑定。</p>
 * <p>attach：把 source_root 指定的时装骨树挂到 anchor 指定的宿主骨骼/定位器上。</p>
 */
public final class PlayerHostBinding {

    public static final String MODE_MAPPED = "mapped";
    public static final String MODE_ATTACH = "attach";

    private final String mode;

    @SerializedName("source_root")
    private final String sourceRoot;

    @Nullable
    private final PlayerHostAnchor anchor;

    @SerializedName("bone_map")
    private final Map<String, String> boneMap;

    private final PlayerHostOffset offset;

    public PlayerHostBinding() {
        this(MODE_MAPPED, "", null, Collections.emptyMap(), new PlayerHostOffset());
    }

    public PlayerHostBinding(String mode, String sourceRoot, @Nullable PlayerHostAnchor anchor,
                             Map<String, String> boneMap, PlayerHostOffset offset) {
        this.mode = mode;
        this.sourceRoot = sourceRoot;
        this.anchor = anchor;
        this.boneMap = Collections.unmodifiableMap(new LinkedHashMap<>(boneMap));
        this.offset = offset == null ? new PlayerHostOffset() : offset;
    }

    /**
     * 多关节时装：只填写需要映射的骨骼，空映射表示按同名骨绑定。
     */
    public static PlayerHostBinding mapped(Map<String, String> boneMap) {
        return new PlayerHostBinding(MODE_MAPPED, "", null, boneMap, new PlayerHostOffset());
    }

    /**
     * 刚性附件：把 sourceRoot 时装骨树挂到宿主骨骼。
     */
    public static PlayerHostBinding attach(String sourceRoot, String bone) {
        return new PlayerHostBinding(MODE_ATTACH, sourceRoot, new PlayerHostAnchor(bone), Collections.emptyMap(), new PlayerHostOffset());
    }

    /**
     * 刚性附件：把 sourceRoot 时装骨树挂到宿主骨骼上的定位器。
     */
    public static PlayerHostBinding attach(String sourceRoot, String bone, String locator) {
        return new PlayerHostBinding(MODE_ATTACH, sourceRoot, new PlayerHostAnchor(bone, locator), Collections.emptyMap(), new PlayerHostOffset());
    }

    public String getMode() {
        return mode;
    }

    public String getSourceRoot() {
        return sourceRoot;
    }

    @Nullable
    public PlayerHostAnchor getAnchor() {
        return anchor;
    }

    public Map<String, String> getBoneMap() {
        return boneMap;
    }

    public PlayerHostOffset getOffset() {
        return offset;
    }
}
