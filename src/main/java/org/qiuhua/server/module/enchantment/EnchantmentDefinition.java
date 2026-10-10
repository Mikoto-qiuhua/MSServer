package org.qiuhua.server.module.enchantment;

import lombok.Getter;
import net.minestom.server.event.trait.EntityEvent;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Source;
import org.graalvm.polyglot.Value;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.enchantment.IEnchantment;
import org.qiuhua.server.base.trigger.TriggerRegistry;
import org.qiuhua.server.base.trigger.TriggerType;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;

public class EnchantmentDefinition {

    /** 匹配 TriggerType(触发器[, 权重]) 并捕获全部注解参数。 */
    private static final Pattern TRIGGER_ANNOTATION_PATTERN =
            Pattern.compile("^\\s*//\\s*@TriggerType\\(([^)]+)\\)\\s*$");


    /** 脚本根目录，用于路径安全校验。 */
    private static final Path SCRIPT_BASE =
            Paths.get("enchantment/script").toAbsolutePath().normalize();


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
    private final List<String> description;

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
    @Getter
    private final List<TriggerRegistry.TriggerTemplate<EntityEvent>> triggerTemplates = new ArrayList<>();

    /**
     * 冲突的附魔列表
     */
    @Getter
    private final List<String> conflict;


    public EnchantmentDefinition(String enchantmentId, ConfigurationSection config) {
        this.enchantmentId = enchantmentId;
        this.maxLevel = config.getInt("maxLevel", 999);
        this.icon = config.getString("icon", "");
        this.description = config.getStringList("description");
        this.script = config.getString("script", "");
        this.conflict = config.getStringList("conflict");
        ConfigurationSection section = config.getConfigurationSection("enchantments");
        if(section != null) {
            parameters.putAll(section.toMap());
        }
        initTriggerTemplates();

    }


    /**
     * 初始化脚本触发器模板。
     */
    private void initTriggerTemplates() {
        String trimmedScript = script == null ? "" : script.trim();
        if (trimmedScript.isEmpty()) {
            MSLogger.warn("附魔 {} 未指定实现脚本", enchantmentId);
            return;
        }

        String fileName = trimmedScript.replace('\\', '/');
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".js")) {
            fileName += ".js";
        }

        Path target = SCRIPT_BASE.resolve(fileName).toAbsolutePath().normalize();
        if (!target.startsWith(SCRIPT_BASE)) {
            MSLogger.warn("附魔 {} 脚本路径非法: {}", enchantmentId, fileName);
            return;
        }

        Source source = JavaScript.precompileFile("enchantment/script/" + fileName);
        if (source == null) {
            MSLogger.warn("附魔 {} 脚本预编译失败: {}", enchantmentId, fileName);
            return;
        }

        List<JavaScript.AnnotatedParseResult> annotatedEntries = JavaScript.parseEntryPoint(source, TRIGGER_ANNOTATION_PATTERN);
        if (annotatedEntries.isEmpty()) {
            return;
        }

        for (JavaScript.AnnotatedParseResult entry : annotatedEntries) {
            ParsedTriggerAnnotation annotation =
                    parseTriggerAnnotation(entry.annotationValue(), fileName);
            if (annotation == null) {
                continue;
            }

            String functionName = entry.functionName();
            String templateId = "enchantment:" + enchantmentId + ":" + functionName;

            triggerTemplates.add(new TriggerRegistry.TriggerTemplate<>(
                    templateId,
                    annotation.triggerType(),
                    annotation.weight(),
                    event -> executeScriptFunction(source, functionName, event)
            ));
        }
    }


    /**
     * 每次事件触发时执行脚本函数。
     * <p>由于多线程下 {@link Context} 不可复用，这里每次新建 Context，
     * 因此必须重新 {@code eval(source)} 把函数注入到新 Context 中。</p>
     */
    private void executeScriptFunction(Source source, String functionName, EntityEvent event) {
        Integer level = null;
        if (event.getEntity() instanceof IEnchantment enchantment) {
            Integer value = enchantment.getEnchantmentMap().get(enchantmentId);
            if (value != null) {
                level = Math.min(value, maxLevel);
            }
        }

        try (Context context = JavaScript.createContext(null)) {
            context.eval(source);

            Value function = context.getBindings("js").getMember(functionName);
            if (function == null || !function.canExecute()) {
                MSLogger.warn("附魔 {} 脚本函数 {} 不存在或不可执行", enchantmentId, functionName);
                return;
            }

            function.execute(event, enchantmentId, level, parameters);
        } catch (Exception exception) {
            MSLogger.error("执行附魔 {} 脚本函数 {} 失败", enchantmentId, functionName, exception);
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

    public Map<String, Object> getParameters() {
        return new HashMap<>(parameters);
    }

}
