package org.qiuhua.server.module.buff.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * Buff状态查看指令。
 */
public class BuffCommand extends AbstractCommand {

    private static final double LOOK_RANGE = 10.0;

    public BuffCommand() {
        super("BuffSystem", "buff");
        addCommand(new Info(), "查看自身/指定玩家当前Buff状态");
        addCommand(new Look(), "查看10格内视线目标的Buff状态");
    }

    private static class Info extends Command {

        public Info() {
            super("info");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null) {
                    return;
                }
                String title = targetPlayer == sender
                        ? "自身"
                        : "目标 " + targetPlayer.getUsername();
                sender.sendMessage(createStatus(targetPlayer, title));
            }, playerName);
        }
    }

    private static class Look extends Command {

        public Look() {
            super("look");
            setDefaultExecutor((sender, context) -> {
                if (sender instanceof RPGPlayer player) {
                    Entity target = player.getLineOfSightEntity(LOOK_RANGE, entity -> entity instanceof IBuffEffect);
                    if (target == null) {
                        player.sendMessage(Component.text("10格内视线中没有可查看Buff的实体。", NamedTextColor.RED));
                        return;
                    }
                    player.sendMessage(createStatus(target, "目标 " + getEntityName(target)));
                }
            });
        }
    }

    private static Component createStatus(Entity entity, String title) {
        IBuffEffect holder = (IBuffEffect) entity;
        TextComponent.Builder builder = Component.text();

        builder.append(Component.text("❖ ").color(NamedTextColor.AQUA))
                .append(Component.text(title + " Buff状态").color(NamedTextColor.GOLD))
                .append(Component.newline());

        if (holder.getBuffEffects().isEmpty()) {
            builder.append(Component.text("当前没有生效中的Buff。", NamedTextColor.GRAY));
            return builder.build();
        }

        boolean first = true;
        for (AbstractBuffEffect buff : holder.getBuffEffects().values()) {
            if (!first) {
                builder.append(Component.newline());
            }
            first = false;
            builder.append(Component.text("▶ ").color(NamedTextColor.AQUA))
                    .append(Component.text(buff.getId(), NamedTextColor.GREEN))
                    .append(Component.text(" | 层数 " + buff.getStacks() + "/" + buff.getMaxStacks()
                            + " | 剩余 " + buff.getRemainingTicks() + "/" + buff.getDuration() + " tick"
                            + " | 间隔 " + buff.getInterval() + " tick"
                            + " | 刷新时长 " + (buff.isRefreshDuration() ? "是" : "否")
                            + " | 持久化 " + (buff.isPersist() ? "是" : "否"), NamedTextColor.WHITE));
        }
        return builder.build();
    }

    private static String getEntityName(Entity entity) {
        if (entity instanceof RPGPlayer player) {
            return player.getUsername();
        }
        Component customName = entity.get(DataComponents.CUSTOM_NAME);
        return customName == null
                ? entity.getEntityType().name()
                : PlainTextComponentSerializer.plainText().serialize(customName);
    }
}
