package org.qiuhua.server.module.player.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.base.transaction.AssetOperation;
import org.qiuhua.server.module.player.config.CurrencyConfig;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.Map;

/**
 * 查询和管理在线玩家的货币余额。
 */
public class CurrencyCommand extends AbstractCommand {

    public CurrencyCommand() {
        super("CurrencySystem", "currency");
        addCommand(new Info(), "查看自身/指定玩家的全部货币余额");
        addCommand(new Give(), "给自身/指定玩家发放货币");
        addCommand(new Take(), "扣除自身/指定玩家的货币");
        addCommand(new Set(), "设置自身/指定玩家的货币余额");
    }

    private static class Info extends Command {

        private Info() {
            super("info");
            ArgumentString playerName = createPlayerNameArgument();
            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null) {
                    return;
                }
                sender.sendMessage(createStatus(targetPlayer));
            }, playerName);
        }
    }

    private static class Give extends Command {

        private Give() {
            super("give");
            ArgumentString currencyId = new ArgumentString("currencyId");
            ArgumentInteger amount = ArgumentType.Integer("amount");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            amount.setDefaultValue(1);
            currencyId.setSuggestionCallback((sender, context, suggestion)->{
                CurrencyConfig.definitions.keySet().forEach(key ->{
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });

            amount.setSuggestionCallback((sender, context, suggestion)->{
                suggestion.addEntry(new SuggestionEntry("1"));
            });

            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null || targetPlayer.getPlayerState() != PlayerState.Ready) {
                    return;
                }
                targetPlayer.getCurrencyData().deposit(context.get(currencyId), context.get(amount), AssetOperation.ADMIN);
            }, currencyId, amount, playerName);
        }
    }

    private static class Take extends Command {

        private Take() {
            super("take");
            ArgumentString currencyId = new ArgumentString("currencyId");
            ArgumentInteger amount = ArgumentType.Integer("amount");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            amount.setDefaultValue(1);
            currencyId.setSuggestionCallback((sender, context, suggestion)->{
                CurrencyConfig.definitions.keySet().forEach(key ->{
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });

            amount.setSuggestionCallback((sender, context, suggestion)->{
                suggestion.addEntry(new SuggestionEntry("1"));
            });

            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null || targetPlayer.getPlayerState() != PlayerState.Ready) {
                    return;
                }
                targetPlayer.getCurrencyData().withdraw(context.get(currencyId), context.get(amount), AssetOperation.ADMIN);
            }, currencyId, amount, playerName);
        }
    }


    private static class Set extends Command {

        private Set() {
            super("set");
            ArgumentString currencyId = new ArgumentString("currencyId");
            ArgumentInteger amount = ArgumentType.Integer("amount");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            amount.setDefaultValue(1);
            currencyId.setSuggestionCallback((sender, context, suggestion)->{
                CurrencyConfig.definitions.keySet().forEach(key ->{
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });

            amount.setSuggestionCallback((sender, context, suggestion)->{
                suggestion.addEntry(new SuggestionEntry("1"));
            });

            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null || targetPlayer.getPlayerState() != PlayerState.Ready) {
                    return;
                }
                targetPlayer.getCurrencyData().setBalance(context.get(currencyId), context.get(amount), AssetOperation.ADMIN);
            }, currencyId, amount, playerName);
        }
    }




    private static Component createStatus(RPGPlayer player) {
        Map<String, Long> balances = player.getCurrencyData().getCurrencyMap();
        TextComponent.Builder status = Component.text()
                .append(Component.text("❖ ", NamedTextColor.AQUA))
                .append(Component.text(player.getUsername() + " 货币状态", NamedTextColor.GOLD));
        if (balances.isEmpty()) {
            return status.append(Component.newline())
                    .append(Component.text("当前没有已配置的货币", NamedTextColor.GRAY))
                    .build();
        }

        balances.forEach((id, balance) -> status.append(Component.newline())
                .append(Component.text("▶ ", NamedTextColor.AQUA))
                .append(Component.text(id, NamedTextColor.GREEN))
                .append(Component.text(" -> ", NamedTextColor.DARK_GRAY))
                .append(Component.text(Long.toString(balance), NamedTextColor.GOLD)));
        return status.build();
    }

}
