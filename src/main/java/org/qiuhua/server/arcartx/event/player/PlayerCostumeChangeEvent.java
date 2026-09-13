package org.qiuhua.server.arcartx.event.player;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.arcartx.core.entity.data.CostumeSlot;
import org.qiuhua.server.module.player.RPGPlayer;

public class PlayerCostumeChangeEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final Type type;
    @Getter
    private final CostumeSlot slot;
    @Getter
    private final String modelID;
    @Getter
    private final boolean hide;

    /**
     * 构造事件
     *
     * @param rpgPlayer  玩家
     * @param type    操作类型（穿戴套装、穿戴部位、移除部位、清除全部）
     * @param slot    操作部位（仅当 type 为 EQUIP_SLOT 或 REMOVE_SLOT 时有效）
     * @param modelID 模型 ID（仅当 type 为 EQUIP_SUIT 或 EQUIP_SLOT 时有效）
     * @param hide    是否隐藏原模型（仅当 type 为 EQUIP_SUIT 或 EQUIP_SLOT 时有效）
     */
    public PlayerCostumeChangeEvent(RPGPlayer rpgPlayer, Type type, CostumeSlot slot, String modelID, boolean hide) {
        this.player = rpgPlayer;
        this.type = type;
        this.slot = slot;
        this.modelID = modelID;
        this.hide = hide;
    }

    /**
     * 装扮操作类型
     */
    public enum Type {
        /** 穿戴整套套装（替换所有部位） */
        EQUIP_SUIT,
        /** 穿戴单个部位 */
        EQUIP_SLOT,
        /** 移除单个部位 */
        REMOVE_SLOT,
        /** 清除所有装扮（恢复默认） */
        CLEAR
    }

}
