package org.qiuhua.server.module.dungeon.command;


import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentEnum;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.GameMode;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.dungeon.DungeonManager;
import org.qiuhua.server.module.dungeon.DungeonResult;
import org.qiuhua.server.module.dungeon.data.DungeonThemePlayerData;
import org.qiuhua.server.module.dungeon.entry.DungeonEntryLimitType;
import org.qiuhua.server.module.dungeon.ui.DungeonMainUi;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.party.PartyMessageConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DungeonCommand extends AbstractCommand {

    public DungeonCommand() {
        super("DungeonSystem", "dungeon");
        addCommand(new Create(), "开始指定地牢");
        addCommand(new Info(), "查询自身/指定玩家地牢挑战数据");
        addCommand(new History(), "查询自身指定主题的地牢历史记录");
        addCommand(new Finish(), "设置地牢结算状态");
        addCommand("open", "打开地牢界面", ((commandSender, commandContext) -> {
            if(commandSender instanceof RPGPlayer rpgPlayer){
                DungeonMainUi.open(rpgPlayer);
            }
        }));
    }

    private static class History extends Command {
        public History(){
            super("history");
            ArgumentString themeId = ArgumentType.String("themeId");
            themeId.setSuggestionCallback((sender, context, suggestion) ->
                    DungeonManager.themeMap.keySet().forEach(key -> suggestion.addEntry(AbstractCommand.createStringSuggestion(key))));
            ArgumentString recordId = ArgumentType.String("recordId");
            recordId.setDefaultValue("");
            addSyntax((sender, context) -> {
                if(!(sender instanceof RPGPlayer player) || !player.isDataLoadingComplete()) return;
                String theme = context.get(themeId);
                String selectedRecord = context.get(recordId);
                if(!selectedRecord.isEmpty()){
                    try{
                        UUID runId = UUID.fromString(selectedRecord);
                        DungeonManager.openDungeonRecord(player, runId).exceptionally(exception -> {
                            MSLogger.error(player, "查询地牢记录 {} 失败", exception, runId);
                            return null;
                        });
                    }catch(IllegalArgumentException exception){
                        MSLogger.warn(player, "输入无效的地牢记录 UUID: {}", selectedRecord);
                    }
                    return;
                }
                DungeonThemePlayerData data = player.getDungeonThemeDataMap().get(theme);
                if(data == null){
                    MSLogger.warn(player, "查询地牢主题 {} 历史记录,但没有该主题数据", theme);
                    return;
                }
                List<UUID> records = data.getDungeonRecords();
                player.sendMessage(Component.text("地牢主题 " + theme + " 最近记录:", NamedTextColor.GOLD));
                for(int index = 0; index < records.size(); index++){
                    UUID id = records.get(index);
                    player.sendMessage(Component.text("[" + (index + 1) + "] " + id, NamedTextColor.AQUA)
                            .clickEvent(ClickEvent.runCommand("/dungeon history " + theme + " " + id))
                            .hoverEvent(HoverEvent.showText(Component.text("点击查看该场地牢数据"))));
                }
            }, themeId, recordId);
        }
    }




    private static class Finish extends Command {
        public Finish() {
            super("finish");
            ArgumentEnum<DungeonResult> result = ArgumentType.Enum("result", DungeonResult.class).setFormat(ArgumentEnum.Format.LOWER_CASED);
            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    if(!(rpgPlayer.getInstance() instanceof DungeonWorldInstance dungeonWorldInstance)){
                        return;
                    }
                    if(!dungeonWorldInstance.isAlive()){
                        return;
                    }
                    DungeonResult dungeonResult = context.get(result);
                    dungeonWorldInstance.scheduleNextTick(instance -> {
                        dungeonWorldInstance.startFinishing(dungeonResult);
                    });
                }
            }, result);
        }
    }




    private static class Info extends Command {
        public Info() {
            super("info");
            ArgumentString themeId = ArgumentType.String("themeId");
            themeId.setDefaultValue("");
            themeId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                DungeonManager.themeMap.keySet().forEach(key -> suggestion.addEntry(AbstractCommand.createStringSuggestion(key)));
            });
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();
            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null || !targetPlayer.isDataLoadingComplete()) {
                    return;
                }
                String requestedThemeId = context.get(themeId);
                List<Component> messages = createThemeDataMessages(targetPlayer, requestedThemeId);
                messages.forEach(sender::sendMessage);
            }, themeId, playerName);
        }

        private static List<Component> createThemeDataMessages(RPGPlayer player, String requestedThemeId) {
            List<Component> messages = new ArrayList<>();
            if (requestedThemeId.isEmpty()) {
                player.getDungeonThemeDataMap().forEach((id, data) -> {
                    Component message = createThemeDataMessage(id, data);
                    if (message != null) {
                        messages.add(message);
                    }
                });
            } else {
                DungeonThemePlayerData data = player.getDungeonThemeDataMap().get(requestedThemeId);
                if (data != null) {
                    Component message = createThemeDataMessage(requestedThemeId, data);
                    if (message != null) {
                        messages.add(message);
                    }
                }
            }
            return messages;
        }

        private static Component createThemeDataMessage(String themeId, DungeonThemePlayerData data) {
            data.syncPeriod();
            var theme = DungeonManager.themeMap.get(themeId);
            if(theme == null) return null;

            String entryLimit = theme.getDungeonEntryLimit().getType() == DungeonEntryLimitType.NONE
                    ? "无限制"
                    : theme.getDungeonEntryLimit().getType() + " "
                    + data.getPeriodClears() + "/" + theme.getDungeonEntryLimit().getTotal();
            return Component.text()
                    .append(Component.text("地牢主题: ", NamedTextColor.GRAY))
                    .append(Component.text(themeId, NamedTextColor.AQUA))
                    .append(Component.text(" | 最高深度: ", NamedTextColor.GRAY))
                    .append(Component.text(data.getDepth(), NamedTextColor.GREEN))
                    .append(Component.text(" | 周期通关: ", NamedTextColor.GRAY))
                    .append(Component.text(entryLimit, NamedTextColor.YELLOW))
                    .append(Component.text(" | 累计通关: ", NamedTextColor.GRAY))
                    .append(Component.text(data.getTotalClears(), NamedTextColor.GREEN))
                    .append(Component.text(" | 累计进入: ", NamedTextColor.GRAY))
                    .append(Component.text(data.getTotalAttempts(), NamedTextColor.GREEN))
                    .build();
        }
    }





    private static class Create extends Command {
        public Create() {
            super("create");

            ArgumentString themeId = ArgumentType.String("themeId");
            themeId.setDefaultValue("");
            ArgumentString templateId = ArgumentType.String("templateId");
            templateId.setDefaultValue("");
            ArgumentInteger depth = ArgumentType.Integer("depth");
            depth.setDefaultValue(1);

            themeId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                DungeonManager.themeMap.keySet().forEach(key -> {
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });
            templateId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                DungeonManager.templateMap.keySet().forEach(key -> {
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });
            depth.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                suggestion.addEntry(new SuggestionEntry("1"));
                suggestion.addEntry(new SuggestionEntry("2"));
                suggestion.addEntry(new SuggestionEntry("3"));
            });

            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    if(!rpgPlayer.isDataLoadingComplete()) return;
                    String theme = context.get(themeId);
                    String template = context.get(templateId);
                    Integer depthValue = context.get(depth);
                    if(theme.isEmpty() || template.isEmpty()){
                        return;
                    }
                    PartyData partyData = rpgPlayer.getPartyData();
                    if(partyData == null){
                        rpgPlayer.setPartyData(new PartyData(rpgPlayer));
                    }
                    partyData = rpgPlayer.getPartyData();
                    if(partyData.getOwner() != rpgPlayer || partyData.isLocked()){
                        return;
                    }
                    DungeonManager.create(theme, template, partyData, depthValue);
                }
            },themeId, templateId, depth);
        }
    }




}
