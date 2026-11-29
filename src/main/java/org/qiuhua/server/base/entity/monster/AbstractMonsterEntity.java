package org.qiuhua.server.base.entity.monster;

import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.play.DamageEventPacket;
import net.minestom.server.network.packet.server.play.SoundEffectPacket;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.arcartx.util.AxBaseModelData;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.base.loot.LootTable;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.base.trigger.ITriggerProfile;
import org.qiuhua.server.base.trigger.TriggerProfile;
import org.qiuhua.server.base.trigger.TriggerRegistry;
import org.qiuhua.server.module.combat.event.RestoreHealthCalculateEvent;
import org.qiuhua.server.module.monster.event.MonsterDeathEvent;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.trigger.TriggerSkillData;
import org.qiuhua.server.module.attribute.AttributeCompileGroup;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.combat.CombatData;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.monster.ai.AIFactory;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.monster.settings.IMonsterSettings;
import org.qiuhua.server.module.skill.config.TriggerSkillConfig;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractMonsterEntity<T extends IMonsterSettings> extends AbstractAiEntity implements IMeta, IBuffEffect, ITriggerProfile {

    /**
     * 怪物ID
     */
    @Getter
    protected final String monsterId;

    /**
     * 怪物的原始配置
     */
    @Getter
    protected final MonsterConfig monsterConfig;

    /**
     * ax的模型数据
     */
    @Getter @Setter @Nullable
    protected AxBaseModelData axBaseModelData;

    /**
     * 等级
     */
    @Getter @Setter
    protected int level;

    /**
     * 受击间隔
     */
    @Getter @Setter
    protected int hitInterval;

    /**
     * 是否播放受伤动画
     */
    @Getter @Setter
    protected boolean playDamageAnimation;

    /**
     * 是否播放受伤音效
     */
    @Getter @Setter
    protected boolean playDamageSound;

    /**
     * 怪的独有配置
     */
    @Getter
    protected final T settings;



    public AbstractMonsterEntity(Class<T> settingsCls, EntityType entityType, UUID uuid, String monsterId, MonsterConfig monsterConfig) {
        super(entityType, uuid);
        this.monsterConfig = monsterConfig;
        this.monsterId = monsterId;
        this.followRange = monsterConfig.getFollowRange();
        try {
            IMonsterSettings rawSettings = monsterConfig.getSettings();
            if (settingsCls.isInstance(rawSettings)) {
                IMonsterSettings cloned = rawSettings.clone();
                this.settings = settingsCls.cast(cloned);
            } else {
                this.settings = settingsCls.getDeclaredConstructor().newInstance();
            }
        } catch (Exception e) {
            throw new RuntimeException("怪物 " + monsterId + " 的 settings 初始化失败", e);
        }
        if (monsterConfig.getAxBaseModelData() == null) {
            axBaseModelData = null;
        } else {
            axBaseModelData = monsterConfig.getAxBaseModelData().clone();
        }
        level = monsterConfig.getLevel();
        hitInterval = monsterConfig.getHitInterval();
        playDamageAnimation = monsterConfig.isPlayDamageAnimation();
        playDamageSound = monsterConfig.isPlayDamageSound();
        setBoundingBox(monsterConfig.getBoundingBox());
        monsterConfig.getAiGroupConfigList().forEach(aiGroupConfig -> {
            addAIGroup(AIFactory.getEntityAIGroup(this, aiGroupConfig));
        });

        // 处理触发器技能
        List<TriggerSkillConfig> triggerSkillConfigs = monsterConfig.getTriggerSkillConfigList();
        for (int index = 0; index < triggerSkillConfigs.size(); index++) {
            TriggerSkillData skillData = new TriggerSkillData(this, triggerSkillConfigs.get(index), index);
            TriggerRegistry.TriggerTemplate<?> triggerTemplate = skillData.getTriggerTemplate();
            if (triggerTemplate != null) {
                triggerProfile.register(triggerTemplate);
            }
        }
    }

    public AbstractMonsterEntity(Class<T> settingsCls, EntityType entityType, String monsterId, MonsterConfig monsterConfig) {
        this(settingsCls, entityType, UUID.randomUUID(), monsterId, monsterConfig);
    }



    /**
     * 初始化怪物基础属性后挂载实体，并在主体挂载成功后应用模型数据。
     *
     * @param instance 目标世界实例
     * @param spawnPosition 怪物生成位置
     * @return 怪物主体和模型初始化完成后的异步结果
     */
    @Override
    public @NotNull CompletableFuture<Void> setInstance(@NotNull Instance instance, @NotNull Pos spawnPosition) {
        // 设置名称
        String displayName = PlaceholderManager.parse(this, this, Map.of(), monsterConfig.getDisplayName());
        setDisplayName(displayName);
        // 在生成之前完成属性的初始化
        Map<String, Object> variables = Map.of("dungeon", instance);
        AttributeCompileGroup attributeCompileGroup = AttributeManager.getStringAttributeGroup(monsterConfig.getAttributes(), this, variables);
        addAttribute(attributeCompileGroup, "基础属性");
        updateAttribute();
        // 更新属性后要更新最大生命值
        heal();
        if (axBaseModelData != null) {
            arcartXEntity.setModel(axBaseModelData.getId());
            arcartXEntity.setScale(axBaseModelData.getScale());
            if (axBaseModelData.getDisplayBoxWidth() > 0 && axBaseModelData.getDisplayBoxHeight() > 0) {
                arcartXEntity.setSize(axBaseModelData.getDisplayBoxWidth(), axBaseModelData.getDisplayBoxHeight());
            }
        }
        return super.setInstance(instance, spawnPosition);
    }


    /**
     * 重写伤害机制
     *
     * @param damage 伤害数据
     * @return 是否成功造成伤害
     */
    @Override
    public boolean damage(Damage damage) {
        if (damage instanceof CombatData combatData) {
            long nowTime = TimeUtils.systemTimestamp();
            if ((nowTime - lastTimeHit) < hitInterval) return false;

            if (this.isDead()) {
                return false;
            }
            CombatDamageCalculateEvent.Start combatDamageCalculateEventStart = new CombatDamageCalculateEvent.Start(this, combatData);
            MinecraftServer.getGlobalEventHandler().call(combatDamageCalculateEventStart);
            if (combatDamageCalculateEventStart.isCancelled()) return false;

            this.lastDamage = combatDamageCalculateEventStart.getCombatData();

            // 获取计算的结果
            float result = combatData.calculateDamage();
            if (result <= 0) return false;

            CombatDamageCalculateEvent.End combatDamageCalculateEventEnd = new CombatDamageCalculateEvent.End(this, combatData, result);
            MinecraftServer.getGlobalEventHandler().call(combatDamageCalculateEventEnd);
            if (combatDamageCalculateEventEnd.isCancelled()) return false;
            result = combatDamageCalculateEventEnd.getDamage();

            // 向可见玩家发送受伤包
            if (playDamageAnimation) {
                this.sendPacketToViewersAndSelf(new DamageEventPacket(this.getEntityId(), damage.getTypeId(), damage.getAttacker() == null ? 0 : damage.getAttacker().getEntityId() + 1, damage.getSource() == null ? 0 : damage.getSource().getEntityId() + 1, damage.getSourcePosition()));
            }
            // 向可见玩家发送受伤音效包
            if (playDamageSound) {
                SoundEvent sound = damage.getSound(this);
                if (sound != null) {
                    this.sendPacketToViewersAndSelf(new SoundEffectPacket(sound, Sound.Source.HOSTILE, this.getPosition(), 1.0F, 1.0F, 0L));
                }
            }
            // 扣血
            this.setHealth(this.getHealth() - result);
            // 发送ax的全息消息
            combatData.spawnHDMessage();
            lastTimeHit = nowTime;
            return true;
        }
        return false;
    }

    /**
     * 使用战斗数据的计算进行恢复生命值
     * 事件
     * @param combatData
     */
    public void restoreHealth(CombatData combatData){
        RestoreHealthCalculateEvent.Start restoreHealthCalculateStartEvent = new RestoreHealthCalculateEvent.Start(this, combatData);
        MinecraftServer.getGlobalEventHandler().call(restoreHealthCalculateStartEvent);
        if(restoreHealthCalculateStartEvent.isCancelled()) return;
        //获取计算的结果
        float result = combatData.calculateDamage();
        if(result <= 0) return;
        RestoreHealthCalculateEvent.End restoreHealthCalculateEndEvent = new RestoreHealthCalculateEvent.End(this, combatData, result);
        MinecraftServer.getGlobalEventHandler().call(restoreHealthCalculateEndEvent);
        if(restoreHealthCalculateEndEvent.isCancelled()) return;
        result = restoreHealthCalculateEndEvent.getDamage();
        setHealth(this.getHealth() +  result);
        //发送ax的全息消息
        combatData.spawnHDMessage();
    }


    /**
     * 实体死亡之前 触发战利品生成
     */
    @Override
    public void kill() {
        LootTable lootTable = monsterConfig.getLootTable();
        if(lootTable != null && getLastDamageSource() instanceof CombatData combatData && combatData.getAttacker() instanceof RPGPlayer rpgPlayer) {
            // 死亡怪物作为 caster，每位领取奖励的玩家作为 target。
            lootTable.distribute(rpgPlayer, getPosition(), Map.of("caster", this));
        }
        deathEvent();
        super.kill();
    }


    /**
     * 实体死亡事件
     */
    public void deathEvent(){
        MonsterDeathEvent monsterDeathEvent = new MonsterDeathEvent(this, instance, lastDamage.getAttacker());
        MinecraftServer.getGlobalEventHandler().call(monsterDeathEvent);
    };

    @Override
    public void update(long time){
        super.update(time);
        tickBuffEffects();
    }



    private final Map<String, Object> meta = new HashMap<>();

    /**
     * 获取原始数据存储的 Map。
     * <p>
     * 该 Map 中的值必须符合接口注释中定义的类型规则（基础类型、嵌套 Map、嵌套 List）。
     * 实现类应尽量返回不可修改的视图，以保证数据不被意外改变。
     * </p>
     *
     * @return 存储键值对的 Map
     */
    @Override
    public Map<String, Object> getMeta() {
        return meta;
    }



    private final TriggerProfile triggerProfile = new TriggerProfile();

    /**
     * 获取实体持有的触发器档案。
     *
     * @return 实体触发器档案
     */
    @Override
    public TriggerProfile getTriggerProfile() {
        return triggerProfile;
    }

}
