package org.qiuhua.server.arcartx.core.config.animation;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

/**
 * 客户端锁定
 */
public class ClientLock {

    @SerializedName(value="input")
    @Getter
    private List<String> input = new ArrayList<>();

    @SerializedName(value="action")
    @Getter
    private List<String> action = new ArrayList<>();


    public ClientLock(List<String> input, List<String> action){
        this.input = input;
        this.action = action;
    }

    public ClientLock(){

    }


}
