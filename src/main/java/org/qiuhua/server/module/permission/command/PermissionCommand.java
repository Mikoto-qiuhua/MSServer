package org.qiuhua.server.module.permission.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.permission.PermissionManager;
import org.qiuhua.server.module.permission.model.Node;
import org.qiuhua.server.module.permission.model.PermissionGroup;
import org.qiuhua.server.module.permission.model.PermissionUser;
import org.qiuhua.server.module.player.RPGPlayer;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PermissionCommand extends AbstractCommand {

    /**
     * 注册权限状态查看指令。
     */
    public PermissionCommand() {
        super("PermissionSystem", "perm");
        addCommand(new Info(), "查看自身/指定玩家的权限状态");
    }

    /**
     * 权限状态查询子命令。
     */
    private static class Info extends Command {

        private Info() {
            super("info");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();
            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);

                if(targetPlayer != null){
                    String title = targetPlayer == sender
                            ? "自身"
                            : "目标 " + targetPlayer.getUsername();
                    sender.sendMessage(createStatus(targetPlayer.getPermissionUser(), title));
                }
            }, playerName);
        }
    }


    /**
     * 构建权限状态文本。
     *
     * @param user 目标权限用户
     * @param title 标题前缀，例如「自身」或「目标 xxx」
     * @return 可直接发送的组件
     */
    private static Component createStatus(PermissionUser user, String title) {
        TextComponent.Builder builder = Component.text();

        builder.append(Component.text("❖ ").color(NamedTextColor.AQUA))
                .append(Component.text(title + " 权限状态").color(NamedTextColor.GOLD))
                .append(Component.newline());

        Map<String, Node> userNodes = user.data().toCollection().stream()
                .collect(Collectors.toMap(Node::getKey, node -> node, (first, second) -> second));
        for (Node node : user.data().toCollection()) {
            if (!node.getKey().startsWith("group.")) {
                appendNode(builder, node, "");
            }
        }

        Map<String, PermissionGroup> groups = new LinkedHashMap<>();
        for (PermissionGroup group : user.getGroups()) {
            groups.put(group.getName(), group);
        }
        for (Node node : user.data().toCollection()) {
            if (!node.getKey().startsWith("group.")) continue;
            String groupName = node.getKey().substring("group.".length());
            PermissionGroup group = PermissionManager.groups.get(groupName);
            if (group != null) groups.putIfAbsent(groupName, group);
        }

        for (PermissionGroup group : groups.values()) {
            Node membership = userNodes.get("group." + group.getName());
            builder.append(Component.newline())
                    .append(Component.text("权限组: ").color(NamedTextColor.GRAY))
                    .append(Component.text(group.getName(), NamedTextColor.WHITE));
            if (membership != null) {
                appendNodeSuffix(builder, membership);
            }
            for (Node node : group.data().toCollection()) {
                if (!node.getKey().startsWith("group.")) {
                    appendNode(builder, node, "  ");
                }
            }
        }

        return builder.build();
    }

    private static void appendNode(TextComponent.Builder builder, Node node, String indent) {
        builder.append(Component.newline())
                .append(Component.text(indent + "▶ ").color(NamedTextColor.AQUA))
                .append(Component.text(node.getKey(), NamedTextColor.GREEN));
        appendNodeSuffix(builder, node);
    }

    private static void appendNodeSuffix(TextComponent.Builder builder, Node node) {
        if (!node.isValue()) {
            builder.append(Component.text(" false", NamedTextColor.WHITE));
        }
        if (node.hasExpiry() && node.getExpiry() != null) {
            long remainSeconds = Math.max(0, Duration.between(Instant.now(), node.getExpiry()).toSeconds());
            builder.append(Component.text(" 剩余 " + formatDuration(remainSeconds), NamedTextColor.WHITE));
        }
    }

    /**
     * 把秒数格式化为易读的剩余时间。
     *
     * @param seconds 剩余秒数
     * @return 形如 {@code 2天3小时} 的文本
     */
    private static String formatDuration(long seconds) {
        long days = seconds / 86400;
        long hours = seconds % 86400 / 3600;
        long minutes = seconds % 3600 / 60;

        StringBuilder builder = new StringBuilder();
        if (days > 0) builder.append(days).append("天");
        if (hours > 0) builder.append(hours).append("小时");
        if (days == 0 && minutes > 0) builder.append(minutes).append("分钟");
        if (builder.isEmpty()) builder.append("不足1分钟");
        return builder.toString();
    }
}
