package org.qiuhua.server.module.skill.mechanics.particle;

import java.util.Locale;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.color.AlphaColor;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.server.particle.Particle;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.utils.logger.MSLogger;

public class ParticlesMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill, ITargetedPosSkill {

    /**
     * 粒子类型
     * <p>指定要播放的粒子效果类型，如 dust（灰尘）、reddust（红石）、blockcrack（方块 crack）、itemcrack（物品 crack）等。
     * 支持 Minecraft 原版所有粒子 key，如 minecraft:dust、minecraft:block 等。</p>
     */
    @ConfigField(value = "particle", defaultValue = "dust")
    @Getter @Setter @Accessors(chain = true)
    private String particle = "dust";

    /**
     * 方块/物品材质
     * <p>当粒子类型为 block（方块）或 item（物品）时，指定具体的方块或物品材质。
     * 例如：stone（石头）、diamond_block（钻石块）等。</p>
     */
    @ConfigField(value = "material", defaultValue = "stone")
    @Getter @Setter @Accessors(chain = true)
    private String material = "stone";

    /**
     * 粒子数量
     * <p>每次播放生成的粒子数量。数量越大性能开销越高。</p>
     */
    @ConfigField(value = "amount", defaultValue = "10")
    @Getter @Setter @Accessors(chain = true)
    private String amount = "10";

    /**
     * 水平扩散范围
     * <p>粒子在水平方向（X 和 Z 轴）上的随机扩散半径。
     * 值越大，粒子散布范围越广。</p>
     */
    @ConfigField(value = "spreadH", defaultValue = "0")
    @Getter @Setter @Accessors(chain = true)
    private String horizontalSpread = "0";

    /**
     * 垂直扩散范围
     * <p>粒子在垂直方向（Y 轴）上的随机扩散半径。
     * 值越大，粒子在垂直方向散布范围越广。</p>
     */
    @ConfigField(value = "spreadV", defaultValue = "0")
    @Getter @Setter @Accessors(chain = true)
    private String verticalSpread = "0";

    /**
     * 粒子速度
     * <p>粒子的初始移动速度。速度越大，粒子飞出越远。
     * 某些粒子类型（如 portal、spell）对速度参数敏感，会影响其效果表现。</p>
     */
    @ConfigField(value = "spd", defaultValue = "0")
    @Getter @Setter @Accessors(chain = true)
    private String speed = "0";

    /**
     * Y 轴偏移
     * <p>粒子在目标位置基础上，沿 Y 轴（垂直方向）的额外偏移量。
     * 正数向上偏移，负数向下偏移。</p>
     */
    @ConfigField(value = "offY", defaultValue = "0")
    @Getter @Setter @Accessors(chain = true)
    private String yOffset = "0";

    /**
     * 粒子渲染距离
     * <p>粒子能被玩家看到的最大距离（方块单位）。超过此距离的粒子将不会发送给玩家。
     * 值越大，能看到粒子的玩家范围越广，但性能开销也越大。</p>
     */
    @ConfigField(value = "viewDist", defaultValue = "128")
    @Getter @Setter @Accessors(chain = true)
    private String viewDistance = "128";

    /**
     * 粒子颜色
     * <p>自定义粒子的颜色。支持两种格式：</p>
     * <ul>
     *   <li>十六进制：<code>#RRGGBB</code>，如 <code>#FF00FF</code> 表示紫色</li>
     *   <li>RGB 分量：<code>R,G,B</code>，如 <code>255,0,255</code> 表示紫色</li>
     * </ul>
     * <p>注意：仅部分粒子类型支持颜色自定义，如 dust、reddust、entity_effect 等。</p>
     */
    @ConfigField(value = "color", defaultValue = "")
    @Getter @Setter @Accessors(chain = true)
    private String color = "";

    /**
     * 是否从原点发出
     * <p>若为 true，粒子从技能施法的原点位置（即技能触发时的原始位置）发出；
     * 若为 false，粒子从当前目标位置发出。</p>
     */
    @ConfigField(value = "fo", defaultValue = "false")
    @Getter @Setter @Accessors(chain = true)
    private boolean fromOrigin;

    /**
     * 是否使用定向行进
     * <p>若为 true，粒子将沿指定方向移动（使用 dir 参数或朝向目标方向），
     * 此时 hs/vs 扩散参数将被方向向量替代。</p>
     */
    @ConfigField(value = "directional", defaultValue = "false")
    @Getter @Setter @Accessors(chain = true)
    private boolean directional;

    /**
     * 是否反转粒子方向
     * <p>当 directional 为 true 时，若此参数为 true，则粒子的移动方向将被反转，
     * 即朝向相反方向移动。</p>
     */
    @ConfigField(value = "reverseDir", defaultValue = "false")
    @Getter @Setter @Accessors(chain = true)
    private boolean directionReversed;

    /**
     * 自定义粒子方向向量
     * 当 directional 为 true 时，通过 direction 参数指定粒子移动的方向向量。
     * 格式为三个以逗号分隔的数值：<code>x,y,z</code>。
     * 例如：<code>0,1,0</code> 表示粒子向上移动。</p>
     */
    @ConfigField(value = "direction", defaultValue = "")
    @Getter @Setter @Accessors(chain = true)
    private String direction = "";

    /**
     * 是否基于实体眼睛位置
     * <p>若为 true，粒子从目标的眼部高度（而非脚部位置）发出，
     * 适用于需要从目标头部或视线位置播放粒子的场景。</p>
     */
    @ConfigField(value = "eye", defaultValue = "false")
    @Getter @Setter @Accessors(chain = true)
    private boolean useEyeLocation;

    /**
     * 前向偏移
     * <p>粒子在目标面朝方向上的前向偏移量。
     * 正数表示向目标前方偏移，负数表示向目标后方偏移。
     * 当 directional 为 true 时此参数可能不起作用。</p>
     */
    @ConfigField(value = "offF", defaultValue = "0")
    @Getter @Setter @Accessors(chain = true)
    private String startForwardOffset = "0";

    /**
     * 侧向偏移
     * <p>粒子在目标左右方向上的侧向偏移量。
     * 正数表示向目标右侧偏移，负数表示向左侧偏移。
     * 当 directional 为 true 时此参数可能不起作用。</p>
     */
    @ConfigField(value = "offS", defaultValue = "0")
    @Getter @Setter @Accessors(chain = true)
    private String sideOffset = "0";

    /**
     * 固定偏航角（水平旋转角度）
     * <p>强制指定粒子的偏航角（Yaw），覆盖目标实体的当前朝向。
     * 默认值 -1111 表示使用目标实体的当前偏航角。
     * 取值范围：-180 到 180，0 表示正南方向。</p>
     */
    @ConfigField(value = "yaw", defaultValue = "-1111")
    @Getter @Setter @Accessors(chain = true)
    private float fixedYaw = -1111.0f;

    /**
     * 固定俯仰角（垂直旋转角度）
     * <p>强制指定粒子的俯仰角（Pitch），覆盖目标实体的当前俯仰角。
     * 默认值 -1111 表示使用目标实体的当前俯仰角。
     * 取值范围：-90 到 90，正数表示向下看。</p>
     */
    @ConfigField(value = "pitch", defaultValue = "-1111")
    @Getter @Setter @Accessors(chain = true)
    private float fixedPitch = -1111.0f;

    /**
     * 粒子大小
     * <p>粒子的显示尺寸缩放倍率。
     * 值越大粒子显示越大。仅部分粒子类型（如 dust、effect）支持大小调整。</p>
     */
    @ConfigField(value = "size", defaultValue = "1")
    @Getter @Setter @Accessors(chain = true)
    private String size = "1";

    private PlaceholderInt amountPlaceholder;
    private PlaceholderDouble horizontalSpreadPlaceholder;
    private PlaceholderDouble verticalSpreadPlaceholder;
    private PlaceholderDouble speedPlaceholder;
    private PlaceholderDouble yOffsetPlaceholder;
    private PlaceholderInt viewDistancePlaceholder;
    private PlaceholderString colorPlaceholder;
    private PlaceholderDouble startForwardOffsetPlaceholder;
    private PlaceholderDouble sideOffsetPlaceholder;
    private PlaceholderDouble sizePlaceholder;
    private PlaceholderDouble directionXPlaceholder;
    private PlaceholderDouble directionYPlaceholder;
    private PlaceholderDouble directionZPlaceholder;

    @Override
    public void init(SkillConfig config) {
        super.init(config);
        amountPlaceholder = PlaceholderManager.intValue(amount, 10);
        horizontalSpreadPlaceholder = PlaceholderManager.doubleValue(horizontalSpread, 0.0);
        verticalSpreadPlaceholder = PlaceholderManager.doubleValue(verticalSpread, 0.0);
        speedPlaceholder = PlaceholderManager.doubleValue(speed, 0.0);
        yOffsetPlaceholder = PlaceholderManager.doubleValue(yOffset, 0.0);
        viewDistancePlaceholder = PlaceholderManager.intValue(viewDistance, 128);
        colorPlaceholder = PlaceholderManager.string(color, "");
        startForwardOffsetPlaceholder = PlaceholderManager.doubleValue(startForwardOffset, 0.0);
        sideOffsetPlaceholder = PlaceholderManager.doubleValue(sideOffset, 0.0);
        sizePlaceholder = PlaceholderManager.doubleValue(size, 1.0);
        initDirectionPlaceholders();
    }

    @Override
    public void onCancelled(SkillExecution execution) {
    }

    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        Pos position = useEyeLocation ? entity.getPosition().add(0, entity.getEyeHeight(), 0) : entity.getPosition();
        play(execution, entity, position, true, null);
    }

    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        play(execution, null, position, true, null);
    }

    /**
     * 在指定坐标播放粒子，供组合粒子机制复用已解析的粒子配置和发送逻辑。
     *
     * @param execution 技能执行实例
     * @param target 当前实体目标，可为 null
     * @param position 已计算完成的粒子坐标
     * @param direction 定向粒子的固定方向，可为 null
     */
    protected void playAtPosition(SkillExecution execution, Entity target, Pos position, Vec direction) {
        play(execution, target, position, false, direction);
    }

    /**
     * 在指定实例中发送指定坐标的粒子，供跨 tick 的目标效果使用。
     *
     * @param execution 技能执行实例
     * @param target 当前实体目标，可为 null
     * @param position 已计算完成的粒子坐标
     * @param direction 定向粒子的固定方向，可为 null
     * @param instance 粒子所属实例
     */
    protected void playAtPosition(SkillExecution execution, Entity target, Pos position, Vec direction, Instance instance) {
        play(execution, target, position, false, direction, instance);
    }

    /**
     * 解析粒子的 Y 轴偏移量，供组合粒子机制复用。
     *
     * @param execution 技能执行实例
     * @param target 当前实体目标，可为 null
     * @return 解析后的 Y 轴偏移量
     */
    protected double getParticleYOffset(SkillExecution execution, Entity target) {
        return yOffsetPlaceholder.get(execution.getMetadata(), target);
    }

    /**
     * 判断播放粒子时是否自动应用通用 Y 轴偏移。
     *
     * @return 需要自动应用时返回 true
     */
    protected boolean appliesParticleYOffset() {
        return true;
    }

    /**
     * 获取粒子线等组合效果使用的施法起点。
     *
     * @param execution 技能执行实例
     * @return 施法者脚部或眼部坐标
     */
    protected Pos getCasterParticlePosition(SkillExecution execution) {
        Entity caster = execution.getMetadata().getCaster();
        return useEyeLocation ? caster.getPosition().add(0, caster.getEyeHeight(), 0) : caster.getPosition();
    }

    /**
     * 判断粒子效果是否从技能原点开始。
     *
     * @return 是否从技能原点开始
     */
    protected boolean usesOriginPosition() {
        return fromOrigin;
    }

    private void play(SkillExecution execution, Entity target, Pos targetPosition, boolean applyConfiguredOrigin, Vec directionOverride) {
        play(execution, target, targetPosition, applyConfiguredOrigin, directionOverride, null);
    }

    private void play(SkillExecution execution, Entity target, Pos targetPosition, boolean applyConfiguredOrigin,
                      Vec directionOverride, Instance instanceOverride) {
        Instance instance = instanceOverride != null
                ? instanceOverride
                : execution.getMetadata().getCaster().getInstance();
        if (instance == null) {
            MSLogger.warn("施法者不在实例中，无法播放粒子");
            return;
        }

        Pos startPosition = applyConfiguredOrigin && fromOrigin ? execution.getMetadata().getOriginPos() : targetPosition;
        if (startPosition == null) {
            startPosition = targetPosition;
        }
        if (applyConfiguredOrigin) {
            startPosition = applyOffsets(execution, target, startPosition);
        }

        String particleKey = normalizeParticleKey(particle);

        Particle particleType = createParticle(execution, target, particleKey);
        if (particleType == null) {
            return;
        }

        int particleAmount = getParticleAmount(execution, target);
        int radius = Math.max(0, viewDistancePlaceholder.get(execution.getMetadata(), target));
        float horizontalSpreadValue = horizontalSpreadPlaceholder.get(execution.getMetadata(), target).floatValue();
        float verticalSpreadValue = verticalSpreadPlaceholder.get(execution.getMetadata(), target).floatValue();
        float speedValue = speedPlaceholder.get(execution.getMetadata(), target).floatValue();
        Pos packetPosition = appliesParticleYOffset()
                ? startPosition.add(0, getParticleYOffset(execution, target), 0)
                : startPosition;
        float offsetX = horizontalSpreadValue;
        float offsetY = verticalSpreadValue;
        float offsetZ = horizontalSpreadValue;
        if (directional) {
            Vec directionVector = directionOverride == null
                    ? resolveDirection(execution, target, packetPosition, targetPosition)
                    : directionOverride;
            offsetX = (float) directionVector.x();
            offsetY = (float) directionVector.y();
            offsetZ = (float) directionVector.z();
        }

        ParticlePacket packet = new ParticlePacket(particleType, true, radius > 256,
                packetPosition.x(), packetPosition.y(), packetPosition.z(), offsetX, offsetY, offsetZ, speedValue, particleAmount);

        instance.getNearbyEntities(packetPosition, radius).stream()
                .filter(e -> e instanceof RPGPlayer && !e.isRemoved())
                .forEach(e -> ((RPGPlayer) e).sendPacket(packet));
    }

    private Particle createParticle(SkillExecution execution, Entity target, String particleKey) {
        Particle particleType = Particle.fromKey(particleKey);
        switch (particleType) {
            case null -> {
                MSLogger.warn("无法识别的原版粒子类型: {}", particleKey);
                return null;
            }
            case Particle.Block blockParticle -> {
                Block block = Block.fromKey(material);
                if (block == null) {
                    MSLogger.warn("无法识别的粒子方块材质: {}", material);
                    return null;
                }
                particleType = blockParticle.withBlock(block);
            }
            case Particle.Item itemParticle -> {
                Material itemMaterial = Material.fromKey(material);
                if (itemMaterial == null) {
                    MSLogger.warn("无法识别的粒子物品材质: {}", material);
                    return null;
                }
                particleType = itemParticle.withItem(ItemStack.of(itemMaterial));
            }
            default -> {
            }
        }

        Color particleColor = parseColor(colorPlaceholder.get(execution.getMetadata(), target));
        float particleSize = Math.max(0.01f, sizePlaceholder.get(execution.getMetadata(), target).floatValue());
        if (particleColor != null) {
            switch (particleType) {
                case Particle.Dust dustParticle ->
                        particleType = dustParticle.withProperties(particleColor, particleSize);
                case Particle.DustColorTransition transitionParticle ->
                        particleType = transitionParticle.withProperties(particleColor, particleColor, particleSize);
                case Particle.EntityEffect entityEffectParticle ->
                        particleType = entityEffectParticle.withColor(new AlphaColor(255, particleColor));
                case Particle.Effect effectParticle ->
                        particleType = effectParticle.withProperties(particleColor, particleSize);
                case Particle.Trail trailParticle -> particleType = trailParticle.withColor(particleColor);
                default -> MSLogger.warn("粒子 {} 不支持 color 参数", particleKey);
            }
        } else if (particleType instanceof Particle.Dust dustParticle) {
            particleType = dustParticle.withScale(particleSize);
        } else if (particleType instanceof Particle.DustColorTransition transitionParticle) {
            particleType = transitionParticle.withScale(particleSize);
        } else if (particleType instanceof Particle.Effect effectParticle) {
            particleType = effectParticle.withPower(particleSize);
        }
        return particleType;
    }

    /**
     * 解析本次粒子包包含的粒子数量，供组合粒子机制按需覆盖。
     *
     * @param execution 技能执行实例
     * @param target 当前实体目标，可为 null
     * @return 解析后的粒子数量
     */
    protected int getParticleAmount(SkillExecution execution, Entity target) {
        return Math.max(0, amountPlaceholder.get(execution.getMetadata(), target));
    }

    protected Pos applyOffsets(SkillExecution execution, Entity target, Pos position) {
        float yaw = fixedYaw == -1111.0f ? position.yaw() : fixedYaw;
        float pitch = fixedPitch == -1111.0f ? position.pitch() : fixedPitch;
        Vec forward = getDirectionVector(yaw, pitch);
        Vec side = new Vec(-Math.cos(Math.toRadians(yaw)), 0, -Math.sin(Math.toRadians(yaw)));
        double forwardOffset = startForwardOffsetPlaceholder.get(execution.getMetadata(), target);
        double sideOffsetValue = sideOffsetPlaceholder.get(execution.getMetadata(), target);
        return position.add(forward.mul(forwardOffset)).add(side.mul(sideOffsetValue)).withView(yaw, pitch);
    }

    private Vec resolveDirection(SkillExecution execution, Entity target, Pos startPosition, Pos targetPosition) {
        Vec directionVector;
        if (directionXPlaceholder != null) {
            directionVector = new Vec(
                    directionXPlaceholder.get(execution.getMetadata(), target),
                    directionYPlaceholder.get(execution.getMetadata(), target),
                    directionZPlaceholder.get(execution.getMetadata(), target)
            );
        } else {
            directionVector = new Vec(targetPosition.x() - startPosition.x(), targetPosition.y() - startPosition.y(), targetPosition.z() - startPosition.z());
        }
        return applyDirectionReversal(directionVector).normalize();
    }

    /**
     * 判断是否配置了固定的定向粒子方向。
     *
     * @return 已配置 direction 参数时返回 true
     */
    protected boolean hasConfiguredParticleDirection() {
        return directionXPlaceholder != null;
    }

    /**
     * 按反向配置处理定向粒子的方向向量。
     *
     * @param directionVector 原始方向向量
     * @return 已按配置反向或保持原样的方向向量
     */
    protected Vec applyDirectionReversal(Vec directionVector) {
        return directionReversed ? directionVector.neg() : directionVector;
    }

    private void initDirectionPlaceholders() {
        String[] values = direction.trim().split(",", -1);
        if (direction.isEmpty()) {
            return;
        }
        if (values.length != 3) {
            MSLogger.warn("direction 参数必须由三个以逗号分隔的数值组成: {}", direction);
            return;
        }
        directionXPlaceholder = PlaceholderManager.doubleValue(values[0].trim(), 0.0);
        directionYPlaceholder = PlaceholderManager.doubleValue(values[1].trim(), 0.0);
        directionZPlaceholder = PlaceholderManager.doubleValue(values[2].trim(), 0.0);
    }

    private String normalizeParticleKey(String key) {
        String normalizedKey = key.trim().toLowerCase(Locale.ROOT);
        return switch (normalizedKey) {
            case "reddust", "red_dust" -> "minecraft:dust";
            case "blockcrack", "block_crack", "blockdisplay", "block_display" -> "minecraft:block";
            case "itemcrack", "item_crack" -> "minecraft:item";
            default -> normalizeMinecraftKey(normalizedKey);
        };
    }

    private String normalizeMinecraftKey(String key) {
        String normalizedKey = key.trim().toLowerCase(Locale.ROOT);
        return normalizedKey.contains(":") ? normalizedKey : "minecraft:" + normalizedKey;
    }

    private Color parseColor(String rawColor) {
        String value = rawColor.trim();
        if (value.isEmpty()) {
            return null;
        }
        try {
            if (value.startsWith("#")) {
                value = value.substring(1);
                if (value.length() != 6) {
                    throw new IllegalArgumentException("颜色长度必须为 6");
                }
                return new Color(Integer.parseInt(value.substring(0, 2), 16), Integer.parseInt(value.substring(2, 4), 16),
                        Integer.parseInt(value.substring(4, 6), 16));
            }
            String[] components = value.split(",", -1);
            if (components.length != 3) {
                throw new IllegalArgumentException("颜色必须为 #RRGGBB 或 R,G,B");
            }
            return new Color(Integer.parseInt(components[0].trim()), Integer.parseInt(components[1].trim()),
                    Integer.parseInt(components[2].trim()));
        } catch (IllegalArgumentException exception) {
            MSLogger.warn("粒子颜色无效: {}", rawColor);
            return null;
        }
    }

    private Vec getDirectionVector(float yaw, float pitch) {
        double yawRadians = Math.toRadians(yaw);
        double pitchRadians = Math.toRadians(pitch);
        return new Vec(-Math.sin(yawRadians) * Math.cos(pitchRadians), -Math.sin(pitchRadians),
                Math.cos(yawRadians) * Math.cos(pitchRadians));
    }
}
