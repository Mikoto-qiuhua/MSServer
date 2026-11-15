package org.qiuhua.server.module.placeholder;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.attribute.Attribute;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.base.attribute.IAttribute;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.base.placeholder.PlaceholderResolver;
import org.qiuhua.server.module.combat.CombatData;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;

/**
 * 占位符全局管理器。
 */
public class PlaceholderManager {

    private static PlaceholderRegistry registry;
    private static PlaceholderParser parser;

    /**
     * 初始化内置占位符和解析器。
     */
    public static void init() {
        registry = new PlaceholderRegistry();

        createCasterPlaceholder();
        createTargetPlaceholder();
        createAttributePlaceholder();
        createVarPlaceholder();
        createRandomPlaceholder();
        createDungeonPlaceholder();


        parser = new PlaceholderParser(registry);
    }

    /**
     * 注册精确路径解析器。
     *
     * @param path 占位符路径
     * @param resolver 解析器
     */
    public static void registerExact(String path, PlaceholderResolver resolver) {
        registry.registerExact(path, resolver);
    }

    /**
     * 注册路径前缀解析器。
     *
     * @param prefix 路径前缀
     * @param resolver 解析器
     */
    public static void registerPrefix(String prefix, PlaceholderResolver resolver) {
        registry.registerPrefix(prefix, resolver);
    }


    /**
     * 使用技能元数据解析占位符和花括号内的数值表达式。
     *
     * @param metadata 技能元数据
     * @param target 当前目标，可为空
     * @param raw 原始文本
     * @return 解析后的文本
     */
    public static String parse(SkillMetadata metadata, @Nullable Entity target, String raw) {
        return parse(metadata.getCaster(), target, metadata.getPlaceholderVariables(), raw);
    }

    /**
     * 使用施法者、目标和变量解析占位符和花括号内的数值表达式。
     *
     * @param caster 施法者，可为空
     * @param target 当前目标，可为空
     * @param variables 变量，可为空
     * @param raw 原始文本
     * @return 解析后的文本
     */
    public static String parse(@Nullable Entity caster, @Nullable Entity target, Map<String, Object> variables, String raw) {
        return parser.parse(caster, target, variables == null ? Collections.emptyMap() : variables, raw);
    }

    /**
     * 创建字符串占位符配置。
     *
     * @param raw 原始配置
     * @param defaultValue 默认值
     * @return 预编译配置
     */
    public static PlaceholderString string(String raw, String defaultValue) {
        return PlaceholderString.of(raw, defaultValue);
    }

    /**
     * 创建双精度数值占位符配置。
     *
     * @param raw 原始配置
     * @param defaultValue 默认值
     * @return 预编译配置
     */
    public static PlaceholderDouble doubleValue(String raw, double defaultValue) {
        return PlaceholderDouble.of(raw, defaultValue);
    }

    /**
     * 创建整数占位符配置。
     *
     * @param raw 原始配置
     * @param defaultValue 默认值
     * @return 预编译配置
     */
    public static PlaceholderInt intValue(String raw, int defaultValue) {
        return PlaceholderInt.of(raw, defaultValue);
    }

    /**
     * 创建布尔占位符配置。
     *
     * @param raw 原始配置
     * @param defaultValue 默认值
     * @return 预编译配置
     */
    public static PlaceholderBoolean booleanValue(String raw, boolean defaultValue) {
        return PlaceholderBoolean.of(raw, defaultValue);
    }


    /**
     * 创建基础的施法者占位符
     */
    private static void createCasterPlaceholder(){
        //返还施法者的显示名
        registerExact("caster.display", ((caster, target, variables, placeholder) -> {
            if(caster instanceof RPGPlayer rpgPlayer){
                return PlaceholderResult.resolved(rpgPlayer.getUsername());
            }
            if(caster instanceof AbstractAiEntity aiEntity){
                return PlaceholderResult.resolved(aiEntity.getEntityName());
            }
            return PlaceholderResult.unresolved();
        }));
        //返还施法者的内部名
        registerExact("caster.monster", ((caster, target, variables, placeholder) -> {
            if(caster instanceof AbstractMonsterEntity<?> monster){
                return PlaceholderResult.resolved(monster.getMonsterId());
            }
            return PlaceholderResult.unresolved();
        }));
        //返还施法者的UUID
        registerExact("caster.uuid", ((caster, target, variables, placeholder) -> {
            if(caster == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(caster.getUuid().toString());
        }));
        //返还施法者的等级
        registerExact("caster.level", ((caster, target, variables, placeholder) -> {
            if(caster instanceof RPGPlayer rpgPlayer){
                return PlaceholderResult.resolved(String.valueOf(rpgPlayer.getLevel()));
            }
            if(caster instanceof AbstractMonsterEntity<?> monster){
                return PlaceholderResult.resolved(String.valueOf(monster.getLevel()));
            }
            return PlaceholderResult.unresolved();
        }));
        //返回施法者生命值
        registerExact("caster.hp", ((caster, target, variables, placeholder) -> {
            if(caster instanceof LivingEntity livingEntity){
                return PlaceholderResult.resolved(String.valueOf(livingEntity.getHealth()));
            }
            return PlaceholderResult.unresolved();
        }));
        //返还施法者的最大生命值
        registerExact("caster.mhp", ((caster, target, variables, placeholder) -> {
            if(caster instanceof LivingEntity livingEntity){
                return PlaceholderResult.resolved(String.valueOf(livingEntity.getAttribute(Attribute.MAX_HEALTH).getValue()));
            }
            return PlaceholderResult.unresolved();
        }));
        //返还施法者的生命值百分比
        registerExact("caster.php", ((caster, target, variables, placeholder) -> {
            if(caster instanceof LivingEntity livingEntity){
                double nowHealth = livingEntity.getHealth();
                double maxHealth = livingEntity.getAttribute(Attribute.MAX_HEALTH).getValue();

                return PlaceholderResult.resolved(String.valueOf(nowHealth / maxHealth));
            }
            return PlaceholderResult.unresolved();
        }));
        //返还施法者所在的世界名
        registerExact("caster.l.w", ((caster, target, variables, placeholder) -> {
            if(caster == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(caster.getInstance().getDimensionName());
        }));
        //返还施法者所在的x坐标
        registerExact("caster.l.x", ((caster, target, variables, placeholder) -> {
            if(caster == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(String.valueOf(caster.getPosition().x()));
        }));
        //返还施法者所在的y坐标
        registerExact("caster.l.y", ((caster, target, variables, placeholder) -> {
            if(caster == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(String.valueOf(caster.getPosition().y()));
        }));
        //返还施法者所在的z坐标
        registerExact("caster.l.z", ((caster, target, variables, placeholder) -> {
            if(caster == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(String.valueOf(caster.getPosition().z()));
        }));
    }

    /**
     * 创建基础的技能目标占位符
     */
    private static void createTargetPlaceholder(){
        //返还技能目的显示名
        registerExact("target.display", ((caster, target, variables, placeholder) -> {
            if(target instanceof RPGPlayer rpgPlayer){
                return PlaceholderResult.resolved(rpgPlayer.getUsername());
            }
            if(target instanceof AbstractAiEntity aiEntity){
                return PlaceholderResult.resolved(aiEntity.getEntityName());
            }
            return PlaceholderResult.unresolved();
        }));
        //返还技能目的内部名
        registerExact("target.monster", ((caster, target, variables, placeholder) -> {
            if(target instanceof AbstractMonsterEntity<?> monster){
                return PlaceholderResult.resolved(monster.getMonsterId());
            }
            return PlaceholderResult.unresolved();
        }));
        //返还技能目的UUID
        registerExact("target.uuid", ((caster, target, variables, placeholder) -> {
            if(target == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(target.getUuid().toString());
        }));
        //返还技能目的等级
        registerExact("target.level", ((caster, target, variables, placeholder) -> {
            if(target instanceof RPGPlayer rpgPlayer){
                return PlaceholderResult.resolved(String.valueOf(rpgPlayer.getLevel()));
            }
            if(target instanceof AbstractMonsterEntity<?> monster){
                return PlaceholderResult.resolved(String.valueOf(monster.getLevel()));
            }
            return PlaceholderResult.unresolved();
        }));
        //返回技能目生命值
        registerExact("target.hp", ((caster, target, variables, placeholder) -> {
            if(target instanceof LivingEntity livingEntity){
                return PlaceholderResult.resolved(String.valueOf(livingEntity.getHealth()));
            }
            return PlaceholderResult.unresolved();
        }));
        //返还技能目的最大生命值
        registerExact("target.mhp", ((caster, target, variables, placeholder) -> {
            if(target instanceof LivingEntity livingEntity){
                return PlaceholderResult.resolved(String.valueOf(livingEntity.getAttribute(Attribute.MAX_HEALTH).getValue()));
            }
            return PlaceholderResult.unresolved();
        }));
        //返还技能目的生命值百分比
        registerExact("target.php", ((caster, target, variables, placeholder) -> {
            if(target instanceof LivingEntity livingEntity){
                double nowHealth = livingEntity.getHealth();
                double maxHealth = livingEntity.getAttribute(Attribute.MAX_HEALTH).getValue();

                return PlaceholderResult.resolved(String.valueOf(nowHealth / maxHealth));
            }
            return PlaceholderResult.unresolved();
        }));
        //返还技能目所在的世界名
        registerExact("target.l.w", ((caster, target, variables, placeholder) -> {
            if(target == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(target.getInstance().getDimensionName());
        }));
        //返还技能目所在的x坐标
        registerExact("target.l.x", ((caster, target, variables, placeholder) -> {
            if(target == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(String.valueOf(target.getPosition().x()));
        }));
        //返还技能目所在的y坐标
        registerExact("target.l.y", ((caster, target, variables, placeholder) -> {
            if(target == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(String.valueOf(target.getPosition().y()));
        }));
        //返还技能目所在的z坐标
        registerExact("target.l.z", ((caster, target, variables, placeholder) -> {
            if(target == null) return PlaceholderResult.unresolved();
            return PlaceholderResult.resolved(String.valueOf(target.getPosition().z()));
        }));
    }

    /**
     * 创建属性占位符。
     */
    private static void createAttributePlaceholder() {
        registerPrefix("caster.attribute.", (caster, target, variables, placeholder) -> {
            if(caster instanceof IAttribute attribute) {
                String attributeKey = placeholder.path().substring("caster.attribute.".length());
                return PlaceholderResult.resolved(String.valueOf(attribute.getAttributeTotal(attributeKey)));
            }
            return PlaceholderResult.unresolved();
        });
        registerPrefix("target.attribute.", (caster, target, variables, placeholder) -> {
            if(target instanceof IAttribute attribute) {
                String attributeKey = placeholder.path().substring("target.attribute.".length());
                return PlaceholderResult.resolved(String.valueOf(attribute.getAttributeTotal(attributeKey)));
            }
            return PlaceholderResult.unresolved();
        });
    }

    /**
     * 创建随机数占位符。
     */
    private static void createRandomPlaceholder() {
        registerPrefix("random.float.", (caster, target, variables, placeholder) -> {
            String[] range = splitRandomRange(placeholder.path().substring("random.float.".length()));
            if (range == null) {
                return PlaceholderResult.unresolved();
            }
            try {
                double min = Double.parseDouble(range[0]);
                double max = Double.parseDouble(range[1]);
                if (!Double.isFinite(min) || !Double.isFinite(max) || min > max) {
                    return PlaceholderResult.unresolved();
                }
                double value = min == max ? min : ThreadLocalRandom.current().nextDouble(min, max);
                return PlaceholderResult.resolved(String.valueOf(value));
            } catch (NumberFormatException exception) {
                return PlaceholderResult.unresolved();
            }
        });
        registerPrefix("random.", (caster, target, variables, placeholder) -> {
            String[] range = splitRandomRange(placeholder.path().substring("random.".length()));
            if (range == null) {
                return PlaceholderResult.unresolved();
            }
            try {
                int min = Integer.parseInt(range[0]);
                int max = Integer.parseInt(range[1]);
                if (min > max) {
                    return PlaceholderResult.unresolved();
                }
                long value = ThreadLocalRandom.current().nextLong(min, (long) max + 1L);
                return PlaceholderResult.resolved(String.valueOf(value));
            } catch (NumberFormatException exception) {
                return PlaceholderResult.unresolved();
            }
        });
    }

    private static String[] splitRandomRange(String range) {
        int separator = range.indexOf("to");
        if (separator <= 0 || separator != range.lastIndexOf("to") || separator + 2 >= range.length()) {
            return null;
        }
        return new String[] {range.substring(0, separator), range.substring(separator + 2)};
    }

    /**
     * 创建地牢深度与队伍人数占位符。
     * 有实体时直接从实体读取；无实体或实体尚未挂载时从 variables["dungeon"] 读取。
     */
    private static void createDungeonPlaceholder() {
        // 地牢深度：从施法者/目标当前所在世界读取
        registerExact("caster.dungeon.depth",
                (caster, target, variables, placeholder) -> resolveDungeonDepth(caster));
        registerExact("target.dungeon.depth",
                (caster, target, variables, placeholder) -> resolveDungeonDepth(target));

        // 队伍人数：直接从实体自身的 PartyData 读取，不依赖实体所在世界
        registerExact("caster.dungeon.party-size",
                (caster, target, variables, placeholder) -> resolvePartySize(caster));
        registerExact("target.dungeon.party-size",
                (caster, target, variables, placeholder) -> resolvePartySize(target));

        // 无实体或实体尚未挂载的上下文（地牢生成组、怪物属性初始化、异步结算）从 variables["dungeon"] 读取
        registerExact("dungeon.depth",
                (caster, target, variables, placeholder) -> resolveDungeonDepthFromVariables(variables));
        registerExact("dungeon.party-size",
                (caster, target, variables, placeholder) -> resolveDungeonPartySizeFromVariables(variables));
    }

    /**
     * 从实体当前所在世界读取地牢深度。
     */
    private static PlaceholderResult resolveDungeonDepth(@Nullable Entity entity) {
        if (entity != null && entity.getInstance() instanceof DungeonWorldInstance dungeon) {
            return PlaceholderResult.resolved(String.valueOf(dungeon.getDepth()));
        }
        return PlaceholderResult.unresolved();
    }

    /**
     * 直接从实体自身的 PartyData 读取队伍人数；无队伍时按单人 1 处理。
     */
    private static PlaceholderResult resolvePartySize(@Nullable Entity entity) {
        if (entity instanceof RPGPlayer player) {
            PartyData party = player.getPartyData();
            return PlaceholderResult.resolved(String.valueOf(party == null ? 1 : party.getSize()));
        }
        return PlaceholderResult.unresolved();
    }

    private static PlaceholderResult resolveDungeonDepthFromVariables(Map<String, Object> variables) {
        if (variables.get("dungeon") instanceof DungeonWorldInstance dungeon) {
            return PlaceholderResult.resolved(String.valueOf(dungeon.getDepth()));
        }
        return PlaceholderResult.unresolved();
    }

    private static PlaceholderResult resolveDungeonPartySizeFromVariables(Map<String, Object> variables) {
        if (variables.get("dungeon") instanceof DungeonWorldInstance dungeon
                && dungeon.getPartyData() != null) {
            return PlaceholderResult.resolved(String.valueOf(dungeon.getPartyData().getSize()));
        }
        return PlaceholderResult.unresolved();
    }

    /**
     * 创建var占位符
     */
    private static void createVarPlaceholder(){
        //注册施法者var占位符
        registerPrefix("caster.var.", (caster, target, variables, placeholder) -> {
            String key = placeholder.path().substring("caster.var.".length());
            if(caster instanceof IMeta meta){
                Object value = meta.getMeta().get(key);
                return value == null ? PlaceholderResult.unresolved() : PlaceholderResult.resolved(String.valueOf(value));
            }
            return PlaceholderResult.unresolved();
        });
        //注册技能目标var占位符
        registerPrefix("target.var.", (caster, target, variables, placeholder) -> {
            String key = placeholder.path().substring("target.var.".length());
            if(target instanceof IMeta meta){
                Object value = meta.getMeta().get(key);
                return value == null ? PlaceholderResult.unresolved() : PlaceholderResult.resolved(String.valueOf(value));
            }
            return PlaceholderResult.unresolved();
        });
        //注册技能var占位符
        registerPrefix("skill.var.", (caster, target, variables, placeholder) -> {
            String key = placeholder.path().substring("skill.var.".length());
            Object value = variables.get(key);
            return value == null ? PlaceholderResult.unresolved() : PlaceholderResult.resolved(String.valueOf(value));
        });

        //返回当前技能的光环名称
        registerExact("skill.var.aura-name", (caster, target, variables, placeholder) -> {
            if(variables.get("aura") instanceof AbstractBuffEffect buff){
                return PlaceholderResult.resolved(buff.getId());
            }
            return PlaceholderResult.unresolved();
        });
        //返回当前技能的光环持续时间
        registerExact("skill.var.aura-duration", (caster, target, variables, placeholder) -> {
            if(variables.get("aura") instanceof AbstractBuffEffect buff){
                return PlaceholderResult.resolved(String.valueOf(buff.getRemainingTicks()));
            }
            return PlaceholderResult.unresolved();
        });
        //返回当前技能的光环层数
        registerExact("skill.var.aura-stacks", (caster, target, variables, placeholder) -> {
            if(variables.get("aura") instanceof AbstractBuffEffect buff){
                return PlaceholderResult.resolved(String.valueOf(buff.getStacks()));
            }
            return PlaceholderResult.unresolved();
        });

        //返回本次技能造成的伤害量
        registerExact("skill.var.damage-amount", (caster, target, variables, placeholder) -> {
            if(variables.get("event") instanceof CombatDamageCalculateEvent.End event){
                CombatData combatData = event.getCombatData();
                return PlaceholderResult.resolved(String.valueOf(event.getDamage()));
            }
            return PlaceholderResult.unresolved();
        });
        //返回本次技能造成的伤害的战斗机制组名称
        registerExact("skill.var.damage-combat", (caster, target, variables, placeholder) -> {
            if(variables.get("event") instanceof CombatDamageCalculateEvent.End event){
                CombatData combatData = event.getCombatData();
                return PlaceholderResult.resolved(combatData.getCombatConfigData().getCombatId());
            }
            return PlaceholderResult.unresolved();
        });
    }

}
