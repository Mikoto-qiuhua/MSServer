package org.qiuhua.server.module.relic;

import java.util.HashMap;
import java.util.Map;

import org.graalvm.polyglot.Source;
import org.qiuhua.server.module.skill.trigger.TriggerType;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

/**
 * 遗物效果配置加载器。
 * <p>读取 {@code relic} 资源目录下全部 yml，顶层 key 即效果 id，
 * 内含 {@code trigger}（触发类型名）、{@code description} 与 {@code js}（行内 JS 匿名函数）。</p>
 */
public final class RelicConfigLoader {

    private RelicConfigLoader() {
    }

    /**
     * 加载遗物目录下全部效果定义。
     *
     * @return 效果 id → 定义
     */
    public static Map<String, RelicDefinition> load() {
        Map<String, RelicDefinition> result = new HashMap<>();
        Map<String, YamlConfiguration> files = FileUtils.loadFiles("relic");
        files.forEach((fileName, config) -> {
            for (String key : config.getKeys(false)) {
                ConfigurationSection section = config.getConfigurationSection(key);
                if (section == null) {
                    continue;
                }
                TriggerType type = TriggerType.parse(section.getString("trigger", ""));
                if (type == null) {
                    MSLogger.warn("遗物效果 {} 的 trigger 无效,跳过", key);
                    continue;
                }
                String js = section.getString("js", "");
                if (js.isEmpty()) {
                    MSLogger.warn("遗物效果 {} 缺少 js,跳过", key);
                    continue;
                }
                Source source;
                try {
                    source = JavaScript.createInlineSource(js, "relic:" + key);
                } catch (IllegalArgumentException exception) {
                    MSLogger.error("遗物效果 {} 的 js 编译失败,跳过", exception, key);
                    continue;
                }
                RelicDefinition definition = new RelicDefinition(key, type,
                        section.getStringList("description"), source);
                if (result.putIfAbsent(key, definition) != null) {
                    MSLogger.warn("出现重名遗物效果 {} 请注意修改,本次将越过该配置", key);
                }
            }
        });
        return result;
    }
}