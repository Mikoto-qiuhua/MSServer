package org.qiuhua.server.arcartx.core.playerhost;

import org.qiuhua.server.arcartx.util.JsonUtils;

import java.util.*;
import java.util.regex.Pattern;

/**
 * 玩家宿主配置与外观数据的边界校验。
 * 所有输入都来自服务端配置或插件 API，校验失败直接拒绝，不做兜底映射。
 */
public class PlayerHostValidation {

    /**
     * 客户端支持自定义玩家宿主的能力名
     */
    public static final String CAP_CUSTOM_PLAYER_HOST = "custom_player_host_v1";

    /**
     * 客户端支持时装 render_roots 的能力名
     */
    public static final String CAP_COSTUME_RENDER_ROOTS = "custom_costume_render_roots_v1";

    /**
     * 配置 ID、能力名的格式：小写字母开头，最多 64 位
     */
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z][a-z0-9_.-]{0,63}");

    /**
     * 宿主配置允许的顶层字段
     */
    private static final Set<String> PROFILE_FIELDS = Set.of("schema", "model", "parts", "semantic_bones", "locators", "slots");

    /**
     * 身体分部允许的键，OTHER 只能用于隐藏配置
     */
    private static final Set<String> PART_KEYS = Set.of("HEAD", "BODY", "LEGS", "FEET");

    /**
     * 隐藏配置允许的部位
     */
    private static final Set<String> HIDE_PARTS = Set.of("HEAD", "BODY", "LEGS", "FEET", "OTHER");

    /**
     * 允许的附件定位器
     */
    private static final Set<String> LOCATOR_KEYS = Set.of("left_hand", "right_hand", "elytra", "elytra_left", "elytra_right");

    /**
     * 单个客户端能力列表的最大条目数
     */
    private static final int MAX_CAPABILITIES = 128;

    /**
     * 单次外观允许的最大时装槽位数
     */
    private static final int MAX_SLOTS = 64;

    /**
     * render_roots 允许的最大骨骼数量
     */
    private static final int MAX_RENDER_ROOTS = 4096;

    /**
     * bone_map 允许的最大映射数量
     */
    private static final int MAX_BONE_MAP = 4096;

    /**
     * 单份宿主配置允许的最大 JSON 长度
     */
    private static final int MAX_PROFILE_JSON = 524288;

    /**
     * 解析客户端能力列表。
     *
     * @param values 客户端上报的能力列表，可为空
     * @return 不可变能力集合；返回 null 表示握手包畸形，应直接丢弃
     */
    public static Set<String> parseCapabilities(List<String> values) {
        if (values == null) {
            return Collections.emptySet();
        }
        if (values.size() > MAX_CAPABILITIES) {
            return null;
        }
        Set<String> result = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null || !ID_PATTERN.matcher(value).matches()) {
                return null;
            }
            result.add(value);
        }
        return Collections.unmodifiableSet(result);
    }

    /**
     * 校验配置 ID、槽位 ID 或能力名。
     *
     * @param id 待校验的 ID
     */
    public static void requireId(String id) {
        if(id == null || !ID_PATTERN.matcher(id).matches()){
            throw new IllegalArgumentException("ID 必须以小写字母开头，最多 64 位，仅使用小写字母、数字、点、下划线和短横线: " + id);
        }
    }

    /**
     * 校验模型、骨骼或定位器名称。
     *
     * @param name 待校验的名称
     */
    public static void requireName(String name) {
        if(name == null || name.isBlank() || name.length() > 256 || name.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("模型、骨骼或定位器名称必须为 1 至 256 位非空文本");
        }
    }

    /**
     * 校验隐藏配置。
     *
     * @param parts 需要隐藏的部位
     * @param bones 需要隐藏的精确骨骼
     */
    public static void requireHide(List<String> parts, List<String> bones) {
        if(parts.size() > 4096 || bones.size() > 4096){
            throw new IllegalArgumentException("隐藏部位或骨骼数量过多");
        }
        for(String part : parts){
            if(!HIDE_PARTS.contains(part)){
                throw new IllegalArgumentException("隐藏部位仅支持 HEAD、BODY、LEGS、FEET、OTHER: " + part);
            }
        }
        bones.forEach(PlayerHostValidation::requireName);
    }

    /**
     * 校验并冻结一份宿主配置（服务端 yml）。
     *
     * @param id  配置 ID
     * @param raw 原始配置映射
     * @return 不可变配置快照
     */
    public static Map<String, Object> validateProfile(String id, Map<String, Object> raw) {
        requireId(id);
        Map<String, Object> snapshot = freezeMap(raw);
        if (!PROFILE_FIELDS.containsAll(snapshot.keySet())) {
            Set<String> unknown = new HashSet<>(snapshot.keySet());
            unknown.removeAll(PROFILE_FIELDS);
            throw new IllegalArgumentException("宿主配置包含未知字段: " + unknown);
        }
        Object model = snapshot.get("model");
        if (!(model instanceof String modelId)) {
            throw new IllegalArgumentException("宿主配置需要 model");
        }
        requireName(modelId);
        if (JsonUtils.toJson(snapshot).length() > MAX_PROFILE_JSON) {
            throw new IllegalArgumentException("宿主配置过大");
        }

        Object schema = snapshot.get("schema");
        if (schema != null && (!(schema instanceof Number number) || number.doubleValue() != 1.0)) {
            throw new IllegalArgumentException("宿主配置 schema 必须是 1");
        }

        validateParts(snapshot.get("parts"));
        validateSemanticBones(snapshot.get("semantic_bones"));
        validateLocators(snapshot.get("locators"));
        validateSlots(snapshot.get("slots"));

        return snapshot;
    }


    /**
     * 校验单个时装槽位的穿戴数据。
     *
     * @param model       时装模型 ID
     * @param binding     绑定方式
     * @param hide        隐藏配置，可为空
     * @param renderRoots 渲染根骨骼，可为空
     */
    public static void validateCostume(String model, PlayerHostBinding binding,
                                       PlayerHostHide hide, List<String> renderRoots) {
        requireName(model);
        if (binding == null) {
            throw new IllegalArgumentException("时装绑定不能为空");
        }
        String mode = binding.getMode();
        if (!PlayerHostBinding.MODE_ATTACH.equals(mode) && !PlayerHostBinding.MODE_MAPPED.equals(mode)) {
            throw new IllegalArgumentException("时装绑定模式必须是 attach 或 mapped: " + mode);
        }
        if (PlayerHostBinding.MODE_ATTACH.equals(mode)) {
            requireName(binding.getSourceRoot());
            if (binding.getAnchor() == null || binding.getAnchor().getBone() == null
                    || binding.getAnchor().getBone().isBlank()) {
                throw new IllegalArgumentException("attach 时装需要宿主骨骼");
            }
        }
        PlayerHostAnchor anchor = binding.getAnchor();
        if (anchor != null) {
            requireName(anchor.getBone());
            if (anchor.getLocator() != null) {
                requireName(anchor.getLocator());
            }
        }
        if (binding.getBoneMap().size() > MAX_BONE_MAP) {
            throw new IllegalArgumentException("时装骨骼映射过多");
        }
        binding.getBoneMap().forEach((source, target) -> {
            requireName(source);
            requireName(target);
        });
        validateOffset(binding.getOffset());

        if (hide != null) {
            requireHide(hide.getParts(), hide.getBones());
        }
        if (renderRoots != null) {
            if (renderRoots.isEmpty() || renderRoots.size() > MAX_RENDER_ROOTS) {
                throw new IllegalArgumentException("render_roots 需要 1 至 " + MAX_RENDER_ROOTS + " 个骨骼名称");
            }
            renderRoots.forEach(PlayerHostValidation::requireName);
        }
    }

    /**
     * 校验身体分部配置。
     *
     * @param value parts 原始值
     */
    private static void validateParts(Object value) {
        if (value == null) {
            return;
        }
        Map<String, Object> parts = asMap(value, "parts");
        Set<String> assigned = new HashSet<>();
        for (Map.Entry<String, Object> entry : parts.entrySet()) {
            if (!PART_KEYS.contains(entry.getKey())) {
                throw new IllegalArgumentException("分部仅支持 HEAD、BODY、LEGS、FEET: " + entry.getKey());
            }
            for (String bone : asStringList(entry.getValue(), "parts")) {
                requireName(bone);
                if (!assigned.add(bone)) {
                    throw new IllegalArgumentException("骨骼不能重复归属: " + bone);
                }
            }
        }
    }

    /**
     * 校验语义骨骼配置。
     *
     * @param value semantic_bones 原始值
     */
    private static void validateSemanticBones(Object value) {
        if (value == null) {
            return;
        }
        Map<String, Object> semantic = asMap(value, "semantic_bones");
        semantic.forEach((key, bone) -> {
            requireName(key);
            if (!(bone instanceof String name)) {
                throw new IllegalArgumentException("语义骨骼名称无效: " + key);
            }
            requireName(name);
        });
    }

    /**
     * 校验附件定位器配置。
     *
     * @param value locators 原始值
     */
    private static void validateLocators(Object value) {
        if (value == null) {
            return;
        }
        Map<String, Object> locators = asMap(value, "locators");
        if (locators.size() > 32) {
            throw new IllegalArgumentException("定位器配置过多");
        }
        if (locators.containsKey("elytra")
                && (locators.containsKey("elytra_left") || locators.containsKey("elytra_right"))) {
            throw new IllegalArgumentException("整体鞘翅定位器不能与双翼定位器混用");
        }
        locators.forEach((key, item) -> {
            if (!LOCATOR_KEYS.contains(key)) {
                throw new IllegalArgumentException("未知附件定位器: " + key);
            }
            Map<String, Object> locator = asMap(item, "locators." + key);
            if (!Set.of("bone", "locator").containsAll(locator.keySet())) {
                throw new IllegalArgumentException("定位器配置包含未知字段: " + key);
            }
            Object bone = locator.get("bone");
            Object locatorName = locator.get("locator");
            if (!(bone instanceof String boneName) || !(locatorName instanceof String locatorId)) {
                throw new IllegalArgumentException("定位器需要骨骼和 locator 名称: " + key);
            }
            requireName(boneName);
            requireName(locatorId);
        });
    }

    /**
     * 校验时装槽位配置。
     *
     * @param value slots 原始值
     */
    private static void validateSlots(Object value) {
        if (value == null) {
            return;
        }
        Map<String, Object> slots = asMap(value, "slots");
        if (slots.size() > MAX_SLOTS) {
            throw new IllegalArgumentException("时装槽位过多，最多 " + MAX_SLOTS + " 个");
        }
        slots.forEach((slotId, item) -> {
            requireId(slotId);
            Map<String, Object> slot = asMap(item, "slots." + slotId);
            if (!Set.of("label", "order", "default_hide").containsAll(slot.keySet())) {
                throw new IllegalArgumentException("时装槽位配置包含未知字段: " + slotId);
            }
            Object label = slot.get("label");
            if (label != null && (!(label instanceof String text) || text.length() > 128)) {
                throw new IllegalArgumentException("槽位名称不能超过 128 位: " + slotId);
            }
            Object order = slot.get("order");
            if (order != null) {
                if (!(order instanceof Number number)) {
                    throw new IllegalArgumentException("槽位排序必须是整数: " + slotId);
                }
                double valueNumber = number.doubleValue();
                if (!Double.isFinite(valueNumber) || valueNumber % 1.0 != 0.0
                        || valueNumber < Integer.MIN_VALUE || valueNumber > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException("槽位排序必须是整数: " + slotId);
                }
            }
            Object defaultHide = slot.get("default_hide");
            if (defaultHide != null) {
                Map<String, Object> hide = asMap(defaultHide, "slots." + slotId + ".default_hide");
                if (!Set.of("parts", "bones").containsAll(hide.keySet())) {
                    throw new IllegalArgumentException("隐藏配置包含未知字段: " + slotId);
                }
                List<String> parts = hide.containsKey("parts")
                        ? asStringList(hide.get("parts"), "default_hide.parts")
                        : Collections.emptyList();
                List<String> bones = hide.containsKey("bones")
                        ? asStringList(hide.get("bones"), "default_hide.bones")
                        : Collections.emptyList();
                requireHide(parts, bones);
            }
        });
    }

    /**
     * 校验绑定偏移。
     *
     * @param offset 偏移数据
     */
    private static void validateOffset(PlayerHostOffset offset) {
        PlayerHostOffset value = offset == null ? new PlayerHostOffset() : offset;
        validateVector(value.getPosition(), false);
        validateVector(value.getRotation(), false);
        validateVector(value.getScale(), true);
    }

    /**
     * 校验三元向量。
     *
     * @param values     向量值
     * @param invertible 是否要求每个分量绝对值不能接近 0（用于缩放）
     */
    private static void validateVector(List<Double> values, boolean invertible) {
        if (values.size() != 3) {
            throw new IllegalArgumentException("时装偏移需要三个有效数");
        }
        for (Double number : values) {
            if (number == null || !Double.isFinite(number) || Math.abs(number) > 1000000.0
                    || (invertible && Math.abs(number) < 0.000001)) {
                throw new IllegalArgumentException("时装偏移数值无效");
            }
        }
    }

    /**
     * 将原始值转换为字符串键 Map。
     *
     * @param value 原始值
     * @param field 字段名，用于错误信息
     * @return 普通 Map
     */
    private static Map<String, Object> asMap(Object value, String field) {
        if (!(value instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException(field + " 必须是映射");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException(field + " 必须是字符串键映射");
            }
            result.put(key, entry.getValue());
        }
        return result;
    }

    /**
     * 将原始值转换为字符串列表。
     *
     * @param value 原始值
     * @param field 字段名，用于错误信息
     * @return 字符串列表
     */
    private static List<String> asStringList(Object value, String field) {
        if (!(value instanceof List<?> list) || list.size() > 4096) {
            throw new IllegalArgumentException(field + " 必须是字符串列表");
        }
        List<String> result = new ArrayList<>(list.size());
        for (Object item : list) {
            if (!(item instanceof String text)) {
                throw new IllegalArgumentException(field + " 中的元素必须是字符串");
            }
            result.add(text);
        }
        return result;
    }

    /**
     * 深拷贝并冻结配置 Map。
     *
     * @param raw 原始配置
     * @return 不可变配置
     */
    private static Map<String, Object> freezeMap(Map<String, Object> raw) {
        Map<String, Object> result = new LinkedHashMap<>();
        raw.forEach((key, value) -> result.put(key, freeze(value)));
        return Collections.unmodifiableMap(result);
    }

    /**
     * 递归冻结配置值。
     *
     * @param value 原始值
     * @return 不可变副本
     */
    private static Object freeze(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String key)) {
                    throw new IllegalArgumentException("宿主配置需要字符串键映射");
                }
                result.put(key, freeze(entry.getValue()));
            }
            return Collections.unmodifiableMap(result);
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>(list.size());
            list.forEach(item -> result.add(freeze(item)));
            return Collections.unmodifiableList(result);
        }
        if (value instanceof Number || value instanceof String || value instanceof Boolean || value == null) {
            return value;
        }
        throw new IllegalArgumentException("宿主配置包含不支持的值类型: " + value.getClass().getName());
    }

}
