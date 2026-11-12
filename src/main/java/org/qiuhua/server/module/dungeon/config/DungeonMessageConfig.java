package org.qiuhua.server.module.dungeon.config;

import org.qiuhua.server.base.config.AbstractMessageConfig;

public class DungeonMessageConfig extends AbstractMessageConfig {

    public static DungeonMessageConfig instance;

    public DungeonMessageConfig() {
        super("dungeon");
        instance = this;
    }

}
