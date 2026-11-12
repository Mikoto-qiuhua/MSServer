package org.qiuhua.server.module.login.config;

import org.qiuhua.server.base.config.AbstractMessageConfig;

public class LoginMessageConfig extends AbstractMessageConfig {

    public static LoginMessageConfig instance;

    public LoginMessageConfig() {
        super("login");
        instance = this;
    }

}
