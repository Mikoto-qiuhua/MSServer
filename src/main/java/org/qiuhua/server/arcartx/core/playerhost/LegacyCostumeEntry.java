package org.qiuhua.server.arcartx.core.playerhost;

import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * 旧版固定部位时装条目，用于未来把旧 API 状态并入统一外观快照。
 */
@Getter
@EqualsAndHashCode
public final class LegacyCostumeEntry {

    private final String model;
    private final boolean hide;

    public LegacyCostumeEntry(String model, boolean hide) {
        this.model = model;
        this.hide = hide;
    }
}
