package org.qiuhua.server.module.player.currency;

import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

public class CurrencyDefinition {

    @Getter
    private final String id;


    @Getter
    private final long max;

    @Getter
    private final String icon;

    public CurrencyDefinition(String id, ConfigurationSection config) {
        this.id = id;
        this.max = config.getLong("max", Long.MAX_VALUE);
        this.icon = config.getString("icon", "");
    }

    public CurrencyDefinition(String id, long min, long max, String icon) {
        this.id = id;
        this.max = max;
        this.icon = icon;
    }
}
