package org.qiuhua.server.test;

import com.ezylang.evalex.data.EvaluationValue;
import org.qiuhua.server.module.attribute.AttributeDataConfig;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.attribute.AttributeNBTData;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.utils.script.evalex.EvalExUtil;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * EvalEx 迁移占位符方案的固定验证入口。
 */
public class test {

    private static final Logger LOGGER = Logger.getLogger("verification");
    private static int passed;
    private static int failed;

    public static void main(String[] args) throws Exception {
        PlaceholderManager.init();

        verifyEvalExUtil();
        verifyPlaceholderDouble();
        verifyPlaceholderParser();
        verifyPlaceholderManager();
        verifyAttributeManager();

        LOGGER.info("验证完成: passed=" + passed + ", failed=" + failed);
        if (failed > 0) {
            throw new IllegalStateException("存在 " + failed + " 个验证失败项");
        }
    }

    private static void verifyEvalExUtil() {
        EvaluationValue number = EvalExUtil.evalEvalEx("1 + 2", Map.of());
        check("EvalExUtil 数值结果", number.isNumberValue() && number.getNumberValue().doubleValue() == 3.0,
                number);

        check("EvalExUtil 空公式返回 NULL", EvalExUtil.evalEvalEx("", Map.of()).isNullValue(), "empty");

        check("EvalExUtil 非法公式返回 NULL", EvalExUtil.evalEvalEx("bad +", Map.of()).isNullValue(), "bad +");

        Map<String, Object> nullVariable = new HashMap<>();
        nullVariable.put("a", null);
        check("EvalExUtil 空变量返回 NULL",
                EvalExUtil.evalEvalEx("a + 1", nullVariable).isNullValue(), "a=null");
    }

    private static void verifyPlaceholderDouble() {
        PlaceholderDouble staticValue = PlaceholderManager.doubleValue("2.9", 0.0);
        check("PlaceholderDouble 静态值", staticValue.get(null, null, Map.of()) == 2.9, staticValue);

        PlaceholderDouble nullRaw = PlaceholderManager.doubleValue(null, 5.0);
        check("PlaceholderDouble null 配置", nullRaw.get(null, null, Map.of()) == 5.0, nullRaw);

        PlaceholderDouble blankRaw = PlaceholderManager.doubleValue("  ", 6.0);
        check("PlaceholderDouble 空白配置", blankRaw.get(null, null, Map.of()) == 6.0, blankRaw);

        PlaceholderDouble braceExpression = PlaceholderManager.doubleValue("{1 + 2}", Double.NaN);
        check("PlaceholderDouble 花括号表达式",
                braceExpression.get(null, null, Map.of()) == 3.0, braceExpression);

        PlaceholderDouble random = PlaceholderManager.doubleValue("<random.7to7>", Double.NaN);
        check("PlaceholderDouble 随机占位符", random.get(null, null, Map.of()) == 7.0, random);

        PlaceholderDouble removedFunction = PlaceholderManager.doubleValue("RAND_INT(1, 1)", 4.0);
        check("PlaceholderDouble 已移除 RAND_INT",
                removedFunction.get(null, null, Map.of()) == 4.0, removedFunction);

        PlaceholderDouble invalid = PlaceholderManager.doubleValue("bad +", 4.0);
        check("PlaceholderDouble 非法公式回退默认值",
                invalid.get(null, null, Map.of()) == 4.0, invalid);

        PlaceholderDouble unresolved = PlaceholderManager.doubleValue("<dungeon.depth>", 7.0);
        check("PlaceholderDouble 未解析占位符回退默认值",
                unresolved.get(null, null, Map.of()) == 7.0, unresolved);

        PlaceholderDouble nested = PlaceholderManager.doubleValue("{<foo> + 1}", Double.NaN);
        check("PlaceholderDouble 占位符与表达式组合",
                nested.get(null, null, Map.of("foo", 4)) == 5.0, nested);
    }

    private static void verifyPlaceholderParser() {
        String parsed = PlaceholderManager.parse(null, null, Map.of("dungeon_depth", 2),
                "3 + <dungeon_depth>");
        check("PlaceholderParser 变量键回退", "3 + 2".equals(parsed), parsed);

        PlaceholderDouble randomInBraces = PlaceholderManager.doubleValue("{<random.9to9>}", Double.NaN);
        check("PlaceholderParser 花括号内随机占位符",
                randomInBraces.get(null, null, Map.of()) == 9.0, randomInBraces);

        String unresolved = PlaceholderManager.parse(null, null, Map.of(), "3 + <dungeon.depth>");
        check("PlaceholderParser 保留未解析占位符",
                "3 + <dungeon.depth>".equals(unresolved), unresolved);
    }

    private static void verifyPlaceholderManager() {
        var intValue = PlaceholderManager.intValue("2.9", 0);
        check("PlaceholderInt 向零截断",
                intValue.get(null, null, Map.of()) == 2.0, intValue);

        String casterFallback = String.valueOf(PlaceholderManager.parse(null, null, Map.of(), "<caster.level>"));
        check("PlaceholderManager 空施法者保留占位符",
                "<caster.level>".equals(casterFallback), casterFallback);
    }

    private static void verifyAttributeManager() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                生命值:
                  read_pattern: Default
                """);
        ConfigurationSection section = config.getConfigurationSection("生命值");
        AttributeManager.register("生命值", new AttributeDataConfig(section, "生命值"));

        AttributeNBTData formula = AttributeManager.getAttributeNBTData(
                "生命值:{1 + 2}", null, Map.of());
        check("AttributeManager 花括号公式",
                formula != null && formula.getAmount() == 3.0, formula);

        AttributeNBTData placeholderFormula = AttributeManager.getAttributeNBTData(
                "生命值:<foo> + 1", null, Map.of("foo", 4));
        check("AttributeManager 占位符公式",
                placeholderFormula != null && placeholderFormula.getAmount() == 5.0,
                placeholderFormula);

        AttributeNBTData percent = AttributeManager.getAttributeNBTData(
                "生命值:5%", null, Map.of());
        check("AttributeManager 百分比",
                percent != null && percent.getAmount() == 0.05, percent);

        AttributeNBTData invalid = AttributeManager.getAttributeNBTData(
                "生命值:abc", null, Map.of());
        check("AttributeManager 非法数字返回 null", invalid == null, invalid);
    }

    private static void check(String name, boolean condition, Object actual) {
        if (condition) {
            passed++;
            LOGGER.info("[PASS] " + name + " -> " + actual);
        } else {
            failed++;
            LOGGER.severe("[FAIL] " + name + " -> " + actual);
        }
    }
}
