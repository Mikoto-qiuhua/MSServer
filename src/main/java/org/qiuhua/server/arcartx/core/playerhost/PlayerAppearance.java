package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.annotations.SerializedName;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 玩家完整外观快照：模型、变体、动画包、动态时装槽和旧版兼容状态。
 * 该类只负责描述与校验，不主动修改任何旧版外观字段。
 */
@Getter
@EqualsAndHashCode
public final class PlayerAppearance {

    /** 旧版固定部位槽位 ID */
    public static final Set<String> LEGACY_SLOTS = Set.of("HEAD", "BODY", "LEGS", "FEET", "DECORATION");

    private final String model;

    private final double scale;

    private final String variant;

    @SerializedName("profile_id")
    private final String profileId;

    @SerializedName("pack_id")
    private final String packId;

    /** 动态时装槽：槽位 ID -> 时装数据 */
    private final Map<String, PlayerHostCostume> slots;

    @SerializedName("legacy_costume")
    private final LegacyCostumeState legacyCostume;

    public PlayerAppearance() {
        this("", 1.0, "DEFAULT_BBMODEL", "", "", Collections.emptyMap(), new LegacyCostumeState());
    }

    public PlayerAppearance(String model, double scale, String variant, String profileId,
                            String packId, Map<String, PlayerHostCostume> slots,
                            LegacyCostumeState legacyCostume) {
        this.model = model;
        this.scale = scale;
        this.variant = variant;
        this.profileId = profileId;
        this.packId = packId;
        this.slots = slots;
        this.legacyCostume = legacyCostume;
    }

    /**
     * 是否显式选择了自定义玩家宿主。
     * 普通整体模型不会被视为宿主，避免旧调用被误升级到宿主模式。
     */
    public boolean isCustomHost() {
        return "DEFAULT_BBMODEL".equals(variant)
                && ((profileId != null && !profileId.isEmpty())
                || (model != null && !model.isEmpty() && !"__default_player__".equals(model)));
    }

    /**
     * 校验并复制一份不可变外观快照。
     * 事件派发、状态提交和异步序列化都应使用该返回值，避免外部继续修改集合。
     */
    public PlayerAppearance validated() {
        HostProfileValidation.check(model != null, "玩家模型 ID 不能为空");
        HostProfileValidation.check(Double.isFinite(scale) && scale > 0.0 && scale <= 1024.0,
                "玩家模型缩放必须大于零且不超过 1024");
        HostProfileValidation.check(variant != null
                && ("DEFAULT_BBMODEL".equals(variant) || "CUSTOM_BBMODEL".equals(variant)),
                "玩家模型变体无效");
        HostProfileValidation.check(model.length() <= 256 && packId != null && packId.length() <= 256
                        && model.indexOf('\u0000') < 0 && packId.indexOf('\u0000') < 0,
                "模型或动画包 ID 无效");
        if (profileId != null && !profileId.isEmpty()) {
            HostProfileValidation.requireId(profileId, "玩家宿主配置 ID");
        }
        HostProfileValidation.check(!model.isBlank()
                        || ((slots == null || slots.isEmpty()) && (profileId == null || profileId.isEmpty())),
                "动态时装需要先设置宿主模型");
        HostProfileValidation.check(slots != null && slots.size() <= 64, "时装槽位过多");

        Map<String, PlayerHostCostume> frozenSlots = new LinkedHashMap<>();
        if (slots != null) {
            slots.forEach((slotId, costume) -> {
                HostProfileValidation.requireId(slotId, "时装槽位 ID");
                HostProfileValidation.check(costume != null, "时装槽位 " + slotId + " 缺少配置");
                HostProfileValidation.requireName(costume.getModel(), "时装模型");

                PlayerHostBinding binding = costume.getBinding() == null
                        ? new PlayerHostBinding() : costume.getBinding();
                HostProfileValidation.check("attach".equals(binding.getMode()) || "mapped".equals(binding.getMode()),
                        "时装绑定模式必须是 attach 或 mapped");
                if (binding.getAnchor() != null) {
                    HostProfileValidation.requireName(binding.getAnchor().getBone(), "宿主骨骼");
                    if (binding.getAnchor().getLocator() != null) {
                        HostProfileValidation.requireName(binding.getAnchor().getLocator(), "定位器");
                    }
                }
                if ("attach".equals(binding.getMode())) {
                    HostProfileValidation.requireName(binding.getSourceRoot(), "时装源根骨骼");
                    HostProfileValidation.check(binding.getAnchor() != null
                                    && binding.getAnchor().getBone() != null
                                    && !binding.getAnchor().getBone().isBlank(),
                            "attach 时装需要宿主骨骼");
                }
                Map<String, String> boneMap = binding.getBoneMap() == null
                        ? Collections.emptyMap() : binding.getBoneMap();
                HostProfileValidation.check(boneMap.size() <= 4096, "时装骨骼映射过多");
                boneMap.forEach((source, target) -> {
                    HostProfileValidation.requireName(source, "时装骨骼");
                    HostProfileValidation.requireName(target, "宿主骨骼");
                });

                PlayerHostOffset offset = binding.getOffset() == null
                        ? PlayerHostOffset.zero() : binding.getOffset();
                List<Double> position = freezeVector(offset.getPosition(), false, "时装位置偏移");
                List<Double> rotation = freezeVector(offset.getRotation(), false, "时装旋转偏移");
                List<Double> scaleVector = freezeVector(offset.getScale(), true, "时装缩放偏移");

                PlayerHostHide hide = costume.getHide();
                if (hide != null) {
                    HostProfileValidation.requireHide(hide.getParts(), hide.getBones());
                }
                List<String> renderRoots = validatedRenderRoots(costume.getRenderRoots());

                frozenSlots.put(slotId, new PlayerHostCostume(
                        costume.getModel(),
                        new PlayerHostBinding(
                                binding.getMode(),
                                binding.getSourceRoot() == null ? "" : binding.getSourceRoot(),
                                binding.getAnchor(),
                                Collections.unmodifiableMap(new LinkedHashMap<>(boneMap)),
                                new PlayerHostOffset(position, rotation, scaleVector)
                        ),
                        hide == null ? null : new PlayerHostHide(
                                Collections.unmodifiableList(new ArrayList<>(hide.getParts())),
                                Collections.unmodifiableList(new ArrayList<>(hide.getBones()))
                        ),
                        renderRoots
                ));
            });
        }

        LegacyCostumeState legacy = legacyCostume == null ? new LegacyCostumeState() : legacyCostume;
        Map<String, LegacyCostumeEntry> legacySlots = legacy.getSlots() == null
                ? Collections.emptyMap() : legacy.getSlots();
        HostProfileValidation.check(legacySlots.keySet().stream().allMatch(LEGACY_SLOTS::contains),
                "旧时装槽位无效");
        legacySlots.values().forEach(entry -> {
            HostProfileValidation.check(entry != null, "旧时装条目不能为空");
            HostProfileValidation.requireName(entry.getModel(), "旧时装模型");
        });
        if (legacy.getSuit() != null && !legacy.getSuit().isEmpty()) {
            HostProfileValidation.requireName(legacy.getSuit(), "旧套装模型");
        }
        HostProfileValidation.check(legacy.getSuit() == null || legacy.getSuit().isEmpty()
                || legacySlots.isEmpty(), "套装和分槽时装不能同时装备");

        return new PlayerAppearance(
                model,
                scale,
                variant,
                profileId == null ? "" : profileId,
                packId,
                Collections.unmodifiableMap(frozenSlots),
                new LegacyCostumeState(
                        legacy.getSuit(),
                        legacy.isSuitHide(),
                        Collections.unmodifiableMap(new LinkedHashMap<>(legacySlots))
                )
        );
    }

    /**
     * 旧客户端不支持 render_roots 时，过滤掉依赖该能力的槽位，避免把子树误画成整体时装。
     */
    public PlayerAppearance forRenderRootsCapability(boolean supported) {
        if (slots == null || supported
                || slots.values().stream().noneMatch(costume -> costume.getRenderRoots() != null)) {
            return this;
        }
        Map<String, PlayerHostCostume> compatible = new LinkedHashMap<>();
        slots.forEach((id, costume) -> {
            if (costume.getRenderRoots() == null) {
                compatible.put(id, costume);
            }
        });
        return new PlayerAppearance(model, scale, variant, profileId, packId,
                Collections.unmodifiableMap(compatible), legacyCostume);
    }

    private static List<Double> freezeVector(List<Double> values, boolean invertible, String field) {
        HostProfileValidation.check(values != null && values.size() == 3,
                field + "需要三个有效数");
        List<Double> result = new ArrayList<>(3);
        for (Double value : values) {
            HostProfileValidation.check(value != null && Double.isFinite(value) && Math.abs(value) <= 1000000.0
                            && (!invertible || Math.abs(value) >= 0.000001),
                    field + "需要三个有效数，缩放绝对值不能小于 0.000001");
            result.add(value);
        }
        return Collections.unmodifiableList(result);
    }

    private static List<String> validatedRenderRoots(List<String> values) {
        if (values == null) {
            return null;
        }
        HostProfileValidation.check(values.size() >= 1 && values.size() <= 4096,
                "render_roots 需要 1 至 4096 个骨骼名称");
        List<String> result = new ArrayList<>(values.size());
        for (String value : values) {
            HostProfileValidation.requireName(value, "render_roots 骨骼");
            result.add(value);
        }
        return Collections.unmodifiableList(result);
    }
}
