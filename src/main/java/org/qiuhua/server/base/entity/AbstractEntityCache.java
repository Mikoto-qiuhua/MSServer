package org.qiuhua.server.base.entity;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.base.entity.cache.gson.EntityCacheSerializer;

import java.util.UUID;

public abstract class AbstractEntityCache {

    @Getter @SerializedName("entityCacheType")
    protected final String entityCacheType;

    @Getter @SerializedName("x")
    protected final double posX;

    @Getter @SerializedName("y")
    protected final double posY;

    @Getter @SerializedName("z")
    protected final double posZ;

    @Getter @SerializedName("yaw")
    protected final float posYaw;

    @Getter @SerializedName("pitch")
    protected final float posPitch;

    @Getter @SerializedName("chunkZ")
    protected final int chunkZ;

    @Getter @SerializedName("chunkX")
    protected final int chunkX;

    @Getter @SerializedName("uuid")
    protected final UUID uuid;

    @Getter @SerializedName("entityConfigId")
    protected final String entityConfigId;

    public AbstractEntityCache(Entity entity, String entityConfigId, String entityCacheType){
        Chunk chunk = entity.getChunk();
        Pos pos = entity.getPosition();
        this.chunkX = chunk.getChunkX();
        this.chunkZ = chunk.getChunkZ();
        this.posX = pos.x();
        this.posY = pos.y();
        this.posZ = pos.z();
        this.posYaw = pos.yaw();
        this.posPitch = pos.pitch();
        this.uuid = entity.getUuid();
        this.entityCacheType = entityCacheType;
        this.entityConfigId = entityConfigId;
    }



    public abstract boolean spawnEntity(Instance instance);



    public Pos getPos(){
        return new Pos(posX, posY, posZ, posYaw, posPitch);
    }



    /**
     * 将当前对象序列化为 JSON 字符串
     */
    public String toJson() {
        return EntityCacheSerializer.toJson(this);
    }

    /**
     * 将 JSON 字符串反序列化为 AbstractEntityCache 对象
     * @param json JSON 字符串
     * @return 反序列化后的对象
     */
    public static AbstractEntityCache fromJson(String json) {
        return EntityCacheSerializer.fromJson(json);
    }

}
