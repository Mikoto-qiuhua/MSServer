package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import net.minestom.server.entity.Player;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.UUID;

public class SPackPlayerJump implements ServerPacket {

    @SerializedName(value="player")
    private final UUID player;

    public SPackPlayerJump(RPGPlayer rpgPlayer) {
        UUID uuid = rpgPlayer.getUuid();
        this.player = uuid;
    }

}
