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

    /**
     * 被同步外观的实体 UUID
     */
    @SerializedName("uuid")
    private final UUID target;

    /**
     * 外观修订号，客户端用它丢弃过期快照
     */
    private final long revision;

    /**
     * 模型 ID
     */
    private final String model;

    /**
     * 模型缩放
     */
    private final double scale;

    /**
     * 模型变体
     */
    private final String variant;

    /**
     * 服务端宿主配置 ID
     */
    @SerializedName("profile_id")
    private final String profileId;

    /**
     * 动画包 ID
     */
    @SerializedName("pack_id")
    private final String packId;

    /**
     * 宿主时装槽位
     */
    private final Map<String, PlayerHostCostume> slots;

    /**
     * 旧版套装状态，当前始终为空
     */
    @SerializedName("legacy_costume")
    private final LegacyCostume legacyCostume;

    /**
     * 宿主配置修订号，客户端用它判断是否需要请求新的宿主配置
     */
    @SerializedName("profile_revision")
    private final long profileRevision;

    /**
     * null 表示沿用客户端自动快照策略，false 表示旧 API 的显式意图。
     */
    private final Boolean reset;

    /**
     * 创建玩家完整外观包。
     *
     * @param target          被同步外观的实体 UUID
     * @param revision        外观修订号
     * @param appearance      外观快照
     * @param profileRevision 宿主配置修订号
     * @param reset           是否重置模型本体
     */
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

        /**
         * 旧版套装名称，固定为空
         */
        private final String suit = null;

        /**
         * 旧版套装是否隐藏，固定为 false
         */
        private final boolean suitHide = false;

        /**
         * 旧版分槽时装，固定为空
         */
        private final Map<String, Object> slots = Map.of();
    }
}
