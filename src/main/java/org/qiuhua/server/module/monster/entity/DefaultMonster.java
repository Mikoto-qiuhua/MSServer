package org.qiuhua.server.module.monster.entity;

import net.minestom.server.entity.EntityType;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.monster.settings.DefaultSettings;

import java.util.UUID;

public class DefaultMonster extends AbstractMonsterEntity<DefaultSettings> {

    public DefaultMonster(String monsterId, MonsterConfig monsterConfig) {
        this(UUID.randomUUID(), monsterId, monsterConfig);
    }

    public DefaultMonster(UUID uuid, String monsterId, MonsterConfig monsterConfig) {
        super(DefaultSettings.class, EntityType.MANNEQUIN, uuid, monsterId, monsterConfig);
    }


}
