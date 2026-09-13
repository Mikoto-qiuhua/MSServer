package org.qiuhua.server.arcartx.core.effect.data;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.ArrayList;

public class WorldTextureBuilder {

    /**
     * 纹理路径或标识符
     * 例如：图片文件路径、材质名称等
     */
    @SerializedName("texture")
    @Getter
    private String texture = "";

    /**
     * 纹理宽度
     */
    @SerializedName("width")
    @Getter
    private double width = 100.0;

    /**
     * 纹理高度
     */
    @SerializedName("height")
    @Getter
    private double height = 100.0;

    /**
     * 是否面向玩家
     */
    @SerializedName("facing")
    @Getter
    private boolean facing;

    /**
     * 是否发光
     */
    @SerializedName("glowing")
    @Getter
    private boolean glowing;

    /**
     * 生命周期（毫秒）
     */
    @SerializedName("lifeTime")
    @Getter
    private int lifeTime = 1000;

    /**
     * 动画列表
     * 存储纹理的所有动画效果
     */
    @SerializedName("animation")
    @Getter
    private ArrayList<WorldTextureAnimation> animation = new ArrayList<>();


    /**
     * 设置纹理属性
     *
     * @param texture 纹理路径/标识符
     * @param facing 是否面向玩家
     * @param glowing 是否发光
     * @return
     */
    public WorldTextureBuilder setTexture(String texture, boolean facing, boolean glowing) {
        this.texture = texture;
        this.facing = facing;
        this.glowing = glowing;
        return this;
    }

    /**
     * 设置纹理尺寸
     *
     * @param width 宽度
     * @param height 高度
     * @return
     */
    public WorldTextureBuilder setSize(double width, double height) {
        this.width = width;
        this.height = height;
        return this;
    }

    /**
     * 设置纹理生命周期
     *
     * @param lifeTime 生命周期（毫秒）
     * @return
     */
    public WorldTextureBuilder setLifeTime(int lifeTime) {
        this.lifeTime = lifeTime;
        return this;
    }

    /**
     * 添加X轴偏移动画
     * 控制纹理在X轴方向上的移动
     *
     * @param delay 动画延迟时间（毫秒）
     * @param from 起始偏移值
     * @param to 结束偏移值
     * @param duration 动画持续时间（毫秒）
     * @param loop 是否循环播放
     * @return
     */
    public WorldTextureBuilder addOffsetXAnimation(int delay, double from, double to, int duration, boolean loop) {
        this.animation.add(new WorldTextureAnimation("x", delay, from, to, duration, loop));
        return this;
    }

    /**
     * 添加Y轴偏移动画
     * 控制纹理在Y轴方向上的移动
     *
     * @param delay 动画延迟时间（毫秒）
     * @param from 起始偏移值
     * @param to 结束偏移值
     * @param duration 动画持续时间（毫秒）
     * @param loop 是否循环播放
     * @return
     */
    public WorldTextureBuilder addOffsetYAnimation(int delay, double from, double to, int duration, boolean loop) {
        this.animation.add(new WorldTextureAnimation("y", delay, from, to, duration, loop));
        return this;
    }

    /**
     * 添加Z轴偏移动画
     * 控制纹理在Z轴方向上的移动
     *
     * @param delay 动画延迟时间（毫秒）
     * @param from 起始偏移值
     * @param to 结束偏移值
     * @param duration 动画持续时间（毫秒）
     * @param loop 是否循环播放
     * @return
     */
    public WorldTextureBuilder addOffsetZAnimation(int delay, double from, double to, int duration, boolean loop) {
        this.animation.add(new WorldTextureAnimation("z", delay, from, to, duration, loop));
        return this;
    }

    /**
     * 添加缩放动画
     * 控制纹理的大小变化
     *
     * @param delay 动画延迟时间（毫秒）
     * @param from 起始缩放值
     * @param to 结束缩放值
     * @param duration 动画持续时间（毫秒）
     * @param loop 是否循环播放
     * @return
     */
    public WorldTextureBuilder addScaleAnimation(int delay, double from, double to, int duration, boolean loop) {
        this.animation.add(new WorldTextureAnimation("scale", delay, from, to, duration, loop));
        return this;
    }

    /**
     * 添加X轴旋转动画
     * 控制纹理绕X轴的旋转
     *
     * @param delay 动画延迟时间（毫秒）
     * @param from 起始角度
     * @param to 结束角度
     * @param duration 动画持续时间（毫秒）
     * @param loop 是否循环播放
     * @return
     */
    public WorldTextureBuilder addRotationXAnimation(int delay, double from, double to, int duration, boolean loop) {
        this.animation.add(new WorldTextureAnimation("rotationX", delay, from, to, duration, loop));
        return this;
    }

    /**
     * 添加Y轴旋转动画
     * 控制纹理绕Y轴的旋转
     *
     * @param delay 动画延迟时间（毫秒）
     * @param from 起始角度
     * @param to 结束角度
     * @param duration 动画持续时间（毫秒）
     * @param loop 是否循环播放
     * @return
     */
    public WorldTextureBuilder addRotationYAnimation(int delay, double from, double to, int duration, boolean loop) {
        this.animation.add(new WorldTextureAnimation("rotationY", delay, from, to, duration, loop));
        return this;
    }

    /**
     * 添加Z轴旋转动画
     * 控制纹理绕Z轴的旋转
     *
     * @param delay 动画延迟时间（毫秒）
     * @param from 起始角度
     * @param to 结束角度
     * @param duration 动画持续时间（毫秒）
     * @param loop 是否循环播放
     * @return 当前构建器实例（支持链式调用）
     */
    public WorldTextureBuilder addRotationZAnimation(int delay, double from, double to, int duration, boolean loop) {
        this.animation.add(new WorldTextureAnimation("rotationZ", delay, from, to, duration, loop));
        return this;
    }

}
