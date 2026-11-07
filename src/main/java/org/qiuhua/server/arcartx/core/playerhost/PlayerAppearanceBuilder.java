package org.qiuhua.server.arcartx.core.playerhost;

import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 外观批量修改构建器。
 * 回调中只允许修改 builder，构建完成后由 PlayerAppearance 统一校验。
 */
@Getter
public final class PlayerAppearanceBuilder {

    private String model;
    private double scale;
    private String variant;
    private String profileId;
    private String packId;
    private LegacyCostumeState legacyCostume;

    /** 动态时装槽，可直接增删改 */
    private final Map<String, PlayerHostCostume> slots;

    private boolean hostSelectionChanged;

    public PlayerAppearanceBuilder(PlayerAppearance appearance) {
        this.model = appearance.getModel();
        this.scale = appearance.getScale();
        this.variant = appearance.getVariant();
        this.profileId = appearance.getProfileId();
        this.packId = appearance.getPackId();
        this.legacyCostume = appearance.getLegacyCostume();
        this.slots = new LinkedHashMap<>(appearance.getSlots());
    }

    public void setModel(String model) {
        this.model = model;
        this.hostSelectionChanged = true;
    }

    public void setScale(double scale) {
        this.scale = scale;
    }

    public void setVariant(String variant) {
        this.variant = variant;
    }

    public void setProfileId(String profileId) {
        this.profileId = profileId;
        this.hostSelectionChanged = true;
    }

    public void setPackId(String packId) {
        this.packId = packId;
    }

    public void setLegacyCostume(LegacyCostumeState legacyCostume) {
        this.legacyCostume = legacyCostume;
    }

    public PlayerAppearance build() {
        return new PlayerAppearance(model, scale, variant, profileId, packId, slots, legacyCostume).validated();
    }
}
