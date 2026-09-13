package org.qiuhua.server.module.combat.config;

import lombok.Getter;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

public class CombatConfigData {


    @Getter
    private final String combatId;

    @Getter
    private final String script;

    @Getter
    private final String damageDisplay;

    public CombatConfigData(String combatId, ConfigurationSection config){
        this.combatId = combatId;
        this.script = config.getString("script", "");
        this.damageDisplay = config.getString("damageDisplay", "");
        JavaScript.precompile(script);
    }
}
