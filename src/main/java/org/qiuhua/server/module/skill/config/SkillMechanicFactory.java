package org.qiuhua.server.module.skill.config;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigMapper;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ISkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.base.skill.selector.IPosSelector;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.skill.mechanics.*;
import org.qiuhua.server.module.skill.mechanics.entity.*;
import org.qiuhua.server.module.skill.mechanics.particle.ParticleLineMechanic;
import org.qiuhua.server.module.skill.mechanics.particle.ParticleOrbitalMechanic;
import org.qiuhua.server.module.skill.mechanics.particle.ParticleRingMechanic;
import org.qiuhua.server.module.skill.mechanics.particle.ParticleSphereMechanic;
import org.qiuhua.server.module.skill.mechanics.particle.ParticlesMechanic;
import org.qiuhua.server.module.skill.mechanics.variable.SetVarMechanic;
import org.qiuhua.server.module.skill.skills.SkillFailureType;
import org.qiuhua.server.module.skill.selector.entity.CasterSelector;
import org.qiuhua.server.module.skill.selector.entity.EntitiesInConeSelector;
import org.qiuhua.server.module.skill.selector.entity.EntitiesInRadiusSelector;
import org.qiuhua.server.module.skill.selector.entity.EntitiesInRingNearOriginSelector;
import org.qiuhua.server.module.skill.selector.entity.EntitiesInRingSelector;
import org.qiuhua.server.module.skill.selector.entity.EntitiesInWorldSelector;
import org.qiuhua.server.module.skill.selector.entity.EntitiesNearOriginSelector;
import org.qiuhua.server.module.skill.selector.entity.LivingInLineSelector;
import org.qiuhua.server.module.skill.selector.entity.PlayersOnServerSelector;
import org.qiuhua.server.module.skill.selector.entity.SelfTargetEntitySelector;
import org.qiuhua.server.module.skill.selector.entity.TargetEntitySelector;
import org.qiuhua.server.module.skill.selector.entity.TriggerEntitySelector;
import org.qiuhua.server.module.skill.selector.position.CasterEyePosSelector;
import org.qiuhua.server.module.skill.selector.position.CasterPosSelector;
import org.qiuhua.server.module.skill.selector.position.ForwardPosSelector;
import org.qiuhua.server.module.skill.selector.position.MovePosSelector;
import org.qiuhua.server.module.skill.selector.position.OriginPosSelector;
import org.qiuhua.server.module.skill.selector.position.TargetPosSelector;
import org.qiuhua.server.module.skill.selector.position.TriggerPosSelector;
import org.qiuhua.server.utils.logger.MSLogger;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;

/**
 * 技能机制工厂
 * <p>
 * 根据技能ID查找对应的机制类，通过反射构建实例，
 * 并利用 @ConfigField 注解自动将参数 Map 填充到字段。
 * 同时通过类注册的方式按需构建目标选择器，每次调用都 new 新实例。
 * </p>
 */
public final class SkillMechanicFactory {

    /**
     * 技能ID到机制类的映射
     */
    private static final Map<String, Class<? extends ISkillMechanic>> mechanicClassMap = new HashMap<>();

    /**
     * 选择器ID到选择器类的映射
     * <p>
     * 与技能机制一样，注册的是类而非实例。
     * 每次构建时通过反射 new 新实例，并用 @ConfigField 注解自动填充参数。
     * 这样不同行的选择器可以有不同参数，互不干扰。
     * </p>
     */
    private static final Map<String, Class<? extends ISelector>> selectorClassMap = new HashMap<>();

    static {
        // 注册技能机制
        registerMechanic("delay", DelayMechanic.class);
        registerMechanic("look", LookMechanic.class);
        registerMechanic("stun", StunMechanic.class);
        registerMechanic("damage", DamageMechanic.class);
        registerMechanic("combatSnapshot", CombatSnapshotMechanic.class);
        registerMechanic("animation", AnimationMechanic.class);
        registerMechanic("state", ControllerStateMechanic.class);
        registerMechanic("message", MessageMechanic.class);
        registerMechanic("topmessage", TopMessageMechanic.class);
        registerMechanic("actionbarmessage", ActionBarMessageMechanic.class);
        registerMechanic("sound", SoundMechanic.class);
        registerMechanic("setVar", SetVarMechanic.class);
        registerMechanic("totem", TotemMechanic.class);
        registerMechanic("projectile", ProjectileMechanic.class);
        registerMechanic("skill", SkillMechanic.class);
        registerMechanic("randomskill", RandomSkillMechanic.class);
        registerMechanic("BedrockParticle", BedrockParticleMechanic.class);
        registerMechanic("ModelEffect", ModelEffectMechanic.class);
        registerMechanic("hammerEffect", HammerEffectMechanic.class);
        registerMechanic("particles", ParticlesMechanic.class);
        registerMechanic("particle", ParticlesMechanic.class);
        registerMechanic("particleline", ParticleLineMechanic.class);
        registerMechanic("particleorbital", ParticleOrbitalMechanic.class);
        registerMechanic("particlering", ParticleRingMechanic.class);
        registerMechanic("particlesphere", ParticleSphereMechanic.class);
        registerMechanic("lunge", LungeMechanic.class);
        registerMechanic("knockback", KnockbackMechanic.class);
        registerMechanic("cancelevent", CancelEventMechanic.class);
        registerMechanic("teleport", TeleportMechanic.class);
        registerMechanic("aura", AuraMechanic.class);
        registerMechanic("auraremove", AuraRemoveMechanic.class);
        registerMechanic("attributeBuff", AttributeBuffMechanic.class);
        registerMechanic("attributeBuffRemove", AttributeBuffRemoveMechanic.class);
        registerMechanic("gcd", GlobalCooldownMechanic.class);
        registerMechanic("RemoveModelEffectMechanic", RemoveModelEffectMechanic.class);
        registerMechanic("HideBone", HideBoneMechanic.class);
        registerMechanic("heal", HealMechanic.class);

        // 注册目标选择器
        registerSelector("caster", CasterSelector.class);
        registerSelector("selfTarget", SelfTargetEntitySelector.class);
        registerSelector("target", TargetEntitySelector.class);
        registerSelector("trigger", TriggerEntitySelector.class);
        registerSelector("casterPos", CasterPosSelector.class);
        registerSelector("eyePos", CasterEyePosSelector.class);
        registerSelector("targetPos", TargetPosSelector.class);
        registerSelector("triggerPos", TriggerPosSelector.class);
        registerSelector("origin", OriginPosSelector.class);
        registerSelector("forward", ForwardPosSelector.class);
        registerSelector("move", MovePosSelector.class);
        registerSelector("eir", EntitiesInRadiusSelector.class);
        registerSelector("world", EntitiesInWorldSelector.class);
        registerSelector("server", PlayersOnServerSelector.class);
        registerSelector("eirr", EntitiesInRingSelector.class);
        registerSelector("eic", EntitiesInConeSelector.class);
        registerSelector("eil", LivingInLineSelector.class);
        registerSelector("eno", EntitiesNearOriginSelector.class);
        registerSelector("erno", EntitiesInRingNearOriginSelector.class);
    }

    /**
     * 私有构造函数，工具类禁止实例化
     */
    private SkillMechanicFactory() {
    }

    /**
     * 注册一个技能机制
     *
     * @param skillId       技能ID（与 YAML 中的技能名对应）
     * @param mechanicClass 机制类
     */
    public static void registerMechanic(String skillId, Class<? extends ISkillMechanic> mechanicClass) {
        mechanicClassMap.put(skillId.toLowerCase(), mechanicClass);
        MSLogger.debug("注册技能机制: {} -> {}", skillId, mechanicClass.getSimpleName());
    }

    /**
     * 注册一个目标选择器
     * <p>
     * 与技能机制一样，注册的是类，每次构建时按需 new 新实例。
     * 选择器字段通过 @ConfigField 注解自动从参数 Map 中取值填充。
     * </p>
     *
     * @param selectorId    选择器ID（与 YAML 中的 @选择器名 对应）
     * @param selectorClass 选择器类
     */
    public static void registerSelector(String selectorId, Class<? extends ISelector> selectorClass) {
        selectorClassMap.put(selectorId.toLowerCase(), selectorClass);
        MSLogger.debug("注册目标选择器: {} -> {}", selectorId, selectorClass.getSimpleName());
    }

    /**
     * 根据 SkillConfig 构建一个技能机制实例
     *
     * @param config 技能配置
     * @return 构建好的技能机制实例，失败返回 null
     */
    public static ISkillMechanic buildMechanic(SkillConfig config) {
        if (config == null) {
            MSLogger.warn("SkillConfig 为空，无法构建技能机制");
            return null;
        }

        Class<? extends ISkillMechanic> mechanicClass = mechanicClassMap.get(config.getSkillId().toLowerCase());
        if (mechanicClass == null) {
            MSLogger.warn("未注册的技能机制: {}", config.getSkillId());
            return null;
        }

        try {
            ISkillMechanic mechanic;

            // 尝试使用接受 SkillConfig 的构造函数
            Constructor<?> skillConfigConstructor = findConstructor(mechanicClass, SkillConfig.class);
            if (skillConfigConstructor != null) {
                mechanic = (ISkillMechanic) skillConfigConstructor.newInstance(config);
            } else {
                // 使用无参构造函数 + 注解填充
                mechanic = buildWithAnnotation(mechanicClass, config);
            }

            // 设置选择器：每次按需 new 新实例，通过 ConfigMapper 自动填充参数
            if (mechanic instanceof AbstractSkillMechanic<?> abstractMechanic) {
                if (config.getSelectorId() != null) {
                    // 显式指定了选择器，按配置构建
                    ISelector selector = buildSelector(config.getSelectorId(), config.getSelectorParams());
                    if (selector != null) {
                        // 检查选择器类型与技能机制类型是否兼容
                        checkSelectorCompatibility(mechanic, selector, config.getSkillId(), config.getSelectorId());
                        // 转为原始类型调用 setSelector，绕过泛型通配符捕获限制
                        ((AbstractSkillMechanic) abstractMechanic).setSelector(selector);
                    }
                }
            }

            // 构建单行条件表达式并附加到机制上（条件存储在 AbstractSkillMechanic 内部）
            if (mechanic instanceof AbstractSkillMechanic<?> abstractMechanic
                    && config.getConditionExpression() != null) {
                abstractMechanic.setConditionExpression(config.getConditionExpression());
            }

            if (mechanic instanceof AbstractSkillMechanic<?> abstractMechanic) {
                abstractMechanic.setFailureType(parseFailureType(config.getFailureType()));
                abstractMechanic.init(config);
            }

            return mechanic;
        } catch (Exception e) {
            MSLogger.error("构建技能机制 {} 失败", e, config.getSkillId());
            return null;
        }
    }

    /**
     * 将配置中的失败类型解析为枚举，兼容下划线和大小写。
     *
     * @param value 失败类型文本
     * @return 解析后的失败类型，未配置或无法识别时返回 null
     */
    @Nullable
    private static SkillFailureType parseFailureType(String value) {
        if (value == null || value.isEmpty()) return null;
        String normalized = value.trim().replace('-', '_').replace(' ', '_').toUpperCase();
        try {
            return SkillFailureType.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            MSLogger.warn("未知的技能失败类型: {}", value);
            return null;
        }
    }

    /**
     * 使用无参构造 + @ConfigField 注解填充字段
     *
     * @param mechanicClass 机制类
     * @param config        技能配置
     * @return 构建好的实例
     */
    private static ISkillMechanic buildWithAnnotation(Class<? extends ISkillMechanic> mechanicClass, SkillConfig config) throws Exception {
        Map<String, Object> paramsAsObject = new HashMap<>(config.getParams());
        return ConfigMapper.mapToClass(paramsAsObject, mechanicClass);
    }

    /**
     * 查找指定参数类型的构造函数
     *
     * @param clazz      目标类
     * @param paramTypes 参数类型
     * @return 匹配的构造函数，未找到返回 null
     */
    private static Constructor<?> findConstructor(Class<?> clazz, Class<?>... paramTypes) {
        try {
            return clazz.getDeclaredConstructor(paramTypes);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /**
     * 将选择器字符串直接解析为目标选择器实例
     * <p>
     * 支持格式：Caster、@Caster、PIR{r=10}、@PIR{r=10;l=3}
     * 与 {@link SkillLineParser#parse(String)} 中的选择器部分解析逻辑保持一致。
     * 每次调用都通过反射 new 新实例，不同选择器之间互不干扰。
     * </p>
     *
     * @param selectorString 选择器字符串，可带或不带 @ 前缀
     * @return 选择器实例，解析失败返回 null
     */
    @Nullable
    public static ISelector parseSelector(String selectorString) {
        if (selectorString == null || selectorString.trim().isEmpty()) {
            MSLogger.warn("选择器字符串为空，跳过解析");
            return null;
        }

        String text = selectorString.trim();
        int index = 0;

        // 跳过可选的 @ 前缀
        if (text.charAt(index) == '@') {
            index++;
        }

        // 读取选择器ID（字母、数字、下划线）
        int selectorEnd = index;
        while (selectorEnd < text.length()
                && (Character.isLetterOrDigit(text.charAt(selectorEnd)) || text.charAt(selectorEnd) == '_')) {
            selectorEnd++;
        }
        if (selectorEnd == index) {
            MSLogger.warn("选择器格式错误，无法识别选择器ID: {}", selectorString);
            return null;
        }
        String selectorId = text.substring(index, selectorEnd);

        // 读取选择器参数
        Map<String, String> params = new HashMap<>();
        index = selectorEnd;
        while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
            index++;
        }
        if (index < text.length() && text.charAt(index) == '{') {
            // 解析成对的大括号内容
            int depth = 0;
            boolean inQuote = false;
            char quoteChar = '\0';
            boolean escaped = false;
            for (int i = index; i < text.length(); i++) {
                char c = text.charAt(i);
                if (inQuote) {
                    if (escaped) {
                        escaped = false;
                    } else if (c == '\\') {
                        escaped = true;
                    } else if (c == quoteChar) {
                        inQuote = false;
                    }
                    continue;
                }
                if (c == '"' || c == '\'') {
                    inQuote = true;
                    quoteChar = c;
                } else if (c == '{') {
                    depth++;
                } else if (c == '}' && --depth == 0) {
                    String paramsStr = text.substring(index + 1, i);
                    params = SkillLineParser.parseParams(paramsStr);
                    break;
                }
            }
            if (depth > 0) {
                MSLogger.warn("选择器参数括号未闭合: {}", selectorString);
            }
        }

        return buildSelector(selectorId, params);
    }

    /**
     * 构建目标选择器
     * <p>
     * 与技能机制一样，每次调用都通过反射 new 新实例，
     * 并通过 ConfigMapper 将参数 Map 自动填充到 @ConfigField 注解的字段上。
     * 这样不同行的选择器可以有不同参数（如 f=2 vs f=5），互不干扰。
     * </p>
     *
     * @param selectorId 选择器ID
     * @param params     选择器参数
     * @return 选择器实例，失败返回 null
     */
    private static ISelector buildSelector(String selectorId, Map<String, String> params) {
        Class<? extends ISelector> selectorClass = selectorClassMap.get(selectorId.toLowerCase());
        if (selectorClass == null) {
            MSLogger.warn("未注册的目标选择器: {}", selectorId);
            return null;
        }

        try {
            Map<String, Object> paramsAsObject = new HashMap<>(params);
            ISelector selector = ConfigMapper.mapToClass(paramsAsObject, selectorClass);
            selector.init();
            return selector;
        } catch (Exception e) {
            MSLogger.error("构建目标选择器 {} 失败", e, selectorId);
            return null;
        }
    }

    /**
     * 检查选择器类型与技能机制类型是否兼容
     * <p>
     * 技能机制通过 {@link ITargetedEntitySkill} 和 {@link ITargetedPosSkill} 接口声明
     * 自己需要的目标类型。选择器必须与机制声明的类型匹配，否则该行技能将静默失效。
     * 此方法在构建时检查并输出警告日志，帮助开发者发现配置错误。
     * </p>
     *
     * @param mechanic   技能机制实例
     * @param selector   目标选择器实例
     * @param skillId    技能ID（用于日志）
     * @param selectorId 选择器ID（用于日志）
     */
    private static void checkSelectorCompatibility(ISkillMechanic mechanic, ISelector selector, String skillId, String selectorId) {
        boolean isEntitySkill = mechanic instanceof ITargetedEntitySkill;
        boolean isPosSkill = mechanic instanceof ITargetedPosSkill;
        boolean isEntitySelector = selector instanceof IEntitySelector;
        boolean isPosSelector = selector instanceof IPosSelector;

        // 机制需要实体目标，但选择器返回的是位置 → 不兼容
        if (isEntitySkill && !isPosSkill && !isEntitySelector) {
            MSLogger.warn("技能 {} 的选择器 {} 返回位置目标，但机制 {} 需要实体目标，该行技能将不会执行",
                    skillId, selectorId, mechanic.getClass().getSimpleName());
            return;
        }

        // 机制需要位置目标，但选择器返回的是实体 → 不兼容
        if (isPosSkill && !isEntitySkill && !isPosSelector) {
            MSLogger.warn("技能 {} 的选择器 {} 返回实体目标，但机制 {} 需要位置目标，该行技能将不会执行",
                    skillId, selectorId, mechanic.getClass().getSimpleName());
            return;
        }

    }
}
