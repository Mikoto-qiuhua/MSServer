package org.qiuhua.server.module.quest.command;


import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.QuestManager;


public class QuestCommand extends AbstractCommand {



    public QuestCommand() {
        super("QuestSystem", "quest");
        addCommand(new Accept(), "自身/指定玩家接受任务");
        addCommand(new Fail(), "设置自身/指定玩家任务失败");
        addCommand(new Restart(), "重置自身/指定玩家任务");
        addCommand(new Complete(), "完成自身/指定玩家任务");
        addCommand(new Cancelled(), "取消自身/指定玩家任务");
        addCommand(new Info(), "查看自身/指定玩家任务信息");
    }



    private static class Accept extends Command{
        public Accept(){
            super("accept");
            ArgumentString questId = ArgumentType.String("questId");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            questId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                QuestManager.questTemplate.keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry("\"" + key + "\""));
                });
            });

            addSyntax((sender, context) -> {
                String a = context.get(questId);
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if(!a.isEmpty() && targetPlayer != null){
                    QuestManager.acceptQuest(a, targetPlayer);
                }
            }, questId, playerName);
        }
    }

    private static class Fail extends Command{
        public Fail(){
            super("fail");
            ArgumentString questId = ArgumentType.String("questId");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            questId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                QuestManager.questTemplate.keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry("\"" + key + "\""));
                });
            });

            addSyntax((sender, context) -> {
                String a = context.get(questId);
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if(!a.isEmpty() && targetPlayer != null){
                    QuestManager.failQuest(a, targetPlayer);
                }
            }, questId, playerName);
        }
    }

    private static class Restart extends Command{
        public Restart(){
            super("restart");
            ArgumentString questId = ArgumentType.String("questId");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            questId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                QuestManager.questTemplate.keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry("\"" + key + "\""));
                });
            });

            addSyntax((sender, context) -> {
                String a = context.get(questId);
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if(!a.isEmpty() && targetPlayer != null){
                    QuestManager.restartQuest(a, targetPlayer);
                }
            }, questId, playerName);
        }
    }

    private static class Complete extends Command{
        public Complete(){
            super("complete");
            ArgumentString questId = ArgumentType.String("questId");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            questId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                QuestManager.questTemplate.keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry("\"" + key + "\""));
                });
            });

            addSyntax((sender, context) -> {
                String a = context.get(questId);
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if(!a.isEmpty() && targetPlayer != null){
                    QuestManager.completeQuest(a, targetPlayer);
                }
            }, questId, playerName);
        }
    }

    private static class Cancelled extends Command{
        public Cancelled(){
            super("cancelled");
            ArgumentString questId = ArgumentType.String("questId");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            questId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                QuestManager.questTemplate.keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry("\"" + key + "\""));
                });
            });

            addSyntax((sender, context) -> {
                String a = context.get(questId);
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if(!a.isEmpty() && targetPlayer != null){
                    QuestManager.cancelledQuest(a, targetPlayer);
                }
            }, questId, playerName);
        }
    }

    private static class Info extends Command{
        public Info(){
            super("info");
            ArgumentString questId = ArgumentType.String("questId");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            questId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                QuestManager.questTemplate.keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry("\"" + key + "\""));
                });
            });

            addSyntax((sender, context) -> {
                String a = context.get(questId);
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if(!a.isEmpty() && targetPlayer != null){
                    QuestManager.getQuestInfo(a, targetPlayer).forEach(sender::sendMessage);
                }
            }, questId, playerName);
        }
    }

}
