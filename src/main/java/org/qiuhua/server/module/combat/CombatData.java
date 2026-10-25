package org.qiuhua.server.module.combat;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.entity.damage.DamageType;
import org.graalvm.polyglot.Value;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.attribute.IAttribute;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.base.skill.projectile.AbstractProjectile;
import org.qiuhua.server.module.combat.config.CombatConfigData;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;
import java.util.HashMap;
import java.util.Map;

public class CombatData extends Damage implements IMeta {


    /**
     * 抛射物实体
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    private AbstractProjectile projectile = null;

    /**
     * 伤害来源
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    private String damageSource = "";


    /**
     * 攻击者的属性缓存
     */
    private final Map<String, Double> attackerAttributeCache = new HashMap<>();

    /**
     * 防御者的属性缓存
     */
    private final Map<String, Double> defenderAttributeCache = new HashMap<>();

    /**
     * 攻击者
     */
    @Getter
    private final Entity attacker;

    /**
     * 防御者
     */
    @Getter
    private final Entity defender;

    /**
     * 战斗机制的配置
     */
    @Getter
    private final CombatConfigData combatConfigData;


    /**
     * 触发此伤害的技能执行对象
     */
    @Getter @Setter
    private SkillExecution skillExecution;

    /**
     * 本次使用的伤害显示
     * 可在计算过程中暴击的情况下进行修改
     */
    @Getter @Setter
    private String damageDisplay;

    /**
     * 战斗数据
     * 在创建后会立即进行一次计算结果
     * @param attacker 攻击者
     * @param defender 防御者
     * @param attackerPosition 攻击的位置
     * @param combatConfigData 战斗数据的配置对象
     */
    public CombatData(@Nullable Entity attacker, @Nullable Entity defender, @Nullable Point attackerPosition, CombatConfigData combatConfigData) {
        super(DamageType.MOB_ATTACK, attacker, defender, attackerPosition, 0);
        this.combatConfigData = combatConfigData;
        this.attacker = attacker;
        this.defender = defender;
        if(attacker instanceof IAttribute attribute){
            attackerAttributeCache.putAll(attribute.getEntityAttributesData().getAttributeMap());
        }
        if(defender instanceof IAttribute attribute){
            defenderAttributeCache.putAll(attribute.getEntityAttributesData().getAttributeMap());
        }
        damageDisplay = combatConfigData.getDamageDisplay();
    }

    /**
     * 战斗数据
     * 使用快照进行创建的数据对象
     * @param combatAttackerSnapshot 攻击者快照
     * @param defender 防御者
     * @param attackerPosition 攻击的位置
     * @param combatConfigData 战斗数据的配置对象
     */
    public CombatData(CombatAttackerSnapshot combatAttackerSnapshot, @Nullable Entity defender, @Nullable Point attackerPosition, CombatConfigData combatConfigData){
        super(DamageType.MOB_ATTACK, combatAttackerSnapshot.getEntity(), defender, attackerPosition, 0);
        this.combatConfigData = combatConfigData;
        this.attacker = combatAttackerSnapshot.getEntity();
        this.defender = defender;
        attackerAttributeCache.putAll(combatAttackerSnapshot.getAttributeCache());

        if(defender instanceof IAttribute attribute){
            defenderAttributeCache.putAll(attribute.getEntityAttributesData().getAttributeMap());
        }
    }



    /**
     * 计算伤害
     */
    public float calculateDamage(){
        Double result = JavaScript.executeInline(combatConfigData.getScript(), Map.of(
                "self", this,
                "attacker", attacker,
                "defender", defender,
                "skill", skillExecution
        ), Value::asDouble);
        float damage;
        if(result == null){
            damage = 0;
            MSLogger.warn("计算结果错误,战斗机制 {} 的结果必须是数值", combatConfigData.getCombatId());
            return damage;
        }
        damage = result.floatValue();
        this.setAmount(damage);
        return damage;
    }


    /**
     * 生成全息消息
     */
    public void spawnHDMessage(){
        if(damageDisplay.isEmpty()) return;
        float damage = getAmount();
        if(attacker instanceof RPGPlayer rpgPlayer){
            rpgPlayer.getArcartXEntity().addDamageDisplay(damageDisplay, defender, damage);
        }
        if(defender != attacker && defender instanceof RPGPlayer rpgPlayer){
            rpgPlayer.getArcartXEntity().addDamageDisplay(damageDisplay, defender, damage);
        }
    }


    /**
     * 获取攻击者的某个指定属性
     * @param attributeKey
     * @return
     */
    public double getAttackerAttribute(String attributeKey){
        return attackerAttributeCache.getOrDefault(attributeKey, 0.0);
    }

    /**
     * 获取防御者的某个指定属性
     * @param attributeKey
     * @return
     */
    public double getDefenderAttribute(String attributeKey){
        return defenderAttributeCache.getOrDefault(attributeKey, 0.0);
    }

    /**
     * 给攻击者添加一个属性
     * @param attributeKey
     * @param value
     */
    public void addAttackerAttribute(String attributeKey, double value){
        attackerAttributeCache.merge(attributeKey, value, Double::sum);
    }

    /**
     * 给防御者添加一个属性
     * @param attributeKey
     * @param value
     */
    public void addDefenderAttribute(String attributeKey, double value){
        defenderAttributeCache.merge(attributeKey, value, Double::sum);
    }


    private final Map<String, Object> meta = new HashMap<>();

    /**
     * @return
     */
    @Override
    public Map<String, Object> getMeta() {
        return meta;
    }
}
