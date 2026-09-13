package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackScreenCommand implements ServerPacket{

    @SerializedName(value="cmd")
    private final String cmd;

    @SerializedName(value="id")
    private final String id;

    @SerializedName(value="code")
    private final String code;


    /**
     * 主构造函数
     * @param cmd 命令类型
     * @param id UI标识符
     * @param code 要执行的代码
     */
    public SPackScreenCommand(String cmd, String id, String code) {
        this.cmd = cmd;
        this.id = id;
        this.code = code;
    }

}
