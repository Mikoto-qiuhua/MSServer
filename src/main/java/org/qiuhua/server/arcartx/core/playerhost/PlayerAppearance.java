package org.qiuhua.server.arcartx.core.playerhost;

import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 玩家外观的唯一状态源：模型、变体、动画包与宿主时装槽位必须原子提交。
 */
public final class PlayerAppearance {

    public static final String VARIANT_DEFAULT = "DEFAULT_BBMODEL";
    public static final String VARIANT_CUSTOM = "CUSTOM_BBMODEL";
    public static final String DEFAULT_PLAYER_MODEL = "__default_player__";

    private static final int MAX_SLOTS = 64;
    private static final int MAX_ID_LENGTH = 256;

    private final String model;

    private final double scale;

    private final String variant;

    private final String profileId;

    private final String packId;

    private final Map<String, PlayerHostCostume> slots;

    private PlayerAppearance(String model, double scale, String variant, String profileId,
                             String packId, Map<String, PlayerHostCostume> slots) {
        this.model = model == null ? "" : model;
        this.scale = scale;
        this.variant = variant == null ? VARIANT_DEFAULT : variant;
        this.profileId = profileId == null ? "" : profileId;
        this.packId = packId == null ? "" : packId;
        this.slots = Collections.unmodifiableMap(new LinkedHashMap<>(slots));
        validate();
    }

    public static PlayerAppearance empty() {
        return new PlayerAppearance("", 1.0, VARIANT_DEFAULT, "", "", Collections.emptyMap());
    }

    /**
     * 是否显式选择了自定义玩家宿主。
     * 宿主模式仍然使用 DEFAULT_BBMODEL 变体，通过 profileId 或非默认模型 ID 判定。
     */
    public boolean isCustomHost() {
        return VARIANT_DEFAULT.equals(variant)
                && (!profileId.isEmpty()
                || (!model.isEmpty() && !DEFAULT_PLAYER_MODEL.equals(model)));
    }

    /**
     * 移除带有 render_roots 的槽位，用于不支持该能力的旧观察者。
     */
    public PlayerAppearance withoutRenderRoots() {
        boolean present = slots.values().stream().anyMatch(costume -> costume.getRenderRoots() != null);
        if (!present) {
            return this;
        }
        Map<String, PlayerHostCostume> filtered = new LinkedHashMap<>();
        slots.forEach((id, costume) -> {
            if (costume.getRenderRoots() == null) {
                filtered.put(id, costume);
            }
        });
        return new PlayerAppearance(model, scale, variant, profileId, packId, filtered);
    }

    private void validate() {
        if (!Double.isFinite(scale) || scale <= 0.0 || scale > 1024.0) {
            throw new IllegalArgumentException("玩家模型缩放必须大于零且不超过 1024");
        }
        if (!VARIANT_DEFAULT.equals(variant) && !VARIANT_CUSTOM.equals(variant)) {
            throw new IllegalArgumentException("玩家模型变体无效: " + variant);
        }
        if (model.length() > MAX_ID_LENGTH || packId.length() > MAX_ID_LENGTH
                || model.indexOf('\0') >= 0 || packId.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("模型或动画包 ID 无效");
        }
        if (!profileId.isEmpty()) {
            PlayerHostValidation.requireId(profileId);
        }
        if (model.isBlank() && (!slots.isEmpty() || !profileId.isEmpty())) {
            throw new IllegalArgumentException("动态时装需要先设置宿主模型");
        }
        if (slots.size() > MAX_SLOTS) {
            throw new IllegalArgumentException("时装槽位过多，最多 " + MAX_SLOTS + " 个");
        }
        slots.forEach((slotId, costume) -> {
            PlayerHostValidation.requireId(slotId);
            if (costume == null) {
                throw new IllegalArgumentException("时装槽位数据不能为空: " + slotId);
            }
        });
    }

    public String getModel() {
        return model;
    }

    public double getScale() {
        return scale;
    }

    public String getVariant() {
        return variant;
    }

    public String getProfileId() {
        return profileId;
    }

    public String getPackId() {
        return packId;
    }

    public Map<String, PlayerHostCostume> getSlots() {
        return slots;
    }

    /**
     * 外观编辑器。updateAppearance 只在回调结束后一次性提交。
     */
    public static final class Builder {

        private String model;
        private double scale;
        private String variant;
        private String profileId;
        private String packId;
        private final Map<String, PlayerHostCostume> slots;

        public Builder(PlayerAppearance base) {
            this.model = base.model;
            this.scale = base.scale;
            this.variant = base.variant;
            this.profileId = base.profileId;
            this.packId = base.packId;
            this.slots = new LinkedHashMap<>(base.slots);
        }

        public static Builder from(PlayerAppearance base) {
            return new Builder(base);
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder scale(double scale) {
            this.scale = scale;
            return this;
        }

        public Builder variant(String variant) {
            this.variant = variant;
            return this;
        }

        public Builder profileId(String profileId) {
            this.profileId = profileId;
            return this;
        }

        public Builder packId(String packId) {
            this.packId = packId;
            return this;
        }

        public Builder slots(Map<String, PlayerHostCostume> slots) {
            this.slots.clear();
            this.slots.putAll(slots);
            return this;
        }

        public Builder clearSlots() {
            this.slots.clear();
            return this;
        }

        public Builder putSlot(String slotId, PlayerHostCostume costume) {
            PlayerHostValidation.requireId(slotId);
            if (costume == null) {
                throw new IllegalArgumentException("时装槽位数据不能为空: " + slotId);
            }
            this.slots.put(slotId, costume);
            return this;
        }

        public Builder removeSlot(String slotId) {
            this.slots.remove(slotId);
            return this;
        }

        @Nullable
        public PlayerHostCostume getSlot(String slotId) {
            return this.slots.get(slotId);
        }

        public PlayerAppearance build() {
            return new PlayerAppearance(model, scale, variant, profileId, packId, slots);
        }
    }
}
