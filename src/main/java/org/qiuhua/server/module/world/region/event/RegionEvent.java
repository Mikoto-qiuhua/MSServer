package org.qiuhua.server.module.world.region.event;

import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.trait.InstanceEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.region.RegionTrigger;

/**
 * 玩家跨越当前世界实例中区域边界后的通知事件。
 */
public abstract class RegionEvent implements PlayerEvent, InstanceEvent {

    /**
     * 触发区域边界变化的玩家。
     */
    @Getter
    private final RPGPlayer player;

    /**
     * 发生区域边界变化的世界实例。
     */
    @Getter
    private final AbstractWorldInstance instance;

    /**
     * 被进入或离开的运行时区域触发器。
     */
    @Getter
    private final RegionTrigger regionTrigger;

    /**
     * 被进入或离开的稳定区域 ID。
     */
    @Getter
    private final String regionId;

    /**
     * 触发事件时玩家所在的位置快照。
     */
    @Getter
    private final Pos position;

    /**
     * 创建区域边界变化事件。
     *
     * @param player 触发区域边界变化的玩家
     * @param instance 当前世界实例
     * @param regionTrigger 触发的运行时区域触发器
     * @param position 触发事件时的位置快照
     */
    protected RegionEvent(RPGPlayer player, AbstractWorldInstance instance, RegionTrigger regionTrigger, Pos position) {
        this.player = player;
        this.instance = instance;
        this.regionTrigger = regionTrigger;
        this.regionId = regionTrigger.getRegionId();
        this.position = position;
    }

    /**
     * 玩家从区域外进入区域时发布的通知事件。
     */
    public static final class Enter extends RegionEvent {

        /**
         * 创建玩家进入区域事件。
         *
         * @param player 进入区域的玩家
         * @param instance 当前世界实例
         * @param regionTrigger 被进入的区域触发器
         * @param position 玩家进入后的位置快照
         */
        public Enter(RPGPlayer player, AbstractWorldInstance instance, RegionTrigger regionTrigger, Pos position) {
            super(player, instance, regionTrigger, position);
        }
    }

    /**
     * 玩家从区域内离开区域时发布的通知事件。
     */
    public static final class Leave extends RegionEvent {

        /**
         * 创建玩家离开区域事件。
         *
         * @param player 离开区域的玩家
         * @param instance 当前世界实例
         * @param regionTrigger 被离开的区域触发器
         * @param position 玩家离开后的位置快照
         */
        public Leave(RPGPlayer player, AbstractWorldInstance instance, RegionTrigger regionTrigger, Pos position) {
            super(player, instance, regionTrigger, position);
        }
    }
}
