package org.qiuhua.server.module.login.data;


import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;

public class LoginData {

    /**
     * 首次登入时间
     */
    @Getter @Setter @Nullable
    private Long firstLogin = null;

    /**
     * 上次登入时间
     */
    @Getter @Setter @Nullable
    private Long lastTimeLogin = null;

    /**
     * 现在登入时间
     */
    @Getter @Setter @Nullable
    private Long nowLogin = null;

    /**
     * 登入时需要的密码
     */
    @Getter @Setter @Nullable
    private String password = null;

    /**
     * 是否登入成功
     */
    @Getter @Setter
    private boolean loginSuccessful = false;

    /**
     * 尝试登入的次数
     */
    @Getter @Setter
    private int attempts = 0;



    public LoginData(){
    }






}
