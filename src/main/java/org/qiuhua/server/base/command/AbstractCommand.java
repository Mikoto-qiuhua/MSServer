package org.qiuhua.server.base.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.ConsoleSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.CommandExecutor;
import net.minestom.server.command.builder.CommandSyntax;
import net.minestom.server.command.builder.arguments.Argument;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

public abstract class AbstractCommand extends Command {

    private static final Pattern UNQUOTED_STRING = Pattern.compile("[A-Za-z0-9_.+-]+");

    private final String cmdHeader;

    private final String cmd;

    /** 自动收集的命令帮助描述，子命令通过 addCommand 注册时自动写入，无需手动维护 */
    private final Map<String, String> autoCmdInfoMap = new LinkedHashMap<>();

    private final Set<Command> wrappedCommands = Collections.newSetFromMap(new IdentityHashMap<>());

    public AbstractCommand(String cmdHeader, String cmd) {
        super(cmd);
        this.cmdHeader = cmdHeader;
        this.cmd = cmd;
        setCondition((commandSender, s) -> {
            return canUseCommand(commandSender, "command." + cmd);
        });
        setDefaultExecutor((sender, context) -> {
            logCommand(sender, context);
            sender.sendMessage(generateCommandHelp());
        });
        MinecraftServer.getCommandManager().register(this);
    }

    /**
     * 注册一个子命令并自动收集帮助描述，子命令执行时会自动在控制台打印输入指令。
     *
     * @param subCommand  子命令
     * @param description 帮助描述，传入后无需再手动维护 getCmdInfoMap
     */
    public void addCommand(Command subCommand, String description) {
        registerPermissionConditions(subCommand, cmd + "." + subCommand.getName());
        wrapCommand(subCommand);
        addSubcommand(subCommand);
        if (description != null && !description.isEmpty()) {
            getCommandUsages(subCommand).forEach(usage -> autoCmdInfoMap.put(usage, description));
        }
    }

    /**
     * 注册一个无参数子命令并直接执行回调，同时加入帮助信息。
     *
     * @param name        子命令名称
     * @param description 帮助描述
     * @param executor    子命令执行器
     */
    public void addCommand(String name, String description, BiConsumer<CommandSender, CommandContext> executor) {
        Command command = new Command(name);
        command.setDefaultExecutor(executor::accept);
        addCommand(command, description);
    }

    /**
     * 为子命令及其后代命令绑定权限节点。
     *
     * <p>例如主命令为 {@code perm}，子命令为 {@code info} 时，自动使用
     * {@code command.perm.info}。已有的子命令条件会继续生效。</p>
     */
    private void registerPermissionConditions(Command command, String commandPath) {
        var originalCondition = command.getCondition();
        command.setCondition((sender, input) ->
                canUseCommand(sender, "command." + commandPath)
                        && (originalCondition == null || originalCondition.canUse(sender, input)));

        for (Command child : command.getSubcommands()) {
            registerPermissionConditions(child, commandPath + "." + child.getName());
        }
    }

    /**
     * 统一判断命令权限。控制台属于服务器本地受信任来源，权限等同于管理员玩家。
     */
    private static boolean canUseCommand(CommandSender sender, String permissionNode) {
        if (sender instanceof ConsoleSender) {
            return true;
        }
        return sender instanceof RPGPlayer rpgPlayer
                && rpgPlayer.getPlayerState() == PlayerState.Ready
                && rpgPlayer.hasPermission(permissionNode);
    }

    /** 按客户端字符串参数的规则生成补全项，必要时加引号并转义。 */
    public static SuggestionEntry createStringSuggestion(String value) {
        if (UNQUOTED_STRING.matcher(value).matches()) {
            return new SuggestionEntry(value);
        }

        String escaped = value.replace("\\", "\\\\").replace("\"", "\\\"");
        return new SuggestionEntry("\"" + escaped + "\"");
    }

    /**
     * 创建统一的在线玩家名称参数。空值表示使用指令执行者本人。
     *
     * @return 名称为 playerName 的可选玩家参数
     */
    public static ArgumentString createPlayerNameArgument() {
        return createPlayerNameArgument(true);
    }

    /**
     * 创建统一的在线玩家名称参数。
     *
     * @param optional 是否允许省略玩家名称，省略时使用指令执行者本人
     * @return 名称为 playerName 的玩家参数
     */
    public static ArgumentString createPlayerNameArgument(boolean optional) {
        ArgumentString playerName = ArgumentType.String("playerName");
        if (optional) {
            playerName.setDefaultValue("");
        }
        playerName.setSuggestionCallback((sender, context, suggestion) ->
                MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(player ->
                        suggestion.addEntry(new SuggestionEntry(player.getUsername()))));
        return playerName;
    }

    /**
     * 解析指令目标玩家。未填写名称时使用执行者；控制台必须填写在线玩家名称。
     *
     * @param sender     指令执行者
     * @param context    指令上下文
     * @param playerName 玩家名称参数
     * @return 目标玩家，目标不存在或执行者为控制台且未指定目标时返回 null
     */
    @Nullable
    public static RPGPlayer resolveTargetPlayer(CommandSender sender, CommandContext context,
                                                ArgumentString playerName) {
        String targetName = context.getOrDefault(playerName, "");
        if (targetName.isBlank()) {
            return sender instanceof RPGPlayer rpgPlayer ? rpgPlayer : null;
        }
        return MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(targetName) instanceof RPGPlayer rpgPlayer
                ? rpgPlayer
                : null;
    }
    

    private void wrapCommand(Command command) {
        if (!wrappedCommands.add(command)) {
            return;
        }

        CommandExecutor defaultExecutor = command.getDefaultExecutor();
        if (defaultExecutor != null) {
            command.setDefaultExecutor((sender, context) -> {
                logCommand(sender, context);
                defaultExecutor.apply(sender, context);
            });
        }

        for (CommandSyntax syntax : command.getSyntaxes()) {
            CommandExecutor executor = syntax.getExecutor();
            syntax.setExecutor((sender, context) -> {
                logCommand(sender, context);
                executor.apply(sender, context);
            });
        }

        command.getSubcommands().forEach(this::wrapCommand);
    }

    private Set<String> getCommandUsages(Command command) {
        Set<String> usages = new LinkedHashSet<>();
        if (!command.getSyntaxes().isEmpty()) {
            for (CommandSyntax syntax : command.getSyntaxes()) {
                StringBuilder usage = new StringBuilder(command.getName());
                for (Argument<?> argument : syntax.getArguments()) {
                    usage.append(' ')
                            .append(argument.isOptional() ? '<' : '[')
                            .append(argument.getId())
                            .append(argument.isOptional() ? '>' : ']');
                }
                usages.add(usage.toString());
            }
            usages = removeRedundantOptionalUsages(usages);
        } else if (!command.getSubcommands().isEmpty()) {
            for (Command subCommand : command.getSubcommands()) {
                for (String usage : getCommandUsages(subCommand)) {
                    usages.add(command.getName() + " " + usage);
                }
            }
        } else {
            usages.add(command.getName());
        }
        return usages;
    }

    /**
     * Minestom 会将带可选参数的单条语法展开为多个 CommandSyntax。
     * 帮助信息只保留包含完整可选参数的用法，避免同一条指令重复显示。
     */
    private Set<String> removeRedundantOptionalUsages(Set<String> usages) {
        Set<String> filteredUsages = new LinkedHashSet<>(usages);
        for (String usage : usages) {
            for (String candidate : usages) {
                if (isOptionalExtension(usage, candidate)) {
                    filteredUsages.remove(usage);
                    break;
                }
            }
        }
        return filteredUsages;
    }

    private boolean isOptionalExtension(String usage, String candidate) {
        if (usage.equals(candidate) || !candidate.startsWith(usage + " ")) {
            return false;
        }
        String suffix = candidate.substring(usage.length() + 1);
        for (String argument : suffix.split(" ")) {
            if (!argument.startsWith("<") || !argument.endsWith(">")) {
                return false;
            }
        }
        return true;
    }

    /**
     * 打印有效指令日志（玩家/控制台统一处理）。
     *
     * @param sender  指令发送者
     * @param context 指令上下文，包含完整输入
     */
    public void logCommand(CommandSender sender, CommandContext context) {
        if (sender instanceof RPGPlayer rpgPlayer) {
            MSLogger.info(rpgPlayer, "执行指令 /{}", context.getInput());
        } else {
            MSLogger.info("执行指令 /{}", context.getInput());
        }
    }


    /**
     * 生成格式化的命令帮助信息
     */
    public Component generateCommandHelp() {
        return Component.text()
                .append(createHeader())
                .append(Component.newline())
                .append(createCommandList())
                .append(Component.newline())
                .append(createFooter())
                .build();
    }




    /**
     * 创建标题部分
     */
    private Component createHeader() {
        return Component.text()
                .append(Component.text("❖          ").color(TextColor.fromHexString("#00fff6")))
                .append(Component.text(cmdHeader).color(TextColor.fromHexString("#ffa200"))
                        .decorate(TextDecoration.BOLD))
                .append(Component.text("          ❖").color(TextColor.fromHexString("#00fff6")))
                .append(Component.newline())
                .append(Component.text("<>为可选 []为必填").color(TextColor.fromHexString("#aaaaaa"))).build();
    }

    /**
     * 创建命令列表
     */
    private Component createCommandList() {
        TextComponent.Builder builder = Component.text();
        boolean first = true;
        for (Map.Entry<String, String> entry : autoCmdInfoMap.entrySet()) {
            if (!first) {
                builder.append(Component.newline());
            }
            first = false;
            builder.append(createCommandLine(entry.getKey(), entry.getValue()));
        }
        return builder.build();
    }

    /**
     * 创建单行命令信息
     */
    private Component createCommandLine(String command, String description) {
        return Component.text()
                .append(Component.text("▶ ").color(TextColor.fromHexString("#00fff6")))
                .append(Component.text("/" + cmd + " " + command).color(TextColor.fromHexString("#55ff55"))
                        .clickEvent(ClickEvent.suggestCommand("/" + cmd + " " + command))
                        .hoverEvent(HoverEvent.showText(Component.text("点击输入命令: /" + cmd + " " + command)
                                .color(TextColor.fromHexString("#ffffff")))))
                .append(Component.text(" - ").color(TextColor.fromHexString("#555555")))
                .append(Component.text(description).color(TextColor.fromHexString("#ffaa00")))
                .append(Component.text("  [权限: " + getPermissionNode(command) + "]")
                        .color(TextColor.fromHexString("#aaaaaa")))
                .build();
    }

    /**
     * 根据帮助中的子命令用法生成对应权限节点。
     */
    private String getPermissionNode(String usage) {
        StringBuilder permissionPath = new StringBuilder("command.").append(cmd);
        for (String token : usage.split(" ")) {
            if (token.startsWith("[") || token.startsWith("<")) {
                break;
            }
            permissionPath.append('.').append(token);
        }
        return permissionPath.toString();
    }

    /**
     * 创建底部信息
     */
    private Component createFooter() {
        return Component.text()
                .append(Component.text("共 " + autoCmdInfoMap.size() + " 个命令可用").color(TextColor.fromHexString("#aaaaaa")))
                .build();
    }







}
