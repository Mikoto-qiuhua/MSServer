package org.qiuhua.server.module.currency.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentLong;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.currency.CurrencyManager;
import org.qiuhua.server.module.currency.config.CurrencyTypeConfig;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.Map;
import java.util.function.Consumer;

/**
 * 查询和管理在线玩家的货币余额。
 */
public class CurrencyCommand extends AbstractCommand {

    public CurrencyCommand() {
        super("CurrencySystem", "currency");
        addCommand(new Info(), "查看自身/指定玩家的全部货币余额");
        addCommand(new ChangeBalance("give", CurrencyManager::deposit), "给自身/指定玩家发放货币");
        addCommand(new ChangeBalance("take", CurrencyManager::withdraw), "扣除自身/指定玩家的货币");
        addCommand(new ChangeBalance("set", CurrencyManager::setBalance), "设置自身/指定玩家的货币余额");
    }

    private static class Info extends Command {

        private Info() {
            super("info");
            ArgumentString playerName = createPlayerNameArgument();
            addSyntax((sender, context) -> withTarget(sender, context, playerName, true,
                    player -> sender.sendMessage(createStatus(player))), playerName);
        }
    }

    private static class ChangeBalance extends Command {

        private ChangeBalance(String name, BalanceOperation operation) {
            super(name);
            ArgumentString currencyId = ArgumentType.String("currencyId");
            currencyId.setSuggestionCallback((sender, context, suggestion) ->
                    CurrencyTypeConfig.definitions.keySet().forEach(id -> suggestion.addEntry(createStringSuggestion(id))));

            ArgumentLong amount = ArgumentType.Long("amount");
            amount.min(1L);
            ArgumentString playerName = createPlayerNameArgument();
            // 参数缺失或无效时由子命令处理，避免回退到根命令的帮助菜单。
            setDefaultExecutor((sender, context) -> {});

            addSyntax((sender, context) -> {
                String id = context.get(currencyId);
                long value = context.get(amount);
                withTarget(sender, context, playerName, false, player -> operation.apply(player, id, value));
            }, currencyId, amount, playerName);
        }
    }

    @FunctionalInterface
    private interface BalanceOperation {
        void apply(RPGPlayer player, String currencyId, long amount);
    }

    private static void withTarget(CommandSender sender, CommandContext context, ArgumentString playerName,
                                   boolean showErrors, Consumer<RPGPlayer> action) {
        RPGPlayer player = resolveTargetPlayer(sender, context, playerName);
        if (player == null) {
            if (showErrors) {
                String name = context.getOrDefault(playerName, "");
                sendError(sender, name.isBlank() ? "请指定在线玩家。" : "找不到在线玩家 " + name + "。");
            }
            return;
        }

        // 控制台、其他玩家和本人提交的指令都在目标玩家的 tick 处理。
        player.scheduler().scheduleNextTick(() -> {
            if (player.isOnline()) {
                if (!player.isDataLoadingComplete()) return;
                action.accept(player);
            } else if (showErrors) {
                sendError(sender, "玩家 " + player.getUsername() + " 已离线。");
            }
        });
    }

    private static Component createStatus(RPGPlayer player) {
        Map<String, Long> balances = player.getCurrencyMap();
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

    private static void sendError(CommandSender sender, String message) {
        sender.sendMessage(Component.text(message, NamedTextColor.RED));
    }
}
