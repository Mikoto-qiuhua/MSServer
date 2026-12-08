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
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Map;
import java.util.function.Consumer;

/**
 * 查询和管理在线玩家的货币余额。
 */
public class CurrencyCommand extends AbstractCommand {

    public CurrencyCommand() {
        super("CurrencySystem", "currency");
        addCommand(new Info(), "查看自身/指定玩家的全部货币余额");
        //addCommand(new ChangeBalance("give", CurrencyManager::deposit), "给自身/指定玩家发放货币");
        //addCommand(new ChangeBalance("take", CurrencyManager::withdraw), "扣除自身/指定玩家的货币");
        //addCommand(new ChangeBalance("set", CurrencyManager::setBalance), "设置自身/指定玩家的货币余额");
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

}
