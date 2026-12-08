package org.qiuhua.server.module.world.command;

import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.world.WorldManager;
import org.qiuhua.server.module.world.config.WorldFileConfig;
import org.qiuhua.server.module.world.ui.WorldMainUi;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.UUID;

public class WorldCommand extends AbstractCommand {



    public WorldCommand() {
        super("WorldSystem", "world");
        addCommand("ui", "显示世界管理界面", ((commandSender, commandContext) -> {
            if(commandSender instanceof RPGPlayer rpgPlayer){
                WorldMainUi.open(rpgPlayer);
            }
        }));
        addCommand(new Create(), "创建指定世界");
        addCommand(new Remove(), "移除指定世界");
        addCommand(new Tp(), "传送自身/指定玩家到指定世界");
    }


    private static class Tp extends Command{
        public Tp() {
            super("tp");
            ArgumentString dimensionName = ArgumentType.String("dimensionName");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            dimensionName.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                WorldManager.allWorldInstanceMap.values().forEach(abstractWorldInstance -> {
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(abstractWorldInstance.getDimensionName()));

                });
            });
            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer){
                    String a = context.get(dimensionName);
                    RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                    AbstractWorldInstance abstractWorldInstance = WorldManager.allWorldInstanceMap.values().stream().filter(world -> world.getDimensionName().equals(a)).findFirst().orElse(null);
                    if(abstractWorldInstance == null) return;
                    if (targetPlayer != null && targetPlayer.getPlayerState() != PlayerState.Ready) {
                        abstractWorldInstance.tp(targetPlayer);
                    }
                }
            }, dimensionName, playerName);
        }
    }

    private static class Create extends Command{
        public Create() {
            super("create");
            ArgumentString worldConfigId = ArgumentType.String("worldConfigId");
            worldConfigId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                WorldFileConfig.allWorldConfigData.keySet().forEach(key -> {
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });
            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    String string = context.get(worldConfigId);
                    WorldManager.createWorld(string);
                }
            }, worldConfigId);
        }
    }

    private static class Remove extends Command{
        public Remove() {
            super("remove");
            ArgumentString dimensionName = ArgumentType.String("dimensionName");

            dimensionName.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                WorldManager.allWorldInstanceMap.values().forEach(abstractWorldInstance -> {
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(abstractWorldInstance.getDimensionName()));

                });
            });
            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    String string = context.get(dimensionName);
                    WorldManager.remove(UUID.fromString(string));
                }
            }, dimensionName);
        }
    }








}
