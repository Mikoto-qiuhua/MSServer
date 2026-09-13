package org.qiuhua.server.module.combat;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.combat.config.CombatConfigData;
import org.qiuhua.server.module.combat.config.CombatFileConfig;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.HashMap;
import java.util.Map;

public class CombatManager {


    public static final Map<String, CombatConfigData> combatConfigDataMap = new HashMap<>();


    public static void init(){
        ConfigManager.loadConfig("combat", "combats", new CombatFileConfig());
    }


    @Nullable
    public static CombatConfigData getCombatConfigData(String combatId){
        CombatConfigData combatConfigData = combatConfigDataMap.get(combatId);
        if(combatConfigData == null){
            MSLogger.warn("不存在的战斗机制组 {}", combatId);
        }
        return combatConfigData;
    }




}
