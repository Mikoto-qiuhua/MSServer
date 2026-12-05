package org.qiuhua.server.arcartx.event.player;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.arcartx.core.playerhost.PlayerAppearance;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 玩家完整外观提交前触发。取消后所有字段保持不变。
 */
public class PlayerAppearanceChangeEvent implements PlayerEvent, CancellableEvent {

    /**
     * 外观即将变化的玩家
     */
    @Getter
    private final RPGPlayer player;

    /**
     * 提交前的外观快照
     */
    @Getter
    private final PlayerAppearance previous;

    /**
     * 即将提交的外观快照
     */
    @Getter
    private final PlayerAppearance next;

    /**
     * 是否取消本次外观提交
     */
    @Setter
    private boolean cancelled = false;

    /**
     * 创建玩家外观变更事件。
     *
     * @param player   外观即将变化的玩家
     * @param previous 旧外观
     * @param next     新外观
     */
    public PlayerAppearanceChangeEvent(RPGPlayer player, PlayerAppearance previous, PlayerAppearance next) {
        this.player = player;
        this.previous = previous;
        this.next = next;
    }

    /**
     * 判断事件是否已被取消。
     *
     * @return true 表示本次外观提交会被跳过
     */
    @Override
    public boolean isCancelled() {
        return cancelled;
    }
}
