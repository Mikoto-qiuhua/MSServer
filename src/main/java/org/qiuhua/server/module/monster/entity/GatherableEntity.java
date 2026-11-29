package org.qiuhua.server.module.monster.entity;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.combat.CombatData;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.monster.event.GatherableDepletedEvent;
import org.qiuhua.server.module.monster.settings.GatherableEntitySettings;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.awt.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class GatherableEntity extends AbstractMonsterEntity<GatherableEntitySettings>{


    public GatherableEntity(String monsterId, MonsterConfig monsterConfig) {
        this(UUID.randomUUID(), monsterId, monsterConfig);
    }

    public GatherableEntity(UUID uuid, String monsterId, MonsterConfig monsterConfig) {
        super(GatherableEntitySettings.class, EntityType.MANNEQUIN, uuid, monsterId, monsterConfig);
        //关闭实体碰撞
        collidesWithEntities = false;

        //监听自己的受伤事件
        //这里要将结果重新处理一下
        eventNode().addListener(CombatDamageCalculateEvent.End.class, event -> {
            if (event.isCancelled()) {
                return;
            }
            GatherableEntitySettings settings = getSettings();
            float multiplier = settings.getProgress_multiplier();
            float min = settings.getMin_damage();
            float max = settings.getMax_damage();
            float result = Math.min(max, Math.max(min, event.getDamage() * multiplier));
            event.setDamage(result);
            //采集物不能显示伤害值
            event.getCombatData().setDamageDisplay("");
        });
    }




    @Override
    public @NotNull CompletableFuture<Void> setInstance(@NotNull Instance instance, @NotNull Pos spawnPosition) {
        if(settings.isRotary_lock()){
            spawnPosition = snapYawToCardinal(spawnPosition);
        }
        Pos blockCenterPos = new Pos(spawnPosition.blockX() + 0.5, spawnPosition.blockY(), spawnPosition.blockZ() + 0.5, spawnPosition.yaw(), spawnPosition.pitch());
        return super.setInstance(instance, blockCenterPos);
    }


    /**
     * 重写造成伤害，只有符合来源的伤害才会被触发
     * @param damage 伤害数据
     * @return
     */
    @Override
    public boolean damage(Damage damage){
        List<String> source_types = settings.getSource_types();
        if(damage instanceof CombatData combatData){
            if(source_types == null || source_types.isEmpty() || source_types.contains(combatData.getCombatConfigData().getCombatId())){
                return super.damage(damage);
            }
        }
        return true;
    }



    /**
     * 将坐标朝向吸附到最近的四个主方向。
     *
     * @param pos 原始坐标
     * @return 吸附后的坐标
     */
    private static Pos snapYawToCardinal(Pos pos) {
        float yaw = pos.yaw();
        if (yaw > -45 && yaw <= 45) return pos.withYaw(0);
        if (yaw > 45 && yaw <= 135) return pos.withYaw(90);
        if (yaw > 135 || yaw <= -135) return pos.withYaw(180);
        return pos.withYaw(-90);
    }


    @Override
    public void deathEvent(){
        if(lastDamage.getSource() instanceof RPGPlayer rpgPlayer){
            GatherableDepletedEvent gatherableDepletedEvent = new GatherableDepletedEvent(this, instance, rpgPlayer);
            MinecraftServer.getGlobalEventHandler().call(gatherableDepletedEvent);
        }
    }
}
