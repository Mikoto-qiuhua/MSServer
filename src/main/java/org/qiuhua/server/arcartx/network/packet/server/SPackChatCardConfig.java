package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import org.qiuhua.server.arcartx.core.config.card.ChatCard;


public class SPackChatCardConfig implements ServerPacket {

    @SerializedName(value="remove")
    private final boolean remove;

    @SerializedName(value="id")
    private final String id;

    @SerializedName(value="ChatCard")
    private final ChatCard chatCard;

    public SPackChatCardConfig(boolean remove, String id, ChatCard chatCard) {
        this.remove = remove;
        this.id = id;
        this.chatCard = chatCard;
    }

    public static class update extends SPackChatCardConfig{
        public update(ChatCard chatCard) {
            super(false, chatCard.getId(), chatCard);
        }
    }

    public static class remove extends SPackChatCardConfig{
        public remove(String id) {
            super(true, id, null);
        }
    }

}
