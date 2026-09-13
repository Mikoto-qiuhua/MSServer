package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 光环条件
 * <p>
 * 检查目标实体是否持有指定光环（或普通 buff）。
 * 参数 aura 为光环名，必填；参数 amount 为层数比较表达式，可选。
 * <ul>
 *   <li>未配置 amount → 只要持有该光环即满足条件</li>
 *   <li>配置 amount → 还需满足光环当前层数的数值比较；裸数字默认按"恰等于"处理（如 amount=2 表示层数恰好为 2），也可显式写比较符（如 amount=>=2）</li>
 * </ul>
 * </p>
 *
 * <p>YAML 示例：</p>
 * <pre>
 * Conditions: "hasAura{aura=fire}"
 * Conditions: "hasAura{aura=fire; amount=&gt;=2}"
 * </pre>
 */
public class HasAuraCondition implements IEntityCondition {

    /**
     * 要检查的光环名，支持占位符。
     */
    @ConfigField(value = "aura", defaultValue = "")
    @Getter @Setter
    private String aura = "";

    /**
     * 光环层数比较表达式，支持比较符、区间和占位符；为空时不检查层数。
     */
    @ConfigField(value = "amount", defaultValue = "")
    @Getter @Setter
    private String amount = "";

    /**
     * 预编译的光环名占位符。
     */
    private PlaceholderString namePlaceholder;

    /**
     * 是否启用层数检查。
     */
    private boolean amountCheckEnabled;

    /**
     * 层数检查表达式是否有效。
     */
    private boolean validAmount;

    /**
     * 预编译的光环层数比较表达式。
     */
    private NumericConditionValue amountValue;

    /**
     * 解析光环名占位符与层数检查表达式。
     */
    @Override
    public void init() {
        namePlaceholder = PlaceholderString.of(aura, "");
        if (amount == null || amount.isEmpty()) {
            amountCheckEnabled = false;
            validAmount = true;
            return;
        }
        amountCheckEnabled = true;
        amountValue = NumericConditionValue.parse(amount, "=");
        validAmount = amountValue.isValid();
        if (!validAmount) {
            MSLogger.warn("光环条件层数表达式无效: {}", amount);
        }
    }

    /**
     * 检查实体是否持有指定光环，并按需校验层数。
     *
     * @param entity 当前实体
     * @param metadata 技能元数据
     * @return 条件是否满足
     */
    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        if (!(entity instanceof IBuffEffect holder)) {
            return false;
        }
        String resolvedAura = namePlaceholder.get(metadata, entity);
        if (resolvedAura == null || resolvedAura.isEmpty()) {
            return false;
        }
        AbstractBuffEffect buff = holder.getBuffEffects().get(resolvedAura);
        if (buff == null) {
            return false;
        }
        if (!amountCheckEnabled) {
            return true;
        }
        if (!validAmount) {
            return false;
        }
        return amountValue.matches(buff.getStacks(), metadata, entity);
    }
}