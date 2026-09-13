package org.qiuhua.server.module.party.command;

import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentBoolean;
import net.minestom.server.command.builder.arguments.ArgumentString;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.player.RPGPlayer;


public class PartyCommand extends AbstractCommand {



    public PartyCommand() {
        super("PartySystem", "party");
        addCommand("create", "创建队伍", ((commandSender, commandContext) -> {
            if(commandSender instanceof RPGPlayer rpgPlayer && rpgPlayer.getPartyData() == null){
                rpgPlayer.setPartyData(new PartyData(rpgPlayer));
            }
        }));

        addCommand("leave", "离开队伍", ((commandSender, commandContext) -> {
            if(commandSender instanceof RPGPlayer rpgPlayer && rpgPlayer.getPartyData() != null){
                rpgPlayer.getPartyData().leave(rpgPlayer);
            }
        }));

        addCommand("disband", "解散队伍", ((commandSender, commandContext) -> {
            if(commandSender instanceof RPGPlayer rpgPlayer && rpgPlayer.getPartyData() != null && rpgPlayer.getPartyData().getOwner() == rpgPlayer){
                rpgPlayer.getPartyData().disband();
            }
        }));

        addCommand(new Join(), "加入指定玩家所在的队伍");
        addCommand(new InviteJoin(), "邀请指定玩家加入队伍");
        addCommand(new Refuse(), "拒绝指定玩家的邀请");
        addCommand(new Vote(), "队伍投票");
    }


    private static class Vote extends Command {

        public Vote() {
            super("vote");
            ArgumentBoolean b = new ArgumentBoolean("boolean");
            b.setDefaultValue(true);

            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    if(rpgPlayer.getPartyData() == null) return;
                    PartyData partyData = rpgPlayer.getPartyData();
                    boolean a = context.get("boolean");
                    partyData.vote(rpgPlayer, a);
                }
            }, b);

        }


    }


    private static class Refuse extends Command {
        public Refuse() {
            super("refuse");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument(false);

            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                    if(targetPlayer != null && targetPlayer.getPartyData() != null){
                        targetPlayer.getPartyData().refuse(rpgPlayer);
                    }
                }
            }, playerName);
        }
    }

    private static class InviteJoin extends Command {
        public InviteJoin() {
            super("inviteJoin");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument(false);

            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                    if(targetPlayer != null && rpgPlayer.getPartyData() != null){
                        rpgPlayer.getPartyData().inviteJoin(targetPlayer);
                    }
                }
            }, playerName);
        }
    }


    private static class Join extends Command {
        public Join() {
            super("join");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument(false);

            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                    if(targetPlayer != null && targetPlayer.getPartyData() != null){
                        targetPlayer.getPartyData().join(rpgPlayer);
                    }
                }
            }, playerName);
        }
    }








}
