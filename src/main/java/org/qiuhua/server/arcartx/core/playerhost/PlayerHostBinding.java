package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.annotations.SerializedName;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.Collections;
import java.util.Map;

/**
 * 时装与宿主骨架的绑定方式。
 * attach：挂接到指定骨骼/定位器；mapped：按骨骼映射跟随宿主动作。
 */
@Getter
@EqualsAndHashCode
public final class PlayerHostBinding {

    /** 绑定模式：attach / mapped */
    private final String mode;

    /** attach 模式下时装的源根骨骼 */
    @SerializedName("source_root")
    private final String sourceRoot;

    /** attach 模式下的宿主锚点 */
    private final PlayerHostAnchor anchor;

    /** mapped 模式下的时装骨骼 -> 宿主骨骼映射 */
    @SerializedName("bone_map")
    private final Map<String, String> boneMap;

    /** 偏移 */
    private final PlayerHostOffset offset;

    public PlayerHostBinding() {
        this("mapped", "", null, Collections.emptyMap(), PlayerHostOffset.zero());
    }

    public PlayerHostBinding(String mode, String sourceRoot, PlayerHostAnchor anchor,
                             Map<String, String> boneMap, PlayerHostOffset offset) {
        this.mode = mode;
        this.sourceRoot = sourceRoot;
        this.anchor = anchor;
        this.boneMap = boneMap;
        this.offset = offset;
    }
}
