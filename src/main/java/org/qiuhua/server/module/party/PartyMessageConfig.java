package org.qiuhua.server.module.party;

import org.qiuhua.server.base.config.AbstractMessageConfig;

public class PartyMessageConfig extends AbstractMessageConfig {

    public static PartyMessageConfig instance;

    public PartyMessageConfig() {
        super("party");
        instance = this;
    }

}
