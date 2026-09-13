package org.qiuhua.server.module.monster;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.monster.command.MonsterCommand;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.monster.config.MonsterFileConfig;
import org.qiuhua.server.module.monster.entity.DefaultMonster;
import org.qiuhua.server.module.monster.entity.NPCEntity;
import org.qiuhua.server.module.monster.entity.TrainingDummies;
import org.qiuhua.server.module.monster.listener.NPCListener;
import org.qiuhua.server.module.monster.listener.TrainingDummiesListener;
import org.qiuhua.server.module.monster.settings.DefaultSettings;
import org.qiuhua.server.module.monster.settings.IMonsterSettings;
import org.qiuhua.server.module.monster.settings.NPCEntitySettings;
import org.qiuhua.server.module.monster.settings.TrainingDummySettings;
import org.qiuhua.server.utils.logger.MSLogger;


import java.util.HashMap;
import java.util.Map;

public class MonsterManager {

    /**
     * 全部可用怪物的class
     */
    private static final Map<MonsterType, Class<? extends AbstractMonsterEntity<?>>> monsterClassMap = new HashMap<>();

    static {
        registerMonster(MonsterType.TRAINING_DUMMY, TrainingDummies.class, TrainingDummySettings.class);
        registerMonster(MonsterType.NPC, NPCEntity.class, NPCEntitySettings.class);
        registerMonster(MonsterType.DEFAULT, DefaultMonster.class, DefaultSettings.class);
    }

    public static void init(){
        ConfigManager.loadConfig("monster", "monsters", new MonsterFileConfig());
        new MonsterCommand();
        new TrainingDummiesListener();
        new NPCListener();
    }



    /**
     * 注册一个实体对象
     * @param monsterType
     * @param monsterClass
     */
    public static void registerMonster(MonsterType monsterType, Class<? extends AbstractMonsterEntity<?>> monsterClass, Class<? extends IMonsterSettings> monsterSettingsClass) {
        monsterClassMap.put(monsterType, monsterClass);
        MonsterConfig.registerSettings(monsterType, monsterSettingsClass);
    }

    /**
     * 获取一个怪物对象
     * @param monsterId
     * @return
     */
    @Nullable
    public static AbstractMonsterEntity<?> getMonsterEntity(String monsterId){
        MonsterConfig monsterConfig = MonsterFileConfig.monsterConfigTemplates.get(monsterId);
        if(monsterConfig == null){
            MSLogger.warn("未知的怪物配置 {}", monsterId);
            return null;
        }
        //获取对应的Class对象
        Class<? extends AbstractMonsterEntity<?>> monsterClass = monsterClassMap.get(monsterConfig.getMonsterType());
        if(monsterClass == null){
            MSLogger.warn("未注册的怪物类型 {}", monsterConfig.getMonsterType());
            return null;
        }
        try{
            //使用反射调用构造函数创建实例
            return monsterClass.getDeclaredConstructor(String.class, MonsterConfig.class).newInstance(monsterId, monsterConfig);
        }catch(Exception e){
            MSLogger.error("怪物 {} 生成失败", e, monsterId);
        }
        return null;
    }


}
