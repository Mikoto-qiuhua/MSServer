package org.qiuhua.server.arcartx.event.client;

import lombok.Getter;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.module.player.RPGPlayer;

public class ClientMenuCloseEvent implements PlayerEvent {


    @Getter
    private final RPGPlayer player;


    @Getter
    private final ArcartXUI menu;

    public ClientMenuCloseEvent(RPGPlayer rpgPlayer, ArcartXUI menu){
        this.menu = menu;
        this.player = rpgPlayer;
    }


}
