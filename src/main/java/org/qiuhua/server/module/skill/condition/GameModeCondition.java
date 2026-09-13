package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 游戏模式条件
 * <p>
 * 检查施法者是否处于指定游戏模式。
 * 参数 gm 为游戏模式名称：
 * <ul>
 *   <li>gm=survival → 生存模式</li>
 *   <li>gm=creative → 创造模式</li>
 *   <li>gm=adventure → 冒险模式</li>
 *   <li>gm=spectator → 旁观模式</li>
 * </ul>
 * </p>
 *
 * <p>YAML 示例：</p>
 * <pre>
 * Conditions: "gameMode{gm=survival}"
 * </pre>
 *
 * <p>测试方式：用 /gamemode 呌令切换模式后释放技能</p>
 */
public class GameModeCondition implements IEntityCondition {

    /**
     * 期望的游戏模式名称
     * 支持 survival/creative/adventure/spectator
     */
    @ConfigField(value = "gm", defaultValue = "survival")
    @Getter @Setter
    private String gameModeName = "survival";

    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        if (!(entity instanceof Player player)) {
            return false;
        }

        GameMode expected = parseGameMode(gameModeName);
        if (expected == null) {
            return false;
        }

        return player.getGameMode() == expected;
    }

    /**
     * 将游戏模式名称解析为 GameMode 枚举
     *
     * @param name 游戏模式名称
     * @return 对应的 GameMode，无法识别时返回 null
     */
    private GameMode parseGameMode(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        return switch (name.toLowerCase().trim()) {
            case "survival", "s", "0" -> GameMode.SURVIVAL;
            case "creative", "c", "1" -> GameMode.CREATIVE;
            case "adventure", "a", "2" -> GameMode.ADVENTURE;
            case "spectator", "sp", "3" -> GameMode.SPECTATOR;
            default -> null;
        };
    }
}
