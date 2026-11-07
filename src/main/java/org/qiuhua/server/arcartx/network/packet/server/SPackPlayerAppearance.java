package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import org.qiuhua.server.arcartx.core.playerhost.LegacyCostumeState;
import org.qiuhua.server.arcartx.core.playerhost.PlayerAppearance;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostCostume;

import java.util.Map;
import java.util.UUID;

/**
 * 玩家完整外观包。
 * 客户端根据 revision/profile_revision 判断外观和宿主配置是否需要刷新。
 */
public class SPackPlayerAppearance implements ServerPacket {

    @SerializedName("uuid")
    private final UUID target;

    private final long revision;

    private final String model;

    private final double scale;

    private final String variant;

    @SerializedName("profile_id")
    private final String profileId;

    @SerializedName("pack_id")
    private final String packId;

    private final Map<String, PlayerHostCostume> slots;

    @SerializedName("legacy_costume")
    private final LegacyCostumeState legacyCostume;

    @SerializedName("profile_revision")
    private final long profileRevision;

    /**
     * null 表示沿用客户端默认重置策略；false 表示旧 API 的显式不重置意图。
     */
    private final Boolean reset;

    public SPackPlayerAppearance(UUID target, long revision, PlayerAppearance appearance,
                                 long profileRevision, Boolean reset) {
        this.target = target;
        this.revision = revision;
        this.model = appearance.getModel();
        this.scale = appearance.getScale();
        this.variant = appearance.getVariant();
        this.profileId = appearance.getProfileId();
        this.packId = appearance.getPackId();
        this.slots = appearance.getSlots();
        this.legacyCostume = appearance.getLegacyCostume();
        this.profileRevision = profileRevision;
        this.reset = reset;
    }
}
