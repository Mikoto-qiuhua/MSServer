package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 玩家宿主配置校验。
 * 允许运行时通过 null 删除继承字段，但所有实际使用的值必须是已冻结的不可变快照。
 */
public final class HostProfileValidation {

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z][a-z0-9_.-]{0,63}");
    private static final Set<String> FIELDS = Set.of("schema", "model", "parts", "semantic_bones", "locators", "slots");
    private static final Set<String> BODY_PARTS = Set.of("HEAD", "BODY", "LEGS", "FEET", "OTHER");
    private static final Set<String> BIND_PARTS = Set.of("HEAD", "BODY", "LEGS", "FEET");
    private static final Set<String> LOCATOR_KEYS = Set.of("left_hand", "right_hand", "elytra", "elytra_left", "elytra_right");
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private HostProfileValidation() {
    }

    public static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    public static void requireId(String id) {
        requireId(id, "配置 ID");
    }

    public static void requireId(String id, String field) {
        check(id != null && ID_PATTERN.matcher(id).matches(),
                field + "必须以小写字母开头，最多 64 位，仅使用小写字母、数字、点、下划线和短横线");
    }

    public static void requireName(String name) {
        requireName(name, "模型、骨骼或定位器名称");
    }

    public static void requireName(String name, String field) {
        check(name != null && !name.isBlank() && name.length() <= 256 && name.indexOf('\u0000') < 0,
                field + "必须为 1 至 256 位非空文本");
    }

    public static void requireHide(List<String> parts, List<String> bones) {
        check(parts != null && bones != null, "隐藏配置不能为空");
        check(parts.size() <= 4096 && bones.size() <= 4096, "隐藏部位或骨骼数量过多");
        for (String part : parts) {
            check(BODY_PARTS.contains(part), "隐藏部位仅支持 HEAD、BODY、LEGS、FEET、OTHER");
        }
        for (String bone : bones) {
            requireName(bone, "隐藏骨骼");
        }
    }

    /**
     * 校验并冻结一份宿主配置。
     *
     * @param id    宿主配置 ID
     * @param patch 原始配置映射
     * @return 保留 null 删除标记的不可变快照
     */
    public static Map<String, Object> validate(String id, Map<String, Object> patch) {
        requireId(id, "玩家宿主配置 ID");
        check(patch != null, "玩家宿主配置不能为空");
        Map<String, Object> snapshot = asFrozenMap(freeze(patch), "玩家宿主配置", Integer.MAX_VALUE);
        check(snapshot.keySet().stream().allMatch(FIELDS::contains), "宿主配置包含未知字段");
        check(snapshot.get("model") instanceof String, "宿主配置需要 model");
        requireName((String) snapshot.get("model"), "宿主模型");
        check(GSON.toJson(snapshot).length() <= 524288, "宿主配置过大");

        Map<String, Object> active = withoutDeletes(snapshot);
        Object schema = active.get("schema");
        if (schema != null) {
            check(schema instanceof Number && ((Number) schema).doubleValue() == 1.0,
                    "宿主配置 schema 必须是 1");
        }

        Object partsValue = active.get("parts");
        if (partsValue != null) {
            Map<String, Object> parts = asMap(partsValue, "parts", Integer.MAX_VALUE);
            Set<String> assigned = new HashSet<>();
            parts.forEach((part, value) -> {
                check(BIND_PARTS.contains(part), "分部仅支持 HEAD、BODY、LEGS、FEET");
                for (String bone : strings(value, "分部 " + part)) {
                    check(assigned.add(bone), "骨骼不能重复归属: " + bone);
                }
            });
        }

        Object semanticValue = active.get("semantic_bones");
        if (semanticValue != null) {
            Map<String, Object> semanticBones = asMap(semanticValue, "semantic_bones", 4096);
            semanticBones.forEach((key, value) -> {
                requireName(key, "语义骨骼名称");
                check(value instanceof String, "语义骨骼名称无效");
                requireName((String) value, "语义骨骼映射");
            });
        }

        Object locatorsValue = active.get("locators");
        if (locatorsValue != null) {
            Map<String, Object> locators = asMap(locatorsValue, "locators", 32);
            check(!(locators.containsKey("elytra")
                            && (locators.containsKey("elytra_left") || locators.containsKey("elytra_right"))),
                    "整体鞘翅定位器不能与双翼定位器混用");
            locators.forEach((key, value) -> {
                check(LOCATOR_KEYS.contains(key), "未知附件定位器: " + key);
                Map<String, Object> locator = asMap(value, "定位器 " + key, 8);
                check(locator.keySet().stream().allMatch(field -> "bone".equals(field) || "locator".equals(field)),
                        "定位器配置包含未知字段");
                check(locator.get("bone") instanceof String && locator.get("locator") instanceof String,
                        "定位器需要骨骼和 locator 名称");
                requireName((String) locator.get("bone"), "定位器骨骼");
                requireName((String) locator.get("locator"), "定位器名称");
            });
        }

        Object slotsValue = active.get("slots");
        if (slotsValue != null) {
            Map<String, Object> slots = asMap(slotsValue, "slots", 64);
            slots.forEach((key, value) -> {
                requireId(key, "时装槽位 ID");
                Map<String, Object> slot = asMap(value, "时装槽位 " + key, 8);
                check(slot.keySet().stream().allMatch(field ->
                                "label".equals(field) || "order".equals(field) || "default_hide".equals(field)),
                        "时装槽位配置包含未知字段");
                if (slot.containsKey("label")) {
                    Object label = slot.get("label");
                    check(label instanceof String && ((String) label).length() <= 128,
                            "槽位名称不能超过 128 位");
                }
                if (slot.containsKey("order")) {
                    Object order = slot.get("order");
                    check(order instanceof Number, "槽位排序必须是整数");
                    double valueDouble = ((Number) order).doubleValue();
                    check(Double.isFinite(valueDouble) && valueDouble % 1.0 == 0.0
                                    && valueDouble >= Integer.MIN_VALUE && valueDouble <= Integer.MAX_VALUE,
                            "槽位排序必须是整数");
                }
                if (slot.containsKey("default_hide")) {
                    Map<String, Object> hide = asMap(slot.get("default_hide"), "默认隐藏", 8);
                    check(hide.keySet().stream().allMatch(field -> "parts".equals(field) || "bones".equals(field)),
                            "隐藏配置包含未知字段");
                    List<String> hideParts = hide.containsKey("parts")
                            ? strings(hide.get("parts"), "隐藏部位") : Collections.emptyList();
                    List<String> hideBones = hide.containsKey("bones")
                            ? strings(hide.get("bones"), "隐藏骨骼") : Collections.emptyList();
                    requireHide(hideParts, hideBones);
                }
            });
        }

        return snapshot;
    }

    private static Map<String, Object> asMap(Object value, String field, int maximum) {
        check(value instanceof Map<?, ?>, field + "需要映射配置");
        Map<?, ?> raw = (Map<?, ?>) value;
        check(raw.size() <= maximum, field + "数量不能超过 " + maximum);
        Map<String, Object> result = new LinkedHashMap<>();
        raw.forEach((key, item) -> {
            check(key instanceof String, field + "需要字符串键");
            result.put((String) key, item);
        });
        return result;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asFrozenMap(Object value, String field, int maximum) {
        check(value instanceof Map<?, ?>, field + "需要映射配置");
        Map<?, ?> raw = (Map<?, ?>) value;
        check(raw.size() <= maximum, field + "数量不能超过 " + maximum);
        Map<String, Object> result = new LinkedHashMap<>();
        raw.forEach((key, item) -> {
            check(key instanceof String, field + "需要字符串键");
            result.put((String) key, item);
        });
        return (Map<String, Object>) (Map<?, ?>) Collections.unmodifiableMap(result);
    }

    private static List<String> strings(Object value, String field) {
        check(value instanceof List<?>, field + "必须是列表");
        List<?> raw = (List<?>) value;
        check(raw.size() <= 4096, field + "数量过多");
        List<String> result = new ArrayList<>(raw.size());
        for (Object item : raw) {
            check(item instanceof String, field + "只能包含字符串");
            requireName((String) item, field);
            result.add((String) item);
        }
        return result;
    }

    private static Map<String, Object> withoutDeletes(Map<String, Object> value) {
        Map<String, Object> result = new LinkedHashMap<>();
        value.forEach((key, item) -> {
            if (item == null) {
                return;
            }
            if (item instanceof Map<?, ?>) {
                Map<?, ?> raw = (Map<?, ?>) item;
                check(raw.keySet().stream().allMatch(keyItem -> keyItem instanceof String),
                        "宿主配置需要字符串键映射");
                @SuppressWarnings("unchecked")
                Map<String, Object> nested = withoutDeletes((Map<String, Object>) raw);
                result.put(key, nested);
            } else {
                result.put(key, item);
            }
        });
        return result;
    }

    private static Object freeze(Object value) {
        if (value instanceof Map<?, ?>) {
            Map<Object, Object> result = new LinkedHashMap<>();
            ((Map<?, ?>) value).forEach((key, item) -> result.put(key, freeze(item)));
            return Collections.unmodifiableMap(result);
        }
        if (value instanceof List<?>) {
            List<Object> result = new ArrayList<>();
            ((List<?>) value).forEach(item -> result.add(freeze(item)));
            return Collections.unmodifiableList(result);
        }
        return value;
    }
}
