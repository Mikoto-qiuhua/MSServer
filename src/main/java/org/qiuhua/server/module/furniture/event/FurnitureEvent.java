package org.qiuhua.server.module.furniture.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.InstanceEvent;
import net.minestom.server.event.trait.PlayerEvent;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.module.furniture.FurnitureComponent;
import org.qiuhua.server.module.furniture.entity.FurnitureModelEntity;
import org.qiuhua.server.module.player.RPGPlayer;

public class FurnitureEvent implements PlayerEvent, InstanceEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final Instance instance;

    @Getter
    private final Pos pos;


    private FurnitureEvent(RPGPlayer rpgPlayer, Instance instance, Pos pos){
        this.player = rpgPlayer;
        this.instance = instance;
        this.pos = pos;
    }


    public static class Place extends FurnitureEvent{

        @Getter @Setter
        private FurnitureComponent furniture;

        public Place(RPGPlayer rpgPlayer, FurnitureComponent furniture, Instance instance, Pos pos){
            super(rpgPlayer, instance, pos);
            this.furniture = furniture;
        }
    }

    public static class Break extends FurnitureEvent{

        @Getter
        private final FurnitureModelEntity furnitureModelEntity;

        public Break(RPGPlayer rpgPlayer, FurnitureModelEntity furnitureModelEntity, Instance instance, Pos pos){
            super(rpgPlayer, instance, pos);
            this.furnitureModelEntity = furnitureModelEntity;
        }
    }


    public static class Interact extends FurnitureEvent{
        @Getter
        private final FurnitureModelEntity furnitureModelEntity;

        public Interact(RPGPlayer rpgPlayer, FurnitureModelEntity furnitureModelEntity, Instance instance, Pos pos){
            super(rpgPlayer, instance, pos);
            this.furnitureModelEntity = furnitureModelEntity;
        }
    }

    public static class Hit extends FurnitureEvent{
        @Getter
        private final FurnitureModelEntity furnitureModelEntity;

        public Hit(RPGPlayer rpgPlayer, FurnitureModelEntity furnitureModelEntity, Instance instance, Pos pos){
            super(rpgPlayer, instance, pos);
            this.furnitureModelEntity = furnitureModelEntity;
        }
    }








}
