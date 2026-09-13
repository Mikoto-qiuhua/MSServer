package org.qiuhua.server.module.database.event;

import lombok.Getter;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 玩家全部模块数据保存完成事件，在数据库框架保存完所有模块数据后触发。
 */
public class DataSaveCompleteEvent implements PlayerEvent {

    @Getter
    private final RPGPlayer player;

    public DataSaveCompleteEvent(RPGPlayer player) {
        this.player = player;
    }
}