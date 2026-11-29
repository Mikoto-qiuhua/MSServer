package org.qiuhua.server.module.player.command;

import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.config.LevelConfig;
import org.qiuhua.server.module.player.config.PlayerConfig;


public class PlayerCommand extends AbstractCommand {


    public PlayerCommand() {
        super("PlayerSystem", "player");
        addCommand(new Exp(), "增加自身/指定玩家经验");
    }

    private static class Exp extends Command{
        public Exp() {
            super("exp");
            ArgumentInteger expValue = ArgumentType.Integer("expValue");
            ArgumentString levelId= ArgumentType.String("levelId");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            expValue.setDefaultValue(1);
            levelId.setDefaultValue(PlayerConfig.mainLevel);
            expValue.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                suggestion.addEntry(new SuggestionEntry("1"));
                suggestion.addEntry(new SuggestionEntry("10"));
                suggestion.addEntry(new SuggestionEntry("100"));
            });

            levelId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                LevelConfig.definitions.keySet().forEach(key -> {
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });

            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null) {
                    return;
                }
                Integer exp = context.get(expValue);
                String level = context.get(levelId);
                targetPlayer.addExp(level, exp);
            }, expValue, levelId, playerName);
        }
    }

}
