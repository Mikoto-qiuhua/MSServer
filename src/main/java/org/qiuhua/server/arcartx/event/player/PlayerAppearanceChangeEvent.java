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

    @Getter
    private final RPGPlayer player;

    @Getter
    private final PlayerAppearance previous;

    @Getter
    private final PlayerAppearance next;

    @Setter
    private boolean cancelled = false;

    public PlayerAppearanceChangeEvent(RPGPlayer player, PlayerAppearance previous, PlayerAppearance next) {
        this.player = player;
        this.previous = previous;
        this.next = next;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }
}
