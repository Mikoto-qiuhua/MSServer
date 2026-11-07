package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 渲染根列表的 Gson 适配器，避免数字或布尔值被隐式转换成骨骼名称。
 */
public final class PlayerHostRenderRootsAdapter extends TypeAdapter<List<String>> {

    private static final int MAX_RENDER_ROOTS = 4096;

    @Override
    public void write(JsonWriter writer, List<String> roots) throws IOException {
        if (roots == null) {
            writer.nullValue();
            return;
        }
        writer.beginArray();
        for (String root : roots) {
            writer.value(root);
        }
        writer.endArray();
    }

    @Override
    public List<String> read(JsonReader reader) throws IOException {
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull();
            return null;
        }
        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
            throw new JsonParseException("render_roots 必须是字符串数组");
        }
        List<String> roots = new ArrayList<>();
        reader.beginArray();
        while (reader.hasNext()) {
            if (roots.size() >= MAX_RENDER_ROOTS) {
                throw new JsonParseException("render_roots 骨骼数量超过 " + MAX_RENDER_ROOTS);
            }
            if (reader.peek() != JsonToken.STRING) {
                throw new JsonParseException("render_roots 中的骨骼名称必须是字符串");
            }
            roots.add(reader.nextString());
        }
        reader.endArray();
        return roots;
    }
}
