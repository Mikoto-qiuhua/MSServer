package org.qiuhua.server.arcartx.util.collections;

import net.minestom.server.entity.Player;
import org.qiuhua.server.module.player.RPGPlayer;

public interface KeyCallBack {

    void onPress(RPGPlayer rpgPlayer);

    void onRelease(RPGPlayer rpgPlayer);

}
