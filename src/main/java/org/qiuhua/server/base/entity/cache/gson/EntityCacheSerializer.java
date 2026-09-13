package org.qiuhua.server.base.entity.cache.gson;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import org.qiuhua.server.base.entity.AbstractEntityCache;
import org.qiuhua.server.base.entity.cache.FurnitureEntityCache;
import org.qiuhua.server.base.entity.cache.NPCEntityCache;
import org.qiuhua.server.base.entity.cache.TrainingDummiesCache;
import org.qiuhua.server.base.world.AbstractWorldInstance;

import org.qiuhua.server.utils.logger.MSLogger;

import java.io.*;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EntityCacheSerializer {

    private static final Gson GSON = createGson();

    // 定义 Map 的类型，用于 Gson 反序列化
    private static final Type MAP_TYPE = new TypeToken<Map<AbstractWorldInstance.ChunkPoint, Map<UUID,AbstractEntityCache>>>(){}.getType();

    private static Gson createGson() {
        //创建 RuntimeTypeAdapterFactory 来处理抽象类
        RuntimeTypeAdapterFactory<AbstractEntityCache> typeFactory =
                RuntimeTypeAdapterFactory.of(AbstractEntityCache.class, "entityCacheType", true)
                        .registerSubtype(FurnitureEntityCache.class, "家具")
                        .registerSubtype(NPCEntityCache.class, "NPC")
                        .registerSubtype(TrainingDummiesCache.class, "训练假人");

        return new GsonBuilder()
                .setPrettyPrinting()
                .enableComplexMapKeySerialization()
                .registerTypeAdapterFactory(typeFactory)
                .registerTypeAdapter(AbstractWorldInstance.ChunkPoint.class, new ChunkPointAdapter())
                .create();
    }


    /**
     * 保存实体缓存 Map 到 JS 文件
     */
    public static void saveEntityCache(Map<AbstractWorldInstance.ChunkPoint, Map<UUID, AbstractEntityCache>> entityCacheMap, File dataFile){
        try (Writer writer = new FileWriter(dataFile)) {
            GSON.toJson(entityCacheMap, writer);
            MSLogger.debug("成功保存 {} 个实体缓存到 {}",entityCacheMap.size() , dataFile.getPath());
        } catch (IOException e) {
            MSLogger.error("{} 个实体保存失败", e, entityCacheMap.size());
        }
    }


    /**
     * 从 JS 文件加载实体缓存 Map
     */
    public static Map<AbstractWorldInstance.ChunkPoint, Map<UUID, AbstractEntityCache>> loadEntityCache(File dataFile){
        try (Reader reader = new FileReader(dataFile)){
            Map<AbstractWorldInstance.ChunkPoint, Map<UUID, AbstractEntityCache>> loaded =
                    GSON.fromJson(reader, MAP_TYPE);

            if(loaded != null) {
                return loaded;
            }
        }catch(IOException | JsonSyntaxException e){
            MSLogger.error("{} 实体缓存加载失败", e, dataFile.getPath());
        }
        return new HashMap<>();
    }









    /**
     * 将实体缓存对象序列化为 JSON 字符串
     */
    public static String toJson(AbstractEntityCache entityCache) {
        return GSON.toJson(entityCache);
    }

    /**
     * 将 JSON 字符串反序列化为实体缓存对象
     */
    public static AbstractEntityCache fromJson(String json) {
        return GSON.fromJson(json, AbstractEntityCache.class);
    }

    /**
     * 将实体缓存对象序列化为 JsonObject
     */
    public static JsonObject toJsonObject(AbstractEntityCache entityCache) {
        return GSON.toJsonTree(entityCache).getAsJsonObject();
    }

    /**
     * 从 JsonObject 反序列化为实体缓存对象
     */
    public static AbstractEntityCache fromJsonObject(JsonObject jsonObject) {
        return GSON.fromJson(jsonObject, AbstractEntityCache.class);
    }

    public static class ChunkPointAdapter extends TypeAdapter<AbstractWorldInstance.ChunkPoint> {

        @Override
        public void write(JsonWriter out, AbstractWorldInstance.ChunkPoint chunkPoint) throws IOException {
            // 将 Record 序列化为 JSON 对象
            out.beginObject();
            out.name("x").value(chunkPoint.x());
            out.name("z").value(chunkPoint.z());
            out.endObject();
        }

        @Override
        public AbstractWorldInstance.ChunkPoint read(JsonReader in) throws IOException {
            int x = 0;
            int z = 0;
            in.beginObject();
            while (in.hasNext()) {
                String name = in.nextName();
                switch (name) {
                    case "x":
                        x = in.nextInt();
                        break;
                    case "z":
                        z = in.nextInt();
                        break;
                    default:
                        in.skipValue();
                        break;
                }
            }
            in.endObject();

            return new AbstractWorldInstance.ChunkPoint(x, z);
        }
    }

}
