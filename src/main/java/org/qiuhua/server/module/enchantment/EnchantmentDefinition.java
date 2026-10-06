package org.qiuhua.server.module.enchantment;

import lombok.Getter;
import net.minestom.server.event.trait.EntityEvent;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Source;
import org.graalvm.polyglot.Value;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.trigger.TriggerRegistry;
import org.qiuhua.server.base.trigger.TriggerType;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class EnchantmentDefinition {

    /** 匹配 TriggerType(触发器[, 权重]) 并捕获全部注解参数。 */
    private static final Pattern TRIGGER_ANNOTATION_PATTERN =
            Pattern.compile("^\\s*//\\s*@TriggerType\\(([^)]+)\\)\\s*$");

    /**
     * 附魔的Id
     */
    @Getter
    private final String enchantmentId;

    /**
     * 附魔的最大等级
     */
    @Getter
    private final int maxLevel;

    /**
     * 附魔的图标
     */
    @Getter
    private final String icon;

    /**
     * 附魔的描述
     */
    @Getter
    private final List<String> description = new ArrayList<>();

    /**
     * 附魔关联的脚本文件名，相对于 enchantment/script 目录，可省略 .js 后缀。
     */
    @Getter
    private final String script;

    /**
     * 附魔的参数
     */
    private final Map<String, Object> parameters = new HashMap<>();

    /** 脚本中解析出的全部附魔触发器模板。 */
    private final List<TriggerRegistry.TriggerTemplate<EntityEvent>> triggerTemplates = new ArrayList<>();

    public EnchantmentDefinition(String enchantmentId, ConfigurationSection config) {
        this.enchantmentId = enchantmentId;
        this.maxLevel = config.getInt("maxLevel", 999);
        this.icon = config.getString("icon", "");
        this.description.addAll(config.getStringList("description"));
        this.script = config.getString("script", "");
        ConfigurationSection section = config.getConfigurationSection("enchantments");
        if(section != null) {
            parameters.putAll(section.toMap());
        }
        if(script == null || script.isEmpty()) {
            MSLogger.warn("附魔 {} 未指定实现脚本", enchantmentId);
        }else {
            String fileName = script.trim().replace('\\', '/');
            if (!fileName.endsWith(".js")) fileName += ".js";
            Source source = JavaScript.createFileSource("enchantment/script/" + fileName);
            List<JavaScript.AnnotatedParseResult> annotatedEntries = JavaScript.parseEntryPoint(source, TRIGGER_ANNOTATION_PATTERN);
            for (JavaScript.AnnotatedParseResult entry : annotatedEntries) {
                ParsedTriggerAnnotation annotation = parseTriggerAnnotation(entry.annotationValue(), fileName);
                if (annotation == null) {
                    continue;
                }
                String functionName = entry.functionName();
                String templateId = "enchantment:" + enchantmentId + ":" + functionName;
                triggerTemplates.add(new TriggerRegistry.TriggerTemplate<>(templateId, annotation.triggerType(), annotation.weight(), event -> {
                    Integer level = null;
                    if (event.getEntity() instanceof RPGPlayer rpgPlayer) {
                        level = rpgPlayer.getEnchantmentMap().get(enchantmentId);
                        if (level != null) {
                            level = Math.min(level, maxLevel);
                        }
                    }
                    try (Context context = JavaScript.createContext(null)) {
                        context.eval(source);
                        Value main = context.getBindings("js").getMember(functionName);
                        if (main != null && main.canExecute()) {
                            main.execute(event, enchantmentId, level, getParameters());
                        }
                    }
                }));
            }
        }
    }

    /**
     * 解析注解参数；旧版单参数写法继续使用默认权重 0。
     */
    @Nullable
    private ParsedTriggerAnnotation parseTriggerAnnotation(String annotationValue, String fileName) {
        String[] arguments = annotationValue.split(",", -1);
        if (arguments.length < 1 || arguments.length > 2) {
            MSLogger.error("附魔 {} 脚本 {} 的 TriggerType 注解格式错误，应为 TriggerType(触发器,权重): {}",
                    enchantmentId, fileName, annotationValue);
            return null;
        }

        TriggerType triggerType = TriggerType.parse(arguments[0].trim());
        if (triggerType == null) {
            MSLogger.error("附魔 {} 脚本 {} 的 TriggerType 注解包含未知触发器: {}",
                    enchantmentId, fileName, arguments[0].trim());
            return null;
        }

        int weight = 0;
        if (arguments.length == 2) {
            try {
                weight = Integer.parseInt(arguments[1].trim());
            } catch (NumberFormatException exception) {
                MSLogger.error("附魔 {} 脚本 {} 的 TriggerType 权重必须是整数: {}",
                        enchantmentId, fileName, arguments[1].trim());
                return null;
            }
        }
        return new ParsedTriggerAnnotation(triggerType, weight);
    }

    private record ParsedTriggerAnnotation(TriggerType triggerType, int weight) {
    }

    /**
     * 获取所有可注册的附魔触发器模板。
     */
    public List<TriggerRegistry.TriggerTemplate<EntityEvent>> getTriggerTemplates() {
        return List.copyOf(triggerTemplates);
    }

    /**
     * 保留旧单触发器 API，返回脚本中第一个有效模板。
     */
    @Nullable
    public TriggerRegistry.TriggerTemplate<EntityEvent> getTriggerTemplate() {
        return triggerTemplates.isEmpty() ? null : triggerTemplates.get(0);
    }

    public Map<String, Object> getParameters() {
        return new HashMap<>(parameters);
    }

}
