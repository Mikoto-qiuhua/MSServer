package org.qiuhua.server.module.skill.config;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.base.skill.condition.ICondition;
import org.qiuhua.server.base.skill.condition.IPosCondition;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

import java.util.ArrayList;
import java.util.List;

/**
 * 条件表达式树节点
 * <p>
 * 支持以下节点类型：
 * <ul>
 *   <li>LEAF：叶子节点，包含一个 ICondition 实例</li>
 *   <li>NOT：一元取反节点，只有一个子节点</li>
 *   <li>AND：二元与节点，所有子节点都满足才通过</li>
 *   <li>OR：二元或节点，任一子节点满足即通过</li>
 * </ul>
 * </p>
 *
 * <p>使用示例：</p>
 * <pre>
 * // 简单条件
 * ConditionExpression leaf = new ConditionExpression(healthCondition);
 * boolean result = leaf.evaluate(metadata);
 *
 * // 取反条件
 * ConditionExpression notExpr = new ConditionExpression(NodeType.NOT, List.of(leaf));
 *
 * // 组合条件：条件1 && 条件2
 * ConditionExpression andExpr = new ConditionExpression(NodeType.AND, List.of(expr1, expr2));
 * </pre>
 */
public class ConditionExpression {

    /**
     * 表达式节点类型
     */
    public enum NodeType {
        /** 叶子节点（原子条件） */
        LEAF,
        /** 取反节点（!） */
        NOT,
        /** 与节点（&&） */
        AND,
        /** 或节点（||） */
        OR
    }

    /**
     * 节点类型
     */
    private final NodeType type;

    /**
     * 叶子节点的条件实例（仅 LEAF 类型使用）
     */
    private final ICondition condition;

    /**
     * 子表达式列表（NOT/AND/OR 类型使用）
     */
    private final List<ConditionExpression> children;

    /**
     * 创建叶子节点
     *
     * @param condition 条件实例
     */
    public ConditionExpression(ICondition condition) {
        this.type = NodeType.LEAF;
        this.condition = condition;
        this.children = List.of();
    }

    /**
     * 创建非叶子节点
     *
     * @param type     节点类型（NOT/AND/OR）
     * @param children 子表达式列表
     * @throws IllegalArgumentException 如果类型为 LEAF
     */
    public ConditionExpression(NodeType type, List<ConditionExpression> children) {
        if (type == NodeType.LEAF) {
            throw new IllegalArgumentException("叶子节点请使用 ConditionExpression(ICondition) 构造");
        }
        this.type = type;
        this.condition = null;
        this.children = new ArrayList<>(children);
    }

    /**
     * 获取节点类型
     *
     * @return 节点类型
     */
    public NodeType getType() {
        return type;
    }

    /**
     * 获取叶子节点的条件实例
     *
     * @return 条件实例，非叶子节点返回 null
     */
    public ICondition getCondition() {
        return condition;
    }

    /**
     * 获取子表达式列表
     *
     * @return 子表达式列表，叶子节点返回空列表
     */
    public List<ConditionExpression> getChildren() {
        return children;
    }

    /**
     * 递归评估条件表达式树
     *
     * @param metadata 技能元数据
     * @return true 表示条件满足，false 表示不满足
     */
    public boolean evaluate(Entity entity, SkillMetadata metadata) {
        return switch (type) {
            case LEAF -> condition instanceof IEntityCondition entityCondition && entityCondition.check(entity, metadata);
            case NOT -> children.isEmpty() || !children.getFirst().evaluate(entity, metadata);
            case AND -> {
                for (ConditionExpression child : children) {
                    if (!child.evaluate(entity, metadata)) {
                        yield false;
                    }
                }
                yield true;
            }
            case OR -> {
                for (ConditionExpression child : children) {
                    if (child.evaluate(entity, metadata)) {
                        yield true;
                    }
                }
                yield false;
            }
        };
    }

    /**
     * 递归评估坐标目标条件表达式树。
     *
     * @param position 当前被检查的坐标
     * @param metadata 技能元数据
     * @return 条件满足时为 true
     */
    public boolean evaluate(Pos position, SkillMetadata metadata) {
        return switch (type) {
            case LEAF -> condition instanceof IPosCondition posCondition && posCondition.check(position, metadata);
            case NOT -> children.isEmpty() || !children.getFirst().evaluate(position, metadata);
            case AND -> {
                for (ConditionExpression child : children) {
                    if (!child.evaluate(position, metadata)) {
                        yield false;
                    }
                }
                yield true;
            }
            case OR -> {
                for (ConditionExpression child : children) {
                    if (child.evaluate(position, metadata)) {
                        yield true;
                    }
                }
                yield false;
            }
        };
    }
}
