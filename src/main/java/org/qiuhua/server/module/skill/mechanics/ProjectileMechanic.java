package org.qiuhua.server.module.skill.mechanics;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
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
import org.qiuhua.server.base.skill.projectile.AbstractProjectile;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.module.skill.config.ConditionExpression;
import org.qiuhua.server.module.skill.config.ConditionFactory;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.config.SkillLineParser;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;

/**
 * 抛射物技能机制
 * <p>
 * 每次技能执行时在机制内构建一个抛射物实体。
 * 继承 AbstractSkillMechanic 而非 AbstractProjectile，支持对实体和位置两种目标释放。
 * 除布尔值以外所有参数均支持占位符解析（如 &lt;caster.xxx&gt;、&lt;skill.xxx&gt;）。
 * </p>
 */
public class ProjectileMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill, ITargetedPosSkill {

    // ==================== 行内技能/技能ID ====================

    /**
     * 抛射物开始飞行时的技能
     */
    @ConfigField(value = "onStart", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onStart = "";

    /**
     * 抛射物结束（移除）时的技能
     */
    @ConfigField(value = "onEnd", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onEnd = "";

    /**
     * 抛射物每 tick 执行的技能
     */
    @ConfigField(value = "onTick", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onTick = "";

    /**
     * 抛射物命中实体时的技能
     */
    @ConfigField(value = "onHitEntity", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onHitEntity = "";


    /**
     * 抛射物命中方块时的技能
     */
    @ConfigField(value = "onHitBlock", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String onHitBlock = "";

    /**
     * 抛射物命中实体时的条件
     */
    @ConfigField(value = "hitCond", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String hitConditions = "";


    /**
     * 抛射物回调专属的行内技能组。
     */
    private SkillGroup onStartInlineSkillGroup;
    private SkillGroup onEndInlineSkillGroup;
    private SkillGroup onTickInlineSkillGroup;
    private SkillGroup onHitEntityInlineSkillGroup;
    private SkillGroup onHitBlockInlineSkillGroup;

    /**
     * 抛射物命中实体条件表达式。
     */
    private ConditionExpression hitConditionExpression;

    // ==================== 布尔参数（不支持占位符） ====================

    /**
     * 是否使用起始位置发射
     */
    @ConfigField(value = "fo", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean origin = false;

    /**
     * 是否命中方块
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
    private boolean inShooter = false;

    /**
     * 是否命中非玩家实体
     */
    @ConfigField(value = "hitEntity", defaultValue = "true")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean inEntity = true;

    /**
     * 命中实体是否停止
     */
    @ConfigField(value = "stopEntity", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean stopAtEntity = false;

    /**
     * 命中方块是否停止
     */
    @ConfigField(value = "stopBlock", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean stopAtBlock = false;

    /**
     * 发射位置是否从眼睛高度
     */
    @ConfigField(value = "eye", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean eyeHeight = false;

    /**
     * 是否启用追踪
     */
    @ConfigField(value = "homing", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean homing = false;

    /**
     * 是否渲染碰撞箱范围
     */
    @ConfigField(value = "showHitBox", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean hitBoxDisplay = false;


    // ==================== 数值参数（支持占位符解析） ====================

    /**
     * 抛射物 onTick 回调的触发间隔，单位为 tick；小于等于 1 时每 tick 触发，支持占位符。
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
     * 飞行速度，支持占位符
     */
    @ConfigField(value = "spd", defaultValue = "1")
    @Getter @Setter
    @Accessors(chain = true)
    private String speed = "1";

    /**
     * 重力，支持占位符
     */
    @ConfigField(value = "gravity", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String gravity = "0";

    /**
     * 最大飞行距离，支持占位符
     */
    @ConfigField(value = "maxDist", defaultValue = "100")
    @Getter @Setter
    @Accessors(chain = true)
    private String distance = "100";

    /**
     * 同一实体或方块被命中的延迟（毫秒），支持占位符
     */
    @ConfigField(value = "hitCd", defaultValue = "10000")
    @Getter @Setter
    @Accessors(chain = true)
    private String hitDelay = "10000";

    /**
     * 追踪强度 (0.0 - 1.0)，支持占位符
     */
    @ConfigField(value = "homingSpd", defaultValue = "0.1")
    @Getter @Setter
    @Accessors(chain = true)
    private String homingStrength = "0.1";

    /**
     * 追踪范围，支持占位符
     */
    @ConfigField(value = "homingRange", defaultValue = "99")
    @Getter @Setter
    @Accessors(chain = true)
    private String homingRange = "99";

    /**
     * 取消追踪距离，支持占位符
     */
    @ConfigField(value = "stopHomingDist", defaultValue = "2")
    @Getter @Setter
    @Accessors(chain = true)
    private String stopHomingDistance = "2";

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

    // ==================== 偏移参数（支持占位符解析） ====================

    /**
     * 发射位置的前后偏移（正=前方，负=后方），支持占位符
     */
    @ConfigField(value = "offX", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String xOffset = "0";

    /**
     * 发射位置的上下偏移（正=上方，负=下方），支持占位符
     */
    @ConfigField(value = "offY", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String yOffset = "0";

    /**
     * 发射位置的左右偏移（正=右方，负=左方），支持占位符
     */
    @ConfigField(value = "offZ", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String zOffset = "0";

    /**
     * 目标位置的 Y 轴偏移，单位为方块；正数瞄准目标上方，负数瞄准目标下方，支持占位符。
     * 未配置时复用发射位置的 Y 轴偏移（offY）。
     */
    @ConfigField(value = "targetOffY")
    @Getter @Setter
    @Accessors(chain = true)
    private String targetYOffset = "";

    /**
     * 初始方向的偏航角偏移（度），支持占位符
     */
    @ConfigField(value = "yawOff", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String yawOffset = "0";

    /**
     * 初始方向的俯仰角偏移（度），支持占位符
     */
    @ConfigField(value = "pitchOff", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String pitchOffset = "0";

    // ==================== 多重抛射参数 ====================

    /**
     * 每个目标每轮技能执行时的抛射物数量，支持占位符；小于等于零时不发射。
     */
    @ConfigField(value = "count", defaultValue = "1")
    @Getter @Setter
    @Accessors(chain = true)
    private String projectileCount = "1";

    /**
     * 每个目标每轮技能执行时的抛射物数量上限，支持占位符；小于等于零时不发射。
     */
    @ConfigField(value = "maxCount", defaultValue = "8")
    @Getter @Setter
    @Accessors(chain = true)
    private String maxProjectileCount = "8";

    /**
     * 相邻抛射物之间的偏航角间隔，单位为度，支持占位符；单发时忽略。
     */
    @ConfigField(value = "yawStep", defaultValue = "8")
    @Getter @Setter
    @Accessors(chain = true)
    private String yawStep = "8";

    // ==================== 模型参数 ====================

    /**
     * 抛射物使用的AX模型ID
     */
    @ConfigField(value = "model", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String model = "";

    /**
     * 抛射物模型缩放，支持占位符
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
    private PlaceholderDouble speedPlaceholder;
    private PlaceholderDouble gravityPlaceholder;
    private PlaceholderInt distancePlaceholder;
    private PlaceholderInt hitDelayPlaceholder;
    private PlaceholderDouble homingStrengthPlaceholder;
    private PlaceholderDouble homingRangePlaceholder;
    private PlaceholderDouble stopHomingDistancePlaceholder;
    private PlaceholderDouble hitBoxWidthPlaceholder;
    private PlaceholderDouble hitBoxHeightPlaceholder;
    private PlaceholderDouble hitBoxDepthPlaceholder;
    private PlaceholderDouble xOffsetPlaceholder;
    private PlaceholderDouble yOffsetPlaceholder;
    private PlaceholderDouble zOffsetPlaceholder;
    private PlaceholderDouble targetYOffsetPlaceholder;
    private PlaceholderDouble yawOffsetPlaceholder;
    private PlaceholderDouble pitchOffsetPlaceholder;
    private PlaceholderString modelPlaceholder;
    private PlaceholderDouble scalePlaceholder;
    private PlaceholderDouble queryMarginPlaceholder;
    private PlaceholderInt projectileCountPlaceholder;
    private PlaceholderInt maxProjectileCountPlaceholder;
    private PlaceholderDouble yawStepPlaceholder;


    /**
     * 在字段映射完成后解析回调行内技能组。
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        durationPlaceholder = PlaceholderManager.intValue(duration, 200);
        speedPlaceholder = PlaceholderManager.doubleValue(speed, 1.0);
        gravityPlaceholder = PlaceholderManager.doubleValue(gravity, 0.0);
        distancePlaceholder = PlaceholderManager.intValue(distance, 100);
        hitDelayPlaceholder = PlaceholderManager.intValue(hitDelay, 10000);
        homingStrengthPlaceholder = PlaceholderManager.doubleValue(homingStrength, 0.1);
        homingRangePlaceholder = PlaceholderManager.doubleValue(homingRange, 99.0);
        stopHomingDistancePlaceholder = PlaceholderManager.doubleValue(stopHomingDistance, 2.0);
        hitBoxWidthPlaceholder = PlaceholderManager.doubleValue(hitBoxWidth, 0.5);
        hitBoxHeightPlaceholder = PlaceholderManager.doubleValue(hitBoxHeight, 0.5);
        hitBoxDepthPlaceholder = PlaceholderManager.doubleValue(hitBoxDepth, 0.5);
        xOffsetPlaceholder = PlaceholderManager.doubleValue(xOffset, 0.0);
        yOffsetPlaceholder = PlaceholderManager.doubleValue(yOffset, 0.0);
        zOffsetPlaceholder = PlaceholderManager.doubleValue(zOffset, 0.0);
        if (targetYOffset == null || targetYOffset.isBlank()) {
            targetYOffset = yOffset;
        }
        targetYOffsetPlaceholder = PlaceholderManager.doubleValue(targetYOffset, 0.0);
        yawOffsetPlaceholder = PlaceholderManager.doubleValue(yawOffset, 0.0);
        pitchOffsetPlaceholder = PlaceholderManager.doubleValue(pitchOffset, 0.0);
        modelPlaceholder = PlaceholderManager.string(model, "");
        scalePlaceholder = PlaceholderManager.doubleValue(scale, 1.0);
        projectileCountPlaceholder = PlaceholderManager.intValue(projectileCount, 1);
        maxProjectileCountPlaceholder = PlaceholderManager.intValue(maxProjectileCount, 8);
        yawStepPlaceholder = PlaceholderManager.doubleValue(yawStep, 8.0);
        onStartInlineSkillGroup = parseInlineSkillGroup(onStart, "onStart", "projectile");
        onEndInlineSkillGroup = parseInlineSkillGroup(onEnd, "onEnd", "projectile");
        onTickInlineSkillGroup = parseInlineSkillGroup(onTick, "onTick", "projectile");
        onHitEntityInlineSkillGroup = parseInlineSkillGroup(onHitEntity, "onHitEntity", "projectile");
        onHitBlockInlineSkillGroup = parseInlineSkillGroup(onHitBlock, "onHitBlock", "projectile");
        hitConditionExpression = parseHitConditions(hitConditions);
        queryMarginPlaceholder = PlaceholderDouble.of(queryMargin, 32);
        intervalPlaceholder = PlaceholderInt.of(interval, 1);
    }

    // ==================== 技能释放逻辑 ====================

    /**
     * 当整个技能被取消时调用
     * <p>抛射物会自行完成生命周期，无需额外处理</p>
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 对实体释放抛射物
     * <p>如果启用追踪，则追踪该实体，克隆 SkillMetadata 并设置当前目标和释放原点</p>
     * @param skillExecution 技能执行实例
     * @param entity 目标实体
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        SkillMetadata clonedMeta = new SkillMetadata(skillExecution.getMetadata()).setTargets(List.of(entity)).setOriginPos(skillExecution.getMetadata().getOriginPos());
        double targetYOffsetValue = targetYOffsetPlaceholder.get(clonedMeta, entity);
        Point targetPoint = entity.getPosition().add(0, targetYOffsetValue, 0);
        shootProjectiles(clonedMeta, entity, targetPoint, targetYOffsetValue);
    }

    /**
     * 对位置释放抛射物
     * <p>如果启用追踪，则追踪该位置，克隆 SkillMetadata 并设置当前目标位置和释放原点</p>
     * @param skillExecution 技能执行实例
     * @param pos 目标位置
     */
    @Override
    public void castAtLocation(SkillExecution skillExecution, Pos pos) {
        // 克隆一份 SkillMetadata，设置当前目标位置和释放原点
        SkillMetadata clonedMeta = new SkillMetadata(skillExecution.getMetadata()).setPoss(List.of(pos)).setOriginPos(skillExecution.getMetadata().getOriginPos());
        double targetYOffsetValue = targetYOffsetPlaceholder.get(clonedMeta, null);
        Point targetPoint = pos.add(0, targetYOffsetValue, 0);
        shootProjectiles(clonedMeta, null, targetPoint, targetYOffsetValue);
    }

    /**
     * 为当前目标发射一组抛射物，并按相邻角度间隔对称分布。
     *
     * @param skillMetadata 当前目标对应的技能元数据
     * @param currentTarget 当前实体目标；位置目标时为空
     * @param targetPoint 当前瞄准位置
     * @param targetYOffsetValue 目标位置的 Y 轴偏移
     */
    private void shootProjectiles(SkillMetadata skillMetadata, Entity currentTarget, Point targetPoint, double targetYOffsetValue) {
        int maxCount = Math.max(0, maxProjectileCountPlaceholder.get(skillMetadata, currentTarget));
        int count = Math.clamp(projectileCountPlaceholder.get(skillMetadata, currentTarget), 0, maxCount);
        if (count == 0) {
            return;
        }

        double yawStep = yawStepPlaceholder.get(skillMetadata, currentTarget);
        if (!Double.isFinite(yawStep)) {
            MSLogger.warn("projectile yawStep 参数不是有限数值: {}", yawStep);
            yawStep = 0.0;
        }
        yawStep = Math.abs(yawStep);

        for (int i = 0; i < count; i++) {
            AbstractProjectile projectile = buildProjectile(skillMetadata, currentTarget);
            projectile.setTargetYOffset(targetYOffsetValue);

            double centeredIndex = i - (count - 1) / 2.0;
            projectile.setYawOffset((float) (projectile.getYawOffset() + centeredIndex * yawStep));

            if (homing) {
                if (currentTarget != null) {
                    projectile.setHoming(currentTarget);
                } else {
                    projectile.setHoming(targetPoint);
                }
            }
            projectile.shoot(skillMetadata.getCaster(), skillMetadata.getOriginPos(), targetPoint);
        }
    }

    /**
     * 构建一个抛射物实例
     * <p>
     * 每次技能执行时创建一个新的 AbstractProjectile 匿名子类，
     * 将所有参数和回调绑定到该实例上。
     * 含占位符的动态参数每 tick 实时刷新，纯常量参数只在构建时解析一次。
     * 回调的第一个参数为抛射物实例本身，克隆的 SkillMetadata 存储在基类的 skillMetadata 字段中，
     * 通过 getSkillMetadata() 获取，在构建时由 skillMetadata 参数初始化。
     * </p>
     * @param skillMetadata 克隆的技能元数据，包含当前目标和释放原点
     * @return 配置好的抛射物实例（尚未发射）
     */
    private AbstractProjectile buildProjectile(SkillMetadata skillMetadata, Entity currentTarget) {

        boolean dynamicSpeed = speedPlaceholder.isDynamic();
        boolean dynamicGravity = gravityPlaceholder.isDynamic();
        boolean dynamicHitBoxWidth = hitBoxWidthPlaceholder.isDynamic();
        boolean dynamicHitBoxHeight = hitBoxHeightPlaceholder.isDynamic();
        boolean dynamicHitBoxDepth = hitBoxDepthPlaceholder.isDynamic();
        boolean hasDynamicParam = dynamicSpeed || dynamicGravity
                || dynamicHitBoxWidth || dynamicHitBoxHeight || dynamicHitBoxDepth;


        // 创建抛射物匿名子类
        AbstractProjectile projectile = new AbstractProjectile() {

            /**
             * 重写 update 方法，在父类物理逻辑执行之前刷新动态参数
             * <p>
             * 仅当存在含占位符的参数时才执行刷新，纯常量配置完全跳过，
             * 避免每 tick 不必要的正则匹配和表达式求值开销。
             * </p>
             * @param time 当前时间戳
             */
            @Override
            public void update(long time) {
                if (hasDynamicParam) {
                    refreshDynamicParams();
                }
                super.update(time);
            }

            /**
             * 每tick从占位符刷新动态参数
             * <p>
             * 仅刷新经检测含占位符的参数，纯常量参数跳过。
             * 速度变更时会重新缩放 velocity 向量（保持方向不变）。
             * </p>
             */
            private void refreshDynamicParams() {
                // 使用克隆后的 SkillMetadata，包含当前目标信息
                SkillMetadata meta = this.getSkillMetadata();

                // 更新速度：重新缩放速度向量，保持飞行方向不变
                if (dynamicSpeed) {
                    float newSpeed = speedPlaceholder.get(meta, currentTarget).floatValue();
                    float currentSpeed = getSpeed();
                    if (currentSpeed != newSpeed) {
                        Vec vel = this.velocity;
                        if (vel != null && vel.length() > 0) {
                            this.velocity = vel.normalize().mul(newSpeed / 10.0);
                        }
                        setSpeed(newSpeed);
                    }
                }

                // 更新重力
                if (dynamicGravity) {
                    setGravity(gravityPlaceholder.get(meta, currentTarget).floatValue());
                }

                // 更新碰撞箱（宽高深任一含占位符时才重建）
                if (dynamicHitBoxWidth || dynamicHitBoxHeight || dynamicHitBoxDepth) {
                    double boxWidth = dynamicHitBoxWidth
                            ? hitBoxWidthPlaceholder.get(meta, currentTarget)
                            : getHitBox().width();
                    double boxHeight = dynamicHitBoxHeight
                            ? hitBoxHeightPlaceholder.get(meta, currentTarget)
                            : getHitBox().height();
                    double boxDepth = dynamicHitBoxDepth
                            ? hitBoxDepthPlaceholder.get(meta, currentTarget)
                            : getHitBox().depth();
                    setHitBox(new BoundingBox(boxWidth, boxHeight, boxDepth));
                }
            }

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
                    MSLogger.warn("projectile 回调 onTick 引用了不存在的技能组: {}", onTick);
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
                    MSLogger.warn("projectile 回调 onEnd 引用了不存在的技能组: {}", onEnd);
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
                    MSLogger.warn("projectile 回调 onStart 引用了不存在的技能组: {}", onStart);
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
                    MSLogger.warn("projectile 回调 onHitBlock 引用了不存在的技能组: {}", onHitBlock);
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
                    MSLogger.warn("projectile 回调 onHitEntity 引用了不存在的技能组: {}", onHitEntity);
                    return;
                }
                skillGroup.execute(new SkillMetadata(skillMetadata).setOriginPos(getPosition()).setTargets(List.of(hitEntity)));
            }

            @Override
            protected boolean canHitEntity(Entity entity) {
                return ConditionFactory.evaluateExpression(entity, hitConditionExpression, skillMetadata);
            }
        };

        // 设置布尔参数（布尔值不支持占位符，只在构建时设置一次）
        projectile.setOrigin(this.origin);
        projectile.setInBlock(this.inBlock);
        projectile.setInPlayer(this.inPlayer);
        projectile.setInShooter(this.inShooter);
        projectile.setInEntity(this.inEntity);
        projectile.setStopAtEntity(this.stopAtEntity);
        projectile.setStopAtBlock(this.stopAtBlock);
        projectile.setEyeHeight(this.eyeHeight);
        projectile.setHitBoxDisplay(this.hitBoxDisplay);

        // 设置克隆的 SkillMetadata，供回调中获取当前目标和释放原点
        projectile.setSkillMetadata(skillMetadata);

        // 设置模型相关参数
        projectile.setModel(modelPlaceholder.get(skillMetadata, currentTarget));
        projectile.setScale(scalePlaceholder.get(skillMetadata, currentTarget));

        // 设置数值参数的初始值（所有参数都在构建时解析一次，含占位符的后续每tick会刷新）
        projectile.setTickInterval(intervalPlaceholder.get(skillMetadata, currentTarget));
        projectile.setRemoveDuration(durationPlaceholder.get(skillMetadata, currentTarget));
        projectile.setSpeed(speedPlaceholder.get(skillMetadata, currentTarget).floatValue());
        projectile.setGravity(gravityPlaceholder.get(skillMetadata, currentTarget).floatValue());
        projectile.setDistance(distancePlaceholder.get(skillMetadata, currentTarget));
        projectile.setHitDelay(hitDelayPlaceholder.get(skillMetadata, currentTarget));
        projectile.setHomingStrength(homingStrengthPlaceholder.get(skillMetadata, currentTarget).floatValue());
        projectile.setHomingRange(homingRangePlaceholder.get(skillMetadata, currentTarget).floatValue());
        projectile.setStopHomingDistance(stopHomingDistancePlaceholder.get(skillMetadata, currentTarget).floatValue());
        projectile.setQueryMargin(queryMarginPlaceholder.get(skillMetadata, currentTarget));

        // 设置碰撞箱初始值
        double boxWidth = hitBoxWidthPlaceholder.get(skillMetadata, currentTarget);
        double boxHeight = hitBoxHeightPlaceholder.get(skillMetadata, currentTarget);
        double boxDepth = hitBoxDepthPlaceholder.get(skillMetadata, currentTarget);
        projectile.setHitBox(new BoundingBox(boxWidth, boxHeight, boxDepth));

        // 设置位置偏移（在发射者坐标系下：前后/上下/左右）
        projectile.setXOffset(xOffsetPlaceholder.get(skillMetadata, currentTarget));
        projectile.setYOffset(yOffsetPlaceholder.get(skillMetadata, currentTarget));
        projectile.setZOffset(zOffsetPlaceholder.get(skillMetadata, currentTarget));
        projectile.setTargetYOffset(targetYOffsetPlaceholder.get(skillMetadata, currentTarget));

        // 设置旋转角度偏移（度）
        projectile.setYawOffset(yawOffsetPlaceholder.get(skillMetadata, currentTarget).floatValue());
        projectile.setPitchOffset(pitchOffsetPlaceholder.get(skillMetadata, currentTarget).floatValue());

        return projectile;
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
