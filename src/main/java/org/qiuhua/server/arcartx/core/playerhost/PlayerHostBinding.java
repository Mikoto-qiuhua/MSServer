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

    /**
     * 多关节绑定：按时装骨骼与宿主骨骼的对应关系分别跟随
     */
    public static final String MODE_MAPPED = "mapped";

    /**
     * 刚性挂接：把整棵时装骨树挂到宿主骨骼或定位器上
     */
    public static final String MODE_ATTACH = "attach";

    /**
     * 绑定模式，只能是 {@link #MODE_MAPPED} 或 {@link #MODE_ATTACH}
     */
    private final String mode;

    /**
     * attach 模式下的时装根骨骼名称；mapped 模式为空
     */
    @SerializedName("source_root")
    private final String sourceRoot;

    /**
     * attach 模式下的宿主锚点；mapped 模式可为空
     */
    @Nullable
    private final PlayerHostAnchor anchor;

    /**
     * mapped 模式下的骨骼映射：时装骨名 -> 宿主骨名；空映射表示按同名骨绑定
     */
    @SerializedName("bone_map")
    private final Map<String, String> boneMap;

    /**
     * 绑定后的位置、旋转和缩放偏移
     */
    private final PlayerHostOffset offset;

    /**
     * 创建默认的 mapped 绑定：空映射、无偏移。
     */
    public PlayerHostBinding() {
        this(MODE_MAPPED, "", null, Collections.emptyMap(), new PlayerHostOffset());
    }

    /**
     * 创建完整绑定。
     *
     * @param mode       绑定模式，mapped 或 attach
     * @param sourceRoot attach 模式下的时装根骨骼，mapped 模式填空字符串
     * @param anchor     attach 模式下的宿主锚点，可为空
     * @param boneMap    mapped 模式下的骨骼映射，可为空映射
     * @param offset     绑定偏移，为空时使用默认偏移
     */
    public PlayerHostBinding(String mode, String sourceRoot, @Nullable PlayerHostAnchor anchor,
                             Map<String, String> boneMap, PlayerHostOffset offset) {
        this.mode = mode;
        this.sourceRoot = sourceRoot;
        this.anchor = anchor;
        this.boneMap = Collections.unmodifiableMap(new LinkedHashMap<>(boneMap));
        this.offset = offset == null ? new PlayerHostOffset() : offset;
    }

    /**
     * 创建多关节绑定。
     * 只填写需要映射的骨骼，空映射表示按时装与宿主同名骨绑定。
     *
     * @param boneMap 时装骨名到宿主骨名的映射
     * @return mapped 绑定
     */
    public static PlayerHostBinding mapped(Map<String, String> boneMap) {
        return new PlayerHostBinding(MODE_MAPPED, "", null, boneMap, new PlayerHostOffset());
    }

    /**
     * 创建刚性挂接绑定，挂到宿主骨骼 pivot。
     *
     * @param sourceRoot 时装根骨骼名称
     * @param bone       宿主骨骼名称
     * @return attach 绑定
     */
    public static PlayerHostBinding attach(String sourceRoot, String bone) {
        return new PlayerHostBinding(MODE_ATTACH, sourceRoot, new PlayerHostAnchor(bone), Collections.emptyMap(), new PlayerHostOffset());
    }

    /**
     * 创建刚性挂接绑定，挂到宿主骨骼上的指定定位器。
     *
     * @param sourceRoot 时装根骨骼名称
     * @param bone       宿主骨骼名称
     * @param locator    宿主定位器名称
     * @return attach 绑定
     */
    public static PlayerHostBinding attach(String sourceRoot, String bone, String locator) {
        return new PlayerHostBinding(MODE_ATTACH, sourceRoot, new PlayerHostAnchor(bone, locator), Collections.emptyMap(), new PlayerHostOffset());
    }

    /**
     * 获取绑定模式。
     *
     * @return mapped 或 attach
     */
    public String getMode() {
        return mode;
    }

    /**
     * 获取 attach 模式下的时装根骨骼。
     *
     * @return 时装根骨骼名称，mapped 模式为空字符串
     */
    public String getSourceRoot() {
        return sourceRoot;
    }

    /**
     * 获取 attach 模式下的宿主锚点。
     *
     * @return 宿主锚点，mapped 模式可能为空
     */
    @Nullable
    public PlayerHostAnchor getAnchor() {
        return anchor;
    }

    /**
     * 获取 mapped 模式下的骨骼映射。
     *
     * @return 不可变的时装骨名到宿主骨名映射
     */
    public Map<String, String> getBoneMap() {
        return boneMap;
    }

    /**
     * 获取绑定偏移。
     *
     * @return 位置、旋转和缩放偏移
     */
    public PlayerHostOffset getOffset() {
        return offset;
    }
}
