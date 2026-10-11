package org.qiuhua.server.base.command;


import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentEnum;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.*;
import org.qiuhua.server.Main;
import org.qiuhua.server.ServerStatus;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

public class ServerCommand extends AbstractCommand {


    public ServerCommand() {
        super("MSServer", "server");

        addCommand("status", "查看服务器性能状态", (commandSender, commandContext) ->
                commandSender.sendMessage(ServerStatus.getStatusComponent()));

        addCommand("stop", "关闭服务器", (commandSender, commandContext) -> {
            Main.getInstance().stop();
        });

        addCommand("test", "临时测试代码", (commandSender, commandContext) -> {
            if(commandSender instanceof RPGPlayer rpgPlayer){
                ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();
                arcartXPlayer.setAnimationPack("sword");
            }
        });
        addCommand(new reload(), "重载全部配置/指定配置");
        addCommand(new GameModeCommand(), "切换自身/指定玩家当前游戏模式");

    }



    private static class GameModeCommand extends Command {
        public GameModeCommand() {
            super("gamemode");
            ArgumentEnum<GameMode> gamemode = ArgumentType.Enum("mode", GameMode.class).setFormat(ArgumentEnum.Format.LOWER_CASED);
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();
            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null) {
                    return;
                }
                GameMode mode = context.get(gamemode);
                targetPlayer.setGameMode(mode);
                MSLogger.debug(targetPlayer, "游戏模式变更为 {}", mode);
            }, gamemode, playerName);
        }
    }


    private static class reload extends Command {
        public reload() {
            super("reload");
            setDefaultExecutor((sender, context) -> {
                ConfigManager.getAllConfig().values().forEach(IConfig::reload);
                MSLogger.info("重载 {} 个配置完成", ConfigManager.getAllConfig().size());
            });

            //这里创建子命令用于更新单个配置文件
            ArgumentString namespaceId = ArgumentType.String("namespaceId");
            namespaceId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                ConfigManager.getAllConfig().keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry("\"" + key + "\""));
                });
            });

            addSyntax((sender, context) -> {
                String string = context.get(namespaceId);
                if(string.contains(":")){
                    ConfigManager.reloadConfig(string);
                }else {
                    ConfigManager.reloadAllConfig(string);
                }
            },namespaceId);
        }
    }
}
