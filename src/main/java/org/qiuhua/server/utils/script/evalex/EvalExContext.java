package org.qiuhua.server.utils.script.evalex;

import com.ezylang.evalex.data.DataAccessorIfc;
import com.ezylang.evalex.data.EvaluationValue;
import lombok.Getter;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.base.attribute.IAttribute;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.utils.logger.MSLogger;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;


public class EvalExContext implements DataAccessorIfc {

    @Getter
    private final Map<String, Number> variables = new LinkedHashMap<>();

    public EvalExContext() {
    }


    public EvalExContext addEntity(Entity entity) {
        if(entity instanceof RPGPlayer rpgPlayer) {
            addPlayer(rpgPlayer);
        }else if(entity instanceof AbstractMonsterEntity<?> monsterEntity) {
            addMonster(monsterEntity);
        }
        return this;
    }


    /**
     * 将玩家当前等级、幸运值和属性快照写入上下文。
     *
     * @param player 需要读取的玩家
     * @return 当前上下文
     */
    public EvalExContext addPlayer(RPGPlayer player) {
        variables.put("level", player.getLevel());
        variables.put("player_luck", player.getAttribute(Attribute.LUCK).getValue());
        addAttributes(player);
        return this;
    }

    /**
     * 将怪物当前等级和属性快照写入上下文。
     *
     * @param monster 需要读取的怪物
     * @return 当前上下文
     */
    public EvalExContext addMonster(AbstractMonsterEntity<?> monster) {
        variables.put("level", monster.getLevel());
        addAttributes(monster);
        return this;
    }

    /**
     * 将世界实例数据写入到上下文中
     * @param instance
     * @return
     */
    public EvalExContext addInstance(Instance instance){
        if(instance instanceof DungeonWorldInstance dungeon){
            variables.put("dungeon_depth", dungeon.getDepth());
            variables.put("party_size", dungeon.getPartyData().getSize());
        }
        return this;
    }

    /**
     * 将buff数据写入到上下文中
     * @param buffEffect
     * @return
     */
    public EvalExContext addBuffEffect(AbstractBuffEffect buffEffect){
        variables.put("buff_stacks", buffEffect.getStacks());
        return this;
    }






    /**
     * 将对象属性快照写入上下文。
     *
     * @param attribute 属性对象
     * @return 当前上下文
     */
    public EvalExContext addAttributes(IAttribute attribute) {
        AttributeManager.getAttributesDataConfigMap().forEach((key, attributeDataConfig) -> {
            String attributeKey = attributeDataConfig.getAttributeKey();
            variables.put("attribute_" + attributeKey, attribute.getAttributeTotal(attributeKey));
        });
        return this;
    }

    /**
     * 写入一个公式变量。
     *
     * @param key 变量名
     * @param value 变量值
     * @return 当前上下文
     */
    public EvalExContext addVariable(String key, Number value) {
        if(key == null || key.isEmpty()) throw new IllegalArgumentException("EvalEx 变量名不能为空");
        if(value == null) throw new IllegalArgumentException("EvalEx 变量值不能为空");
        variables.put(key, value);
        return this;
    }

    /**
     * Retrieves a data value.
     *
     * @param variable The variable name, e.g. a variable or constant name.
     * @return The data value, or <code>null</code> if not found.
     */
    @Override
    public EvaluationValue getData(String variable) {
        Number value = variables.get(variable);
        if (value == null) {
            MSLogger.error("EvalEx变量 {} 在上下文中未定义", variable);
            return null;
        }
        return EvaluationValue.numberValue(BigDecimal.valueOf(value.doubleValue()));
    }

    /**
     * Sets a data value.
     *
     * @param variable The variable name, e.g. a variable or constant name.
     * @param value    The value to set.
     */
    @Override
    public void setData(String variable, EvaluationValue value) {

    }
}
