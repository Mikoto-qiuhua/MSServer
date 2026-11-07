package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.Map;

/**
 * 保留宿主配置中的 null 删除标记，同时不改变其他旧版 JSON 字段的默认行为。
 */
public final class PlayerHostProfileMapAdapter extends TypeAdapter<Map<String, Map<String, Object>>> {

    private static final Gson GSON = new GsonBuilder().serializeNulls().create();
    private static final Type TYPE = new TypeToken<Map<String, Map<String, Object>>>() {
    }.getType();

    @Override
    public void write(JsonWriter writer, Map<String, Map<String, Object>> value) throws IOException {
        GSON.toJson(value, TYPE, writer);
    }

    @Override
    public Map<String, Map<String, Object>> read(JsonReader reader) throws IOException {
        return GSON.fromJson(reader, TYPE);
    }
}
