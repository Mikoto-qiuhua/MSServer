package org.qiuhua.server.arcartx.core.playerhost;

import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 玩家外观的唯一状态源：模型、变体、动画包与宿主时装槽位必须原子提交。
 */
public final class PlayerAppearance {

    /**
     * 默认玩家模型变体，自定义玩家宿主也使用该变体
     */
    public static final String VARIANT_DEFAULT = "DEFAULT_BBMODEL";

    /**
     * 纯自定义实体模型变体，不带玩家附属物语义
     */
    public static final String VARIANT_CUSTOM = "CUSTOM_BBMODEL";

    /**
     * 默认玩家模型 ID，表示使用内置玩家身体
     */
    public static final String DEFAULT_PLAYER_MODEL = "__default_player__";

    /**
     * 单次外观允许的最大时装槽位数
     */
    private static final int MAX_SLOTS = 64;

    /**
     * 模型 ID 与动画包 ID 的最大长度
     */
    private static final int MAX_ID_LENGTH = 256;

    /**
     * 当前使用的模型 ID
     */
    private final String model;

    /**
     * 模型缩放比例
     */
    private final double scale;

    /**
     * 模型变体，只能取 {@link #VARIANT_DEFAULT} 或 {@link #VARIANT_CUSTOM}
     */
    private final String variant;

    /**
     * 服务端宿主配置 ID；为空表示只使用模型 axmeta 中的 player_host
     */
    private final String profileId;

    /**
     * 动画包 ID
     */
    private final String packId;

    /**
     * 宿主时装槽位：槽位 ID -> 穿戴数据
     */
    private final Map<String, PlayerHostCostume> slots;

    /**
     * 构造外观快照并立即校验、冻结所有集合。
     *
     * @param model     模型 ID
     * @param scale     模型缩放
     * @param variant   模型变体
     * @param profileId 宿主配置 ID
     * @param packId    动画包 ID
     * @param slots     时装槽位
     */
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

    /**
     * 创建空外观：无模型、默认变体、无时装。
     *
     * @return 空外观
     */
    public static PlayerAppearance empty() {
        return new PlayerAppearance("", 1.0, VARIANT_DEFAULT, "", "", Collections.emptyMap());
    }

    /**
     * 是否显式选择了自定义玩家宿主。
     * 宿主模式仍然使用 DEFAULT_BBMODEL 变体，通过 profileId 或非默认模型 ID 判定。
     *
     * @return true 表示当前外观是自定义玩家宿主
     */
    public boolean isCustomHost() {
        return VARIANT_DEFAULT.equals(variant)
                && (!profileId.isEmpty()
                || (!model.isEmpty() && !DEFAULT_PLAYER_MODEL.equals(model)));
    }

    /**
     * 移除带有 render_roots 的槽位，用于不支持该能力的旧观察者。
     *
     * @return 过滤后的外观；没有 render_roots 槽位时返回当前对象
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

    /**
     * 校验外观边界，任何非法值都直接抛出异常，不做兜底。
     */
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

    /**
     * 获取模型 ID。
     *
     * @return 模型 ID
     */
    public String getModel() {
        return model;
    }

    /**
     * 获取模型缩放。
     *
     * @return 缩放比例
     */
    public double getScale() {
        return scale;
    }

    /**
     * 获取模型变体。
     *
     * @return 变体名称
     */
    public String getVariant() {
        return variant;
    }

    /**
     * 获取宿主配置 ID。
     *
     * @return 宿主配置 ID，可能为空
     */
    public String getProfileId() {
        return profileId;
    }

    /**
     * 获取动画包 ID。
     *
     * @return 动画包 ID，可能为空
     */
    public String getPackId() {
        return packId;
    }

    /**
     * 获取时装槽位。
     *
     * @return 不可变的槽位映射
     */
    public Map<String, PlayerHostCostume> getSlots() {
        return slots;
    }

    /**
     * 外观编辑器。updateAppearance 只在回调结束后一次性提交。
     */
    public static final class Builder {

        /**
         * 待提交的模型 ID
         */
        private String model;

        /**
         * 待提交的模型缩放
         */
        private double scale;

        /**
         * 待提交的模型变体
         */
        private String variant;

        /**
         * 待提交的宿主配置 ID
         */
        private String profileId;

        /**
         * 待提交的动画包 ID
         */
        private String packId;

        /**
         * 待提交的时装槽位
         */
        private final Map<String, PlayerHostCostume> slots;

        /**
         * 基于现有外观创建编辑器。
         *
         * @param base 现有外观
         */
        public Builder(PlayerAppearance base) {
            this.model = base.model;
            this.scale = base.scale;
            this.variant = base.variant;
            this.profileId = base.profileId;
            this.packId = base.packId;
            this.slots = new LinkedHashMap<>(base.slots);
        }

        /**
         * 基于现有外观创建编辑器。
         *
         * @param base 现有外观
         * @return 编辑器
         */
        public static Builder from(PlayerAppearance base) {
            return new Builder(base);
        }

        /**
         * 设置模型 ID。
         *
         * @param model 模型 ID
         * @return 当前编辑器
         */
        public Builder model(String model) {
            this.model = model;
            return this;
        }

        /**
         * 设置模型缩放。
         *
         * @param scale 缩放比例
         * @return 当前编辑器
         */
        public Builder scale(double scale) {
            this.scale = scale;
            return this;
        }

        /**
         * 设置模型变体。
         *
         * @param variant 变体名称
         * @return 当前编辑器
         */
        public Builder variant(String variant) {
            this.variant = variant;
            return this;
        }

        /**
         * 设置宿主配置 ID。
         *
         * @param profileId 宿主配置 ID
         * @return 当前编辑器
         */
        public Builder profileId(String profileId) {
            this.profileId = profileId;
            return this;
        }

        /**
         * 设置动画包 ID。
         *
         * @param packId 动画包 ID
         * @return 当前编辑器
         */
        public Builder packId(String packId) {
            this.packId = packId;
            return this;
        }

        /**
         * 整体替换时装槽位。
         *
         * @param slots 新的槽位映射
         * @return 当前编辑器
         */
        public Builder slots(Map<String, PlayerHostCostume> slots) {
            this.slots.clear();
            this.slots.putAll(slots);
            return this;
        }

        /**
         * 清空所有时装槽位。
         *
         * @return 当前编辑器
         */
        public Builder clearSlots() {
            this.slots.clear();
            return this;
        }

        /**
         * 放入一个时装槽位。
         *
         * @param slotId  槽位 ID
         * @param costume 时装数据
         * @return 当前编辑器
         */
        public Builder putSlot(String slotId, PlayerHostCostume costume) {
            PlayerHostValidation.requireId(slotId);
            if (costume == null) {
                throw new IllegalArgumentException("时装槽位数据不能为空: " + slotId);
            }
            this.slots.put(slotId, costume);
            return this;
        }

        /**
         * 移除一个时装槽位。
         *
         * @param slotId 槽位 ID
         * @return 当前编辑器
         */
        public Builder removeSlot(String slotId) {
            this.slots.remove(slotId);
            return this;
        }

        /**
         * 获取指定槽位的时装数据。
         *
         * @param slotId 槽位 ID
         * @return 时装数据，可能为空
         */
        @Nullable
        public PlayerHostCostume getSlot(String slotId) {
            return this.slots.get(slotId);
        }

        /**
         * 构建并校验外观快照。
         *
         * @return 不可变外观
         */
        public PlayerAppearance build() {
            return new PlayerAppearance(model, scale, variant, profileId, packId, slots);
        }
    }
}
