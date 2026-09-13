package org.qiuhua.server.module.player.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.Player;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.config.LevelConfig;
import org.qiuhua.server.module.player.config.PlayerConfig;


public class PlayerCommand extends AbstractCommand {


    public PlayerCommand() {
        super("PlayerSystem", "player");
        addCommand(new Exp(), "增加自身/指定玩家经验");
        addCommand(new Info(), "查看自身/指定玩家属性");
    }

    private static class Exp extends Command{
        public Exp() {
            super("exp");
            ArgumentInteger expValue = ArgumentType.Integer("expValue");
            ArgumentString levelId= ArgumentType.String("levelId");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();

            expValue.setDefaultValue(1);
            levelId.setDefaultValue(PlayerConfig.mainLevel);
            expValue.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                suggestion.addEntry(new SuggestionEntry("1"));
                suggestion.addEntry(new SuggestionEntry("10"));
                suggestion.addEntry(new SuggestionEntry("100"));
            });

            levelId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                LevelConfig.definitions.keySet().forEach(key -> {
                    suggestion.addEntry(new SuggestionEntry(key));
                });
            });

            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null) {
                    return;
                }
                Integer exp = context.get(expValue);
                String level = context.get(levelId);
                targetPlayer.addExp(level, exp);
            }, expValue, levelId, playerName);
        }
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
                Component message = attributeInfo(targetPlayer);
                sender.sendMessage(message);
            }, playerName);
        }
    }





    /**
     * 生成属性信息
     */
    private static Component attributeInfo(LivingEntity livingEntity) {
        return Component.text()
                .append(createHeader(livingEntity))
                .append(Component.newline())
                .append(createAttributeList(livingEntity))
                .append(Component.newline())
                .build();
    }

    /**
     * 创建标题部分
     */
    private static Component createHeader(LivingEntity livingEntity) {
        String name;
        if(livingEntity instanceof Player player){
            name = player.getUsername();
        }else {
            if(livingEntity.get(DataComponents.CUSTOM_NAME) == null){
                name = livingEntity.getEntityType().name();
            }else {
                name = livingEntity.get(DataComponents.CUSTOM_NAME).toString();
            }
        }
        return Component.text()
                .append(Component.text("❖          ").color(TextColor.fromHexString("#00fff6")))
                .append(Component.text(name).color(TextColor.fromHexString("#ffa200"))
                        .decorate(TextDecoration.BOLD))
                .append(Component.text("          ❖").color(TextColor.fromHexString("#00fff6")))
                .append(Component.newline())
                .build();
    }

    /**
     * 创建命令列表
     */
    private static Component createAttributeList(LivingEntity livingEntity) {
        TextComponent.Builder builder = Component.text();
        boolean first = true;
        for(String attributeKey : AttributeManager.getAttributesDataConfigMap().keySet()){
            if (!first) {
                builder.append(Component.newline());
            }
            first = false;
            builder.append(createAttributeLine(livingEntity, attributeKey));
        }
        return builder.build();
    }



    /**
     * 创建单行命令信息
     */
    private static Component createAttributeLine(LivingEntity livingEntity, String attributeKey) {
        Double total = 0.0;
        Double amount = 0.0;
        Double percent = 0.0;
        String strMax = "null";
        String strMin = "null";
        if(livingEntity instanceof RPGPlayer rpgPlayer){
            total = rpgPlayer.getAttributeTotal(attributeKey);
            amount = rpgPlayer.getAttributeAmount(attributeKey);
            percent = rpgPlayer.getAttributePercent(attributeKey);
            Double min = rpgPlayer.getAttributeMin(attributeKey);
            Double max = rpgPlayer.getAttributeMax(attributeKey);
            if(min != null) strMin = min.toString();
            if(max != null) strMax = max.toString();
        }


        return Component.text()
                .append(Component.text("▶ ").color(TextColor.fromHexString("#00fff6")))
                .append(Component.text(attributeKey).color(TextColor.fromHexString("#55ff55"))
                        .append(Component.text(" -> ").color(TextColor.fromHexString("#555555")))
                        .append(Component.text(total).color(TextColor.fromHexString("#ffaa00"))))
                .hoverEvent(HoverEvent.showText(Component.text("amount: " + amount)
                        .append(Component.newline())
                        .append(Component.text("percent: " + percent))
                        .append(Component.newline())
                        .append(Component.text("max: " + strMax))
                        .append(Component.newline())
                        .append(Component.text("min: " + strMin))
                        .color(TextColor.fromHexString("#ffffff"))))
                .build();
    }





}
