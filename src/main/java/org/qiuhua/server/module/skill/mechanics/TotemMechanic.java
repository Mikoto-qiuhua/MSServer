package org.qiuhua.server.module.skill.mechanics;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.block.Block;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.base.skill.totem.AbstractTotem;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.module.skill.config.ConditionExpression;
import org.qiuhua.server.module.skill.config.ConditionFactory;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.config.SkillLineParser;
import org.qiuhua.server.module.skill.selector.entity.CasterSelector;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;


/**
 * 图腾技能机制
 * <p>
 * 每次技能执行时构建一个图腾实体。
 * 图腾是固定位置的区域检测实体，每 tick 检测碰撞箱内的实体和方块并触发回调。
 * 继承 AbstractSkillMechanic 而非 AbstractTotem，支持对实体和位置两种目标释放。
 * </p>
 */
public class TotemMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill, ITargetedPosSkill {

    // ==================== 行内技能/技能ID ====================

    /**
     * 图腾开始时的技能
     */
    @ConfigField(value = "onStart", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onStart = "";

    /**
     * 图腾结束（移除）时的技能
     */
    @ConfigField(value = "onEnd", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onEnd = "";

    /**
     * 图腾每tick的技能
     */
    @ConfigField(value = "onTick", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onTick = "";

    /**
     * 图腾命中实体时的技能
     */
    @ConfigField(value = "onHitEntity", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onHitEntity = "";

    /**
     * 图腾命中方块时的技能
     */
    @ConfigField(value = "onHitBlock", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onHitBlock = "";

    /**
     * 图腾命中实体时的条件
     */
    @ConfigField(value = "hitCond", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String hitConditions = "";


    /**
     * 图腾回调专属的行内技能组。
     */
    private SkillGroup onStartInlineSkillGroup;
    private SkillGroup onEndInlineSkillGroup;
    private SkillGroup onTickInlineSkillGroup;
    private SkillGroup onHitEntityInlineSkillGroup;
    private SkillGroup onHitBlockInlineSkillGroup;

    /**
     * 图腾命中实体条件表达式。
     */
    private ConditionExpression hitConditionExpression;

    // ==================== 布尔参数（不支持占位符） ====================

    /**
     * 是否使用起始位置生成
     */
    @ConfigField(value = "fo", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean origin = false;

    /**
     * 是否检测方块碰撞
     */
    @ConfigField(value = "hitBlock", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean inBlock = false;

    /**
     * 是否命中玩家
     */
    @ConfigField(value = "hitPlayer", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean inPlayer = false;

    /**
     * 是否命中施法者
     */
    @ConfigField(value = "hitCaster", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean inOwner = false;

    /**
     * 是否命中非玩家实体
     */
    @ConfigField(value = "hitEntity", defaultValue = "true")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean inEntity = true;

    /**
     * 命中实体是否停止（移除图腾）
     */
    @ConfigField(value = "stopEntity", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean stopAtEntity = false;

    /**
     * 命中方块是否停止（移除图腾）
     */
    @ConfigField(value = "stopBlock", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean stopAtBlock = false;

    /**
     * 是否渲染碰撞箱范围
     */
    @ConfigField(value = "showHitBox", defaultValue = "true")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean hitBoxDisplay = true;

    /**
     * 是否从图腾生成时开始累计 onTick 间隔；为 true 时首次触发需等待完整 interval 个 tick。
     */
    @ConfigField(value = "intervalFromStart", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean intervalFromStart = false;

    // ==================== 数值参数（支持占位符解析） ====================

    /**
     * 图腾 onTick 回调的触发间隔，单位为 tick；小于等于 1 时每 tick 触发，支持占位符。
     */
    @ConfigField(value = "interval", defaultValue = "1")
    @Getter @Setter
    @Accessors(chain = true)
    private String interval = "1";

    /**
     * 图腾持续时间（tick），支持占位符
     */
    @ConfigField(value = "dur", defaultValue = "200")
    @Getter @Setter
    @Accessors(chain = true)
    private String duration = "200";

    /**
     * 命中次数限制（charges），达到后图腾自动移除，0=无限，支持占位符
     */
    @ConfigField(value = "charges", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String charges = "0";

    /**
     * 同一实体或方块被命中的延迟（毫秒），支持占位符
     */
    @ConfigField(value = "hitCd", defaultValue = "10000")
    @Getter @Setter
    @Accessors(chain = true)
    private String hitDelay = "10000";

    /**
     * 碰撞箱宽度，支持占位符
     */
    @ConfigField(value = "hitW", defaultValue = "0.5")
    @Getter @Setter
    @Accessors(chain = true)
    private String hitBoxWidth = "0.5";

    /**
     * 碰撞箱高度，支持占位符
     */
    @ConfigField(value = "hitH", defaultValue = "0.5")
    @Getter @Setter
    @Accessors(chain = true)
    private String hitBoxHeight = "0.5";

    /**
     * 碰撞箱深度，支持占位符
     */
    @ConfigField(value = "hitD", defaultValue = "0.5")
    @Getter @Setter
    @Accessors(chain = true)
    private String hitBoxDepth = "0.5";

    /**
     * 生成位置的Y轴偏移，支持占位符
     */
    @ConfigField(value = "offY", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String yOffset = "0";

    // ==================== 模型参数 ====================

    /**
     * 图腾使用的AX模型ID
     */
    @ConfigField(value = "model", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String model = "";

    /**
     * 图腾模型缩放，支持占位符
     */
    @ConfigField(value = "scale", defaultValue = "1")
    @Getter @Setter
    @Accessors(chain = true)
    private String scale = "1";

    /**
     * 碰撞检测的范围
     */
    @ConfigField(value = "queryMargin", defaultValue = "32")
    @Getter @Setter
    @Accessors(chain=true)
    private String queryMargin = "32";

    private PlaceholderInt intervalPlaceholder;
    private PlaceholderInt durationPlaceholder;
    private PlaceholderInt chargesPlaceholder;
    private PlaceholderInt hitDelayPlaceholder;
    private PlaceholderDouble hitBoxWidthPlaceholder;
    private PlaceholderDouble hitBoxHeightPlaceholder;
    private PlaceholderDouble hitBoxDepthPlaceholder;
    private PlaceholderDouble yOffsetPlaceholder;
    private PlaceholderString modelPlaceholder;
    private PlaceholderDouble scalePlaceholder;
    private PlaceholderDouble queryMarginPlaceholder;


    /**
     * 无参构造函数，供 ConfigMapper 反射使用
     * <p>未指定选择器时由父类统一处理目标继承</p>
     */
    public TotemMechanic() {
        super();
    }

    /**
     * 在字段映射完成后解析回调行内技能组。
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        durationPlaceholder = PlaceholderManager.intValue(duration, 200);
        chargesPlaceholder = PlaceholderManager.intValue(charges, 0);
        hitDelayPlaceholder = PlaceholderManager.intValue(hitDelay, 10000);
        hitBoxWidthPlaceholder = PlaceholderManager.doubleValue(hitBoxWidth, 0.5);
        hitBoxHeightPlaceholder = PlaceholderManager.doubleValue(hitBoxHeight, 0.5);
        hitBoxDepthPlaceholder = PlaceholderManager.doubleValue(hitBoxDepth, 0.5);
        yOffsetPlaceholder = PlaceholderManager.doubleValue(yOffset, 0.0);
        modelPlaceholder = PlaceholderManager.string(model, "");
        scalePlaceholder = PlaceholderManager.doubleValue(scale, 1.0);
        onStartInlineSkillGroup = parseInlineSkillGroup(onStart, "onStart", "totem");
        onEndInlineSkillGroup = parseInlineSkillGroup(onEnd, "onEnd", "totem");
        onTickInlineSkillGroup = parseInlineSkillGroup(onTick, "onTick", "totem");
        onHitEntityInlineSkillGroup = parseInlineSkillGroup(onHitEntity, "onHitEntity", "totem");
        onHitBlockInlineSkillGroup = parseInlineSkillGroup(onHitBlock, "onHitBlock", "totem");
        hitConditionExpression = parseHitConditions(hitConditions);
        queryMarginPlaceholder = PlaceholderDouble.of(queryMargin, 32);
        intervalPlaceholder = PlaceholderInt.of(interval, 1);
    }


    // ==================== 技能释放逻辑 ====================

    /**
     * 当整个技能被取消时调用
     * <p>图腾会自行完成生命周期，无需额外处理</p>
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 对实体释放图腾
     * <p>在实体位置生成图腾，应用Y轴偏移，克隆 SkillMetadata 并设置当前目标和释放原点</p>
     * @param skillExecution 技能执行实例
     * @param entity 目标实体
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        SkillMetadata skillMetadata = skillExecution.getMetadata();
        Pos spawnPos = entity.getPosition();
        AbstractTotem totem = buildTotem(skillMetadata, entity);
        totem.spawn(skillMetadata.getCaster(), spawnPos);
    }

    /**
     * 对位置释放图腾
     * <p>在指定位置生成图腾，应用Y轴偏移，克隆 SkillMetadata 并设置当前目标位置和释放原点</p>
     * @param skillExecution 技能执行实例
     * @param pos 目标位置
     */
    @Override
    public void castAtLocation(SkillExecution skillExecution, Pos pos) {
        SkillMetadata skillMetadata = skillExecution.getMetadata();
        AbstractTotem totem = buildTotem(skillMetadata, null);
        totem.spawn(skillMetadata.getCaster(), pos);
    }

    /**
     * 构建一个图腾实例
     * <p>
     * 每次技能执行时创建一个 AbstractTotem 实例，
     * 将所有参数和回调绑定到该实例上。
     * 图腾是固定位置的区域检测实体，所有参数在构建时一次性解析。
     * charges 和回调机制由 AbstractTotem 基类提供。
     * 回调的第一个参数为图腾实例本身，克隆的 SkillMetadata 存储在基类的 skillMetadata 字段中，
     * 通过 getSkillMetadata() 获取，在构建时由 clonedMeta 参数初始化。
     * </p>
     * @param skillMetadata 克隆的技能元数据，包含当前目标和释放原点
     * @return 配置好的图腾实例（尚未生成）
     */
    private AbstractTotem buildTotem(SkillMetadata skillMetadata, Entity currentTarget) {

        // 创建图腾实例，桥接抽象方法到函数式回调
        AbstractTotem totem = new AbstractTotem() {


            /**
             * 坐标原点为当前位置
             * 其他继承
             * @param tick 当前存活tick数
             */
            @Override
            protected void onTick(long tick) {
                if(onTick.isEmpty()) return;
                SkillGroup skillGroup = onTickInlineSkillGroup;
                if(skillGroup == null) {
                    skillGroup = SkillManager.skillGroupMap.get(onTick);
                }
                if(skillGroup == null){
                    MSLogger.warn("totem 回调 onTick 引用了不存在的技能组: {}", onTick);
                    return;
                }
                skillGroup.execute(new SkillMetadata(skillMetadata).setOriginPos(getPosition()));
            }

            /**
             * 坐标原点为当前位置
             * 其他继承
             */
            @Override
            protected void onEnd() {
                if(onEnd.isEmpty()) return;
                SkillGroup skillGroup = onEndInlineSkillGroup;
                if(skillGroup == null) {
                    skillGroup = SkillManager.skillGroupMap.get(onEnd);
                }
                if(skillGroup == null){
                    MSLogger.warn("totem 回调 onEnd 引用了不存在的技能组: {}", onEnd);
                    return;
                }
                skillGroup.execute(new SkillMetadata(skillMetadata).setOriginPos(getPosition()));
            }

            /**
             * 坐标原点为当前位置
             * 其他继承
             */
            @Override
            protected void onStart() {
                if(onStart.isEmpty()) return;
                SkillGroup skillGroup = onStartInlineSkillGroup;
                if(skillGroup == null) {
                    skillGroup = SkillManager.skillGroupMap.get(onStart);
                }
                if(skillGroup == null){
                    MSLogger.warn("totem 回调 onStart 引用了不存在的技能组: {}", onStart);
                    return;
                }
                skillGroup.execute(new SkillMetadata(skillMetadata).setOriginPos(getPosition()));
            }


            /**
             * 坐标原点为当前位置
             * 其他继承
             */
            @Override
            protected void onHitBlock(Block hitBlock) {
                if(onHitBlock.isEmpty()) return;
                SkillGroup skillGroup = onHitBlockInlineSkillGroup;
                if(skillGroup == null) {
                    skillGroup = SkillManager.skillGroupMap.get(onHitBlock);
                }
                if(skillGroup == null){
                    MSLogger.warn("totem 回调 onHitBlock 引用了不存在的技能组: {}", onHitBlock);
                    return;
                }
                skillGroup.execute(new SkillMetadata(skillMetadata).setOriginPos(getPosition()));
            }

            /**
             * 坐标原点为当前位置
             * 目标未当前命中目标
             * 其他继承
             */
            @Override
            protected void onHitEntity(Entity hitEntity) {
                if(onHitEntity.isEmpty()) return;
                SkillGroup skillGroup = onHitEntityInlineSkillGroup;
                if(skillGroup == null) {
                    skillGroup = SkillManager.skillGroupMap.get(onHitEntity);
                }
                if(skillGroup == null){
                    MSLogger.warn("totem 回调 onHitEntity 引用了不存在的技能组: {}", onHitEntity);
                    return;
                }
                skillGroup.execute(new SkillMetadata(skillMetadata).setOriginPos(getPosition()).setTargets(List.of(hitEntity)));
            }

            @Override
            protected boolean canHitEntity(Entity entity) {
                return ConditionFactory.evaluateExpression(entity, hitConditionExpression, skillMetadata);
            }
        };

        // 设置布尔参数
        totem.setOrigin(this.origin);
        totem.setInBlock(this.inBlock);
        totem.setInPlayer(this.inPlayer);
        totem.setInOwner(this.inOwner);
        totem.setInEntity(this.inEntity);
        totem.setStopAtEntity(this.stopAtEntity);
        totem.setStopAtBlock(this.stopAtBlock);
        totem.setHitBoxDisplay(this.hitBoxDisplay);

        totem.setQueryMargin(queryMarginPlaceholder.get(skillMetadata, currentTarget));

        // 设置克隆的 SkillMetadata，供回调中获取当前目标和释放原点
        totem.setSkillMetadata(skillMetadata);

        // 设置模型
        totem.setScale(scalePlaceholder.get(skillMetadata, currentTarget));
        totem.setModel(modelPlaceholder.get(skillMetadata, currentTarget));

        // 设置Y轴偏移
        totem.setYOffset(yOffsetPlaceholder.get(skillMetadata, currentTarget));

        // 设置 tick 回调间隔
        totem.setTickInterval(intervalPlaceholder.get(skillMetadata, currentTarget));
        totem.setIntervalFromStart(this.intervalFromStart);

        // 设置持续时间（tick），使用 AbstractNoAiEntity 的 removeDuration
        totem.setRemoveDuration(durationPlaceholder.get(skillMetadata, currentTarget));

        // 设置 charges
        totem.setCharges(chargesPlaceholder.get(skillMetadata, currentTarget));

        // 设置命中延迟
        totem.setHitDelay(hitDelayPlaceholder.get(skillMetadata, currentTarget));

        // 设置碰撞箱
        double boxWidth = hitBoxWidthPlaceholder.get(skillMetadata, currentTarget);
        double boxHeight = hitBoxHeightPlaceholder.get(skillMetadata, currentTarget);
        double boxDepth = hitBoxDepthPlaceholder.get(skillMetadata, currentTarget);
        totem.setHitBox(new BoundingBox(boxWidth, boxHeight, boxDepth));


        return totem;
    }

    /**
     * 解析图腾命中实体的行内条件列表。
     *
     * @param value 条件列表，例如 "[ - gameMode{gm=survival} - altitude{y=>64} ]"
     * @return 条件表达式；空值返回 null，多项条件以 AND 组合
     */
    private ConditionExpression parseHitConditions(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }

        String trimmedValue = value.trim();
        if (trimmedValue.startsWith("[") || trimmedValue.endsWith("]")) {
            ConditionExpression expression = SkillLineParser.parseInlineConditions(trimmedValue);
            if (expression == null) {
                throw new IllegalArgumentException("totem命中条件行内列表格式错误: " + value);
            }
            return expression;
        }
        return ConditionFactory.buildExpression(trimmedValue);
    }

}
