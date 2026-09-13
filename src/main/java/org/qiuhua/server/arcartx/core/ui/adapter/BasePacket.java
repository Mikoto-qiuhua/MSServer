package org.qiuhua.server.arcartx.core.ui.adapter;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

public class BasePacket {

    @Getter
    private final Map<String, Object> packet = new HashMap<>();

    @Getter
    private final int code;

    @Getter
    private final String handlerName;


    /**
     * 使用带有标识的数据包格式
     * @param code 标识
     * @param handlerName 包名
     * @param message 内容
     */
    public BasePacket(int code, String handlerName, Object message){
        this.packet.put("code", code);
        this.packet.put("message", message);
        this.code = code;
        this.handlerName = handlerName;
    }


    public BasePacket addTipMessage(String message){
        this.packet.put("tip", message);
        return this;
    }


}
