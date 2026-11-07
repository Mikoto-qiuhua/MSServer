package org.qiuhua.server.arcartx.event.player;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.arcartx.core.playerhost.PlayerAppearance;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 玩家完整外观变更事件。
 * 事件取消时，本次外观提交的所有字段都不会生效。
 */
public class PlayerAppearanceChangeEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Getter
    private final PlayerAppearance previous;

    @Getter
    private final PlayerAppearance appearance;

    @Setter
    private boolean cancelled = false;

    public PlayerAppearanceChangeEvent(RPGPlayer player, PlayerAppearance previous, PlayerAppearance appearance) {
        this.player = player;
        this.previous = previous;
        this.appearance = appearance;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }
}
