package org.qiuhua.server.arcartx.core.effect.data;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;

import java.util.UUID;

public class EffectPosition {

    @SerializedName("x")
    @Getter
    private final double x;

    @SerializedName("y")
    @Getter
    private final double y;

    @SerializedName("z")
    @Getter
    private final double z;

    @SerializedName("pitch")
    @Getter
    private final float pitch;

    @SerializedName("yaw")
    @Getter
    private final float yaw;

    @SerializedName("roll")
    @Getter
    private final float roll;

    @SerializedName("followEntity")
    @Getter
    private final UUID bindEntity;

    @SerializedName("followPitch")
    @Getter
    private final boolean followPitch;

    @SerializedName("followYaw")
    @Getter
    private final boolean followYaw;

    private EffectPosition(double x, double y, double z, float pitch, float yaw, float roll, UUID bindEntity, boolean followPitch, boolean followYaw) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.pitch = pitch;
        this.yaw = yaw;
        this.roll = roll;
        this.bindEntity = bindEntity;
        this.followPitch = followPitch;
        this.followYaw = followYaw;
    }


    /**
     * 伴生对象，提供静态工厂方法
     */
    public static final class Companion {
        private Companion() {}

        /**
         * 创建跟随实体的特效位置
         * 完全跟随实体，包括位置和旋转角度
         *
         * @param entity 要跟随的实体
         * @return 特效位置对象
         */
        public static EffectPosition followEntity(Entity entity) {
            return new EffectPosition(0.0, 0.0, 0.0, 0.0f, 0.0f, 0.0f,
                    entity.getUuid(), true, true);
        }

        /**
         * 创建跟随实体的特效位置
         * 可以指定是否跟随旋转角度
         *
         * @param entity 要跟随的实体
         * @param pitch 特效的俯仰角
         * @param yaw 特效的偏航角
         * @param followPitch 是否跟随实体的俯仰角
         * @param followYaw 是否跟随实体的偏航角
         * @return 特效位置对象
         */
        public static EffectPosition followEntity(Entity entity, float pitch, float yaw,
                                                  boolean followPitch, boolean followYaw) {
            return new EffectPosition(0.0, 0.0, 0.0, pitch, yaw, 0.0f,
                    entity.getUuid(), followPitch, followYaw);
        }

        /**
         * 创建跟随实体的特效位置
         * 可以指定偏移量和旋转参数
         *
         * @param entity 要跟随的实体
         * @param xOffset X轴偏移量
         * @param yOffset Y轴偏移量
         * @param zOffset Z轴偏移量
         * @param pitch 特效的俯仰角
         * @param yaw 特效的偏航角
         * @param roll 特效的滚转角
         * @param followPitch 是否跟随实体的俯仰角
         * @param followYaw 是否跟随实体的偏航角
         * @return 特效位置对象
         */
        public static EffectPosition followEntity(Entity entity, double xOffset, double yOffset,
                                                  double zOffset, float pitch, float yaw, float roll,
                                                  boolean followPitch, boolean followYaw) {
            return new EffectPosition(xOffset, yOffset, zOffset, pitch, yaw, roll,
                    entity.getUuid(), followPitch, followYaw);
        }

        /**
         * 通过UUID创建跟随实体的特效位置
         * 当实体可能还未加载时使用
         *
         * @param entity 要跟随的实体UUID
         * @param xOffset X轴偏移量
         * @param yOffset Y轴偏移量
         * @param zOffset Z轴偏移量
         * @param pitch 特效的俯仰角
         * @param yaw 特效的偏航角
         * @param roll 特效的滚转角
         * @param followPitch 是否跟随实体的俯仰角
         * @param followYaw 是否跟随实体的偏航角
         * @return 特效位置对象
         */
        public static EffectPosition followEntity(UUID entity, double xOffset, double yOffset,
                                                  double zOffset, float pitch, float yaw, float roll,
                                                  boolean followPitch, boolean followYaw) {
            return new EffectPosition(xOffset, yOffset, zOffset, pitch, yaw, roll,
                    entity, followPitch, followYaw);
        }

        /**
         * 创建静态特效位置
         *
         * @param x X坐标
         * @param y Y坐标
         * @param z Z坐标
         * @param pitch 俯仰角
         * @param yaw 偏航角
         * @return 特效位置对象
         */
        public static EffectPosition position(double x, double y, double z, float pitch, float yaw) {
            return new EffectPosition(x, y, z, pitch, yaw, 0.0f, null, false, false);
        }

        /**
         * 从pos创建静态特效位置
         *
         * @param pos 位置对象
         * @return 特效位置对象
         */
        public static EffectPosition position(Pos pos) {
            return new EffectPosition(pos.x(), pos.y(), pos.z(),
                    pos.pitch(), pos.yaw(), 0.0f, null, false, false);
        }

        /**
         * 从pos创建静态特效位置，并指定滚转角
         *
         * @param pos 位置对象
         * @param roll 滚转角
         * @return 特效位置对象
         */
        public static EffectPosition position(Pos pos, float roll) {
            return new EffectPosition(pos.x(), pos.y(), pos.z(),
                    pos.pitch(), pos.yaw(), roll, null, false, false);
        }
    }


}
