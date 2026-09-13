package org.qiuhua.server.module.quest.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class RPGPlayerQuestEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final String questTemplateId;


    private RPGPlayerQuestEvent(RPGPlayer rpgPlayer, String questTemplateId){
        this.player = rpgPlayer;
        this.questTemplateId = questTemplateId;
    }


    /**
     * 接取任务事件
     */
    public static class Accept extends RPGPlayerQuestEvent {
        public Accept(RPGPlayer rpgPlayer, String questTemplateId) {
            super(rpgPlayer, questTemplateId);
        }
    }

    /**
     * 放弃任务事件
     */
    public static class Fail extends RPGPlayerQuestEvent {
        public Fail(RPGPlayer rpgPlayer, String questTemplateId) {
            super(rpgPlayer, questTemplateId);
        }
    }

    public static class Cancelled extends RPGPlayerQuestEvent {
        public Cancelled(RPGPlayer rpgPlayer, String questTemplateId) {
            super(rpgPlayer, questTemplateId);
        }
    }

    /**
     * 重置任务事件
     */
    public static class Restart extends RPGPlayerQuestEvent {
        public Restart(RPGPlayer rpgPlayer, String questTemplateId) {
            super(rpgPlayer, questTemplateId);
        }
    }

    /**
     * 完成任务事件
     */
    public static class Complete extends RPGPlayerQuestEvent {
        public Complete(RPGPlayer rpgPlayer, String questTemplateId) {
            super(rpgPlayer, questTemplateId);
        }
    }


}
