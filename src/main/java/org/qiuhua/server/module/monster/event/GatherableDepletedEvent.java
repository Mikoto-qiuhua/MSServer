package org.qiuhua.server.module.monster.event;

import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.trait.EntityInstanceEvent;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.module.monster.entity.GatherableEntity;
import org.qiuhua.server.module.player.RPGPlayer;

@Getter
public final class GatherableDepletedEvent implements EntityInstanceEvent {

    private final GatherableEntity entity;
    private final Instance instance;
    private final RPGPlayer player;

    /**
     * @param entity 耗尽的采集物
     * @param instance 采集完成时所在的实例
     * @param player 完成此次采集的玩家
     */
    public GatherableDepletedEvent(GatherableEntity entity, Instance instance, RPGPlayer player) {
        this.entity = entity;
        this.instance = instance;
        this.player = player;
    }
}
