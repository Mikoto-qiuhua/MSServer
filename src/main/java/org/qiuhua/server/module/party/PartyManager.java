package org.qiuhua.server.module.party;

import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.party.command.PartyCommand;
import org.qiuhua.server.module.party.config.PartyConfig;
import org.qiuhua.server.module.party.ui.PartyMainHUD;
import org.qiuhua.server.module.party.listener.PartyListener;

public class PartyManager {

    public static void init() {
        ConfigManager.loadConfig("party", "message", new PartyMessageConfig());
        ConfigManager.loadConfig("party", "config", new PartyConfig());
        ConfigManager.loadConfig("party", "main_hud", new PartyMainHUD());
        new PartyCommand();
        new PartyListener();
    }
}
