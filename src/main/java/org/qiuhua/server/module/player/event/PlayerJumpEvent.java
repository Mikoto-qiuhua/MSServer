package org.qiuhua.server.module.player.event;

import lombok.Getter;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 玩家从地面起跳时触发。
 * 事件在处理对应移动数据包前于玩家所属 tick 线程触发。
 */
@Getter
public class PlayerJumpEvent implements PlayerEvent {

    private final RPGPlayer player;

    /**
     * 创建玩家跳跃事件。
     *
     * @param player 起跳的玩家
     */
    public PlayerJumpEvent(RPGPlayer player){
        this.player = player;
    }
}
