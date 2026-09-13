package org.qiuhua.server.module.login.event;

import lombok.Getter;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class LoginSuccessfulEvent implements PlayerEvent {

    @Getter
    private final RPGPlayer player;


    /**
     * 登入成功事件
     * @param rpgPlayer
     */
    public LoginSuccessfulEvent(RPGPlayer rpgPlayer){
        this.player = rpgPlayer;
    }



}
