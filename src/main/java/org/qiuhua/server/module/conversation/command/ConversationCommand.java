package org.qiuhua.server.module.conversation.command;

import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.conversation.ConversationManager;
import org.qiuhua.server.module.player.RPGPlayer;


public class ConversationCommand extends AbstractCommand {



    public ConversationCommand() {
        super("ConversationSystem", "conversation");
        addCommand(new Open(), "为自身/指定玩家打开对话主题");
    }



    private static class Open extends Command {
        public Open() {
            super("open");
            ArgumentString conversationTheme = ArgumentType.String("theme");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            conversationTheme.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                ConversationManager.allConversationDataMap.keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry("\"" + key + "\""));
                });
            });

            addSyntax((sender, context) -> {
                String a = context.get(conversationTheme);
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if(!a.isEmpty() && targetPlayer != null){
                    ConversationManager.openConversationTheme(targetPlayer, a);
                }
            }, conversationTheme, playerName);
        }
    }

















}
