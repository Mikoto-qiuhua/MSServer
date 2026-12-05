package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import org.qiuhua.server.arcartx.core.playerhost.PlayerAppearance;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostCostume;

import java.util.Map;
import java.util.UUID;

/**
 * 玩家完整外观封包（自定义玩家宿主）。
 * 模型、变体、动画包、宿主时装槽位一次性同步，避免旧版多包之间的中间态。
 */
public final class SPackPlayerAppearance implements ServerPacket {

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
    private final LegacyCostume legacyCostume;

    @SerializedName("profile_revision")
    private final long profileRevision;

    /**
     * null 表示沿用客户端自动快照策略，false 表示旧 API 的显式意图。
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
        this.legacyCostume = new LegacyCostume();
        this.profileRevision = profileRevision;
        this.reset = reset;
    }

    /**
     * 旧版套装字段。旧时装功能已移除，这里始终发送空状态。
     */
    public static final class LegacyCostume {

        private final String suit = null;

        private final boolean suitHide = false;

        private final Map<String, Object> slots = Map.of();
    }
}
