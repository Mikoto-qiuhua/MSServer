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
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.base.skill.trigger.ITriggerSkill;
import org.qiuhua.server.module.skill.trigger.TriggerSkillData;
import org.qiuhua.server.module.attribute.AttributeCompileGroup;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.combat.CombatData;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.monster.ai.AIFactory;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.monster.settings.IMonsterSettings;
import org.qiuhua.server.module.skill.trigger.TriggerType;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.script.evalex.EvalExContext;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractMonsterEntity<T extends IMonsterSettings> extends AbstractAiEntity implements IMeta, ITriggerSkill, IBuffEffect {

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
        monsterConfig.getTriggerSkillConfigList().forEach(triggerSkillConfig -> {
            TriggerType triggerType = triggerSkillConfig.getTriggerType();
            TriggerSkillData skillData = new TriggerSkillData(this, triggerSkillConfig);

            switch (triggerType) {
                case ON_DAMAGE -> ON_DAMAGETrigger.add(skillData);
                case ON_DEATH -> ON_DEATHTrigger.add(skillData);
                case ON_KILL -> ON_KILLTrigger.add(skillData);
                case ON_SPAWN -> ON_SPAWNTrigger.add(skillData);
                case ON_TICK -> ON_TICKTrigger.add(skillData);
            }
        });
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
        String displayName = monsterConfig.getDisplayName().replaceAll("<level>", String.valueOf(level));
        setDisplayName(displayName);
        // 在生成之前完成属性的初始化
        EvalExContext evalExContext = new EvalExContext().addMonster(this).addInstance(instance);
        AttributeCompileGroup attributeCompileGroup = AttributeManager.getStringAttributeGroup(monsterConfig.getAttributes(), evalExContext);
        addAttribute(attributeCompileGroup, "base_attribute_monster");
        updateAttribute();
        // 更新属性后要更新最大生命值
        heal();
        return super.setInstance(instance, spawnPosition).thenRun(() -> {
            if (axBaseModelData != null) {
                arcartXEntity.setModel(axBaseModelData.getId(), axBaseModelData.getScale());
                if (axBaseModelData.getDisplayBoxWidth() != 0 || axBaseModelData.getDisplayBoxHeight() != 0) {
                    arcartXEntity.setSize(axBaseModelData.getDisplayBoxWidth(), axBaseModelData.getDisplayBoxHeight());
                }
            }
        });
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

    @Override
    public void kill() {
        super.kill();
    }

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


    /**
     * 受伤触发
     */
    @Getter
    private final List<TriggerSkillData> ON_DAMAGETrigger = new ArrayList<>();

    /**
     * 死亡触发
     */
    @Getter
    private final List<TriggerSkillData> ON_DEATHTrigger = new ArrayList<>();

    /**
     * 击杀实体触发
     */
    @Getter
    private final List<TriggerSkillData> ON_KILLTrigger = new ArrayList<>();

    /**
     * 实体生成时触发
     */
    @Getter
    private final List<TriggerSkillData> ON_SPAWNTrigger = new ArrayList<>();

    /**
     * 每tick触发
     */
    @Getter
    private final List<TriggerSkillData> ON_TICKTrigger = new ArrayList<>();

    /**
     * 生命值降低时触发
     */
    @Getter
    private final List<TriggerSkillData> ON_LOW_HEALTHTrigger = new ArrayList<>();

}
