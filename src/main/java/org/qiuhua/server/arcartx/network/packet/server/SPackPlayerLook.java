package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;

public class SPackPlayerLook implements ServerPacket {

    @SerializedName(value="yaw")
    private final float target;

    /** 相机平滑跟随强度（每 1/60s 向目标闭合比例 0-1，仅纯自由相机模式生效）；0=玩家转向但相机不跟随。 */
    @SerializedName("strength")
    private final float strength;

    public SPackPlayerLook(float target, float strength) {
        this.target = target;
        this.strength = strength;
    }

}
