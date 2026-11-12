package org.qiuhua.server.module.player.config;

import org.qiuhua.server.base.config.AbstractMessageConfig;

public class PlayerMessageConfig extends AbstractMessageConfig {

    public static PlayerMessageConfig instance;

    public PlayerMessageConfig() {
        super("player");
        instance = this;
    }

}
