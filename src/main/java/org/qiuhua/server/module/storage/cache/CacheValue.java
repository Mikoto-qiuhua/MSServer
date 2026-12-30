package org.qiuhua.server.module.storage.cache;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * 单个模块的缓存内容。
 *
 * <p>缓存里的 value 是 {@code {v,f,d}} 三段：版本号、会话 fence、模块数据 JSON。
 * 读取时必须用这三段做校验，不能直接把 d 当成有效数据。</p>
 *
 * @param version 写入时的 player_meta.data_version
 * @param fence   写入时的会话 fence
 * @param data    模块聚合数据 JSON，支持一个玩家多行
 */
public record CacheValue(long version, long fence, String data) {

    private static final Gson GSON = new Gson();

    private static final String FIELD_VERSION = "v";
    private static final String FIELD_FENCE = "f";
    private static final String FIELD_DATA = "d";

    /**
     * 序列化为缓存字符串。
     *
     * <p>不用反射序列化 record，避免受 Gson 版本影响。</p>
     */
    public String encode() {
        JsonObject object = new JsonObject();
        object.addProperty(FIELD_VERSION, version);
        object.addProperty(FIELD_FENCE, fence);
        object.addProperty(FIELD_DATA, data);
        return GSON.toJson(object);
    }

    /**
     * 反序列化。
     *
     * @return 格式不合法时返回 null，调用方按未命中处理并删除该 key
     */
    public static CacheValue decode(String json) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            JsonObject object = JsonParser.parseString(json).getAsJsonObject();
            if (!object.has(FIELD_VERSION) || !object.has(FIELD_DATA)) {
                return null;
            }
            long fence = object.has(FIELD_FENCE) ? object.get(FIELD_FENCE).getAsLong() : 0L;
            return new CacheValue(object.get(FIELD_VERSION).getAsLong(), fence,
                    object.get(FIELD_DATA).getAsString());
        } catch (RuntimeException exception) {
            // 结构不合法、类型不匹配都视为脏数据。
            return null;
        }
    }
}
