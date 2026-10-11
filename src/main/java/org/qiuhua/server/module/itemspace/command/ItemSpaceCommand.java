package org.qiuhua.server.module.itemspace.command;


import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.itemspace.ItemSpaceManager;
import org.qiuhua.server.module.itemspace.config.ItemSpaceFileConfig;
import org.qiuhua.server.module.itemspace.ui.ItemSpaceMainUi;
import org.qiuhua.server.module.player.RPGPlayer;


public class ItemSpaceCommand extends AbstractCommand {



    public ItemSpaceCommand() {
        super("ItemSpaceSystem", "space");
        addCommand(new Open(), "查看自身/指定玩家的物品空间");
        addCommand(new Create(), "为自身/指定玩家创建物品空间");
    }


    private static class Open extends Command {
        public Open() {
            super("open");
            setDefaultExecutor((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    ItemSpaceMainUi.open(rpgPlayer);
                }
            });
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                    if (targetPlayer == null) {
                        return;
                    }
                    ItemSpaceMainUi.open(rpgPlayer, targetPlayer);
                }
            },playerName);
        }
    }


    private static class Create extends Command{
        public Create(){
            super("create");
            ArgumentString configName = ArgumentType.String("configName");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            configName.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                ItemSpaceFileConfig.allItemSpaceConfig.keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry("\"" + key + "\""));
                });
            });

            addSyntax((sender, context) -> {
                String a = context.get(configName);
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if(!a.isEmpty() && targetPlayer != null){
                    ItemSpaceManager.createItemSpace(targetPlayer, a);
                }
            }, configName, playerName);

        }


    }







}
