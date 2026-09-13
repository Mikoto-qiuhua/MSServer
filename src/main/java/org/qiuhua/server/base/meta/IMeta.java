package org.qiuhua.server.base.meta;

import java.util.Map;

import static org.qiuhua.server.utils.yaml.util.NumberConversions.toDouble;
import static org.qiuhua.server.utils.yaml.util.NumberConversions.toInt;

/**
 * 临时数据存储接口，支持类似 JSON 的结构化数据。
 * <p>
 * 实现类需要提供一个 {@code Map<String, Object>} 用于存储数据。该 Map 中的值允许的类型为：
 * <ul>
 *   <li>基础类型及其包装类：{@link String}、{@link Number} 的子类（如 {@link Integer}、{@link Double}）、
 *       {@link Boolean}、{@link Character}、{@code null}</li>
 *   <li>嵌套的 {@code Map<String, Object>}，其中键必须为 {@link String}，值递归遵循本规则</li>
 *   <li>嵌套的 {@code List<Object>}，其中元素递归遵循本规则</li>
 * </ul>
 * 不支持存储其他任意对象（如自定义类实例、数组等）。
 * </p>
 * <p>
 * 该接口提供了若干默认方法用于便捷地读取基础类型的值（字符串、整数、布尔、浮点数）。
 * 对于嵌套的 Map 或 List，调用方可以直接通过 {@link #getMeta()} 获取原始 Map 后自行处理。
 * </p>
 * <p>
 * <b>实现建议：</b><br>
 * - 在构造时对放入的数据进行类型检查，确保符合上述规则。<br>
 * - 建议返回不可修改的 Map 视图（如 {@link java.util.Collections#unmodifiableMap}）以防止后续意外修改。<br>
 * - 若需修改数据，应通过专门的 builder 或 setter 进行校验。
 * </p>
 *
 */
public interface IMeta {

    /**
     * 获取原始数据存储的 Map。
     * <p>
     * 该 Map 中的值必须符合接口注释中定义的类型规则（基础类型、嵌套 Map、嵌套 List）。
     * 实现类应尽量返回不可修改的视图，以保证数据不被意外改变。
     * </p>
     *
     * @return 存储键值对的 Map
     */
    Map<String, Object> getMeta();

    /**
     * 根据键获取字符串值。
     * <p>
     * 如果键不存在，则尝试使用 Map 中原本存储的值（作为默认值）的字符串形式；
     * 若该默认值为 {@code null}，则返回 {@code null}。
     * </p>
     *
     * @param key 键名，不能为 {@code null}
     * @return 键对应的字符串形式；若键不存在且原默认值为 {@code null}，则返回 {@code null}
     */
    default String getMetaString(String key) {
        Object def = getMeta().get(key);
        return getMetaString(key, def != null ? def.toString() : null);
    }

    /**
     * 根据键获取字符串值，如果键不存在或值为 {@code null}，则返回指定的默认值。
     *
     * @param key 键名，不能为 {@code null}
     * @param def 默认值
     * @return 键对应的字符串形式，或默认值
     */
    default String getMetaString(String key, String def) {
        Object val = getMeta().get(key);
        return (val != null) ? val.toString() : def;
    }

    /**
     * 根据键获取整数值。
     * <p>
     * 如果键不存在，则尝试使用 Map 中原本存储的值作为默认值，
     * 若该默认值是 {@link Number} 类型则转换为 {@code int}，否则返回 {@code 0}。
     * </p>
     * <p>
     * <b>注意：</b>要求实际存储的值为 {@link Number} 类型或其子类，否则可能返回非预期值。
     * </p>
     *
     * @param key 键名
     * @return 整数值
     */
    default int getMetaInt(String key) {
        Object def = getMeta().get(key);
        return getMetaInt(key, (def instanceof Number) ? toInt(def) : 0);
    }

    /**
     * 根据键获取整数值，如果键不存在或值不是 {@link Number} 类型，则返回指定的默认值。
     *
     * @param key 键名
     * @param def 默认值
     * @return 整数值
     */
    default int getMetaInt(String key, int def) {
        Object val = getMeta().get(key);
        return (val instanceof Number) ? toInt(val) : def;
    }

    /**
     * 根据键获取长整数值。
     * <p>
     * 如果键不存在，则尝试使用 Map 中原本存储的值作为默认值，
     * 若该默认值是 {@link Number} 类型则转换为 {@code long}，否则返回 {@code 0L}。
     * </p>
     * <p>
     * <b>注意：</b>要求实际存储的值为 {@link Number} 类型或其子类，否则可能返回非预期值。
     * </p>
     *
     * @param key 键名
     * @return 长整数值
     */
    default long getMetaLong(String key) {
        Object def = getMeta().get(key);
        return getMetaLong(key, (def instanceof Number) ? ((Number) def).longValue() : 0L);
    }

    /**
     * 根据键获取长整数值，如果键不存在或值不是 {@link Number} 类型，则返回指定的默认值。
     *
     * @param key 键名
     * @param def 默认值
     * @return 长整数值
     */
    default long getMetaLong(String key, long def) {
        Object val = getMeta().get(key);
        return (val instanceof Number) ? ((Number) val).longValue() : def;
    }


    /**
     * 根据键获取布尔值。
     * <p>
     * 如果键不存在，则尝试使用 Map 中原本存储的值作为默认值，
     * 若该默认值是 {@link Boolean} 类型则返回它，否则返回 {@code false}。
     * </p>
     *
     * @param key 键名
     * @return 布尔值
     */
    default boolean getMetaBoolean(String key) {
        Object def = getMeta().get(key);
        return getMetaBoolean(key, (def instanceof Boolean) ? (Boolean) def : false);
    }

    /**
     * 根据键获取布尔值，如果键不存在或值不是 {@link Boolean} 类型，则返回指定的默认值。
     *
     * @param key 键名
     * @param def 默认值
     * @return 布尔值
     */
    default boolean getMetaBoolean(String key, boolean def) {
        Object val = getMeta().get(key);
        return (val instanceof Boolean) ? (Boolean) val : def;
    }

    /**
     * 根据键获取双精度浮点值。
     * <p>
     * 如果键不存在，则尝试使用 Map 中原本存储的值作为默认值，
     * 若该默认值是 {@link Number} 类型则转换为 {@code double}，否则返回 {@code 0.0}。
     * </p>
     *
     * @param key 键名
     * @return 双精度浮点值
     */
    default double getMetaDouble(String key) {
        Object def = getMeta().get(key);
        return getMetaDouble(key, (def instanceof Number) ? toDouble(def) : 0);
    }

    /**
     * 根据键获取双精度浮点值，如果键不存在或值不是 {@link Number} 类型，则返回指定的默认值。
     *
     * @param key 键名
     * @param def 默认值
     * @return 双精度浮点值
     */
    default double getMetaDouble(String key, double def) {
        Object val = getMeta().get(key);
        return (val instanceof Number) ? toDouble(val) : def;
    }

}
