package org.qiuhua.server.module.login.event;

import lombok.Getter;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class RegisterSuccessfulEvent implements PlayerEvent {

    @Getter
    private final RPGPlayer player;

    /**
     * 注册成功事件
     * @param rpgPlayer
     */
    public RegisterSuccessfulEvent(RPGPlayer rpgPlayer){
        this.player = rpgPlayer;
    }
}
