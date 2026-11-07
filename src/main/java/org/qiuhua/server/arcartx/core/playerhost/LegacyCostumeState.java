package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.annotations.SerializedName;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.Collections;
import java.util.Map;

/**
 * 旧版套装/固定部位外观状态。
 * 当前阶段仅作为统一外观快照中的兼容数据，不参与旧外观调用链。
 */
@Getter
@EqualsAndHashCode
public final class LegacyCostumeState {

    private final String suit;

    @SerializedName("suitHide")
    private final boolean suitHide;

    /** 旧固定部位 ID -> 时装条目 */
    private final Map<String, LegacyCostumeEntry> slots;

    public LegacyCostumeState() {
        this(null, false, Collections.emptyMap());
    }

    public LegacyCostumeState(Map<String, LegacyCostumeEntry> slots) {
        this(null, false, slots);
    }

    public LegacyCostumeState(String suit, boolean suitHide, Map<String, LegacyCostumeEntry> slots) {
        this.suit = suit;
        this.suitHide = suitHide;
        this.slots = slots;
    }
}
