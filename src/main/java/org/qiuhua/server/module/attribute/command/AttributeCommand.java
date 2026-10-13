package org.qiuhua.server.module.attribute.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.attribute.IAttribute;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.attribute.AttributeCompileGroup;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.Map;

public class AttributeCommand extends AbstractCommand {

    private static final double LOOK_RANGE = 10.0;

    public AttributeCommand() {
        super("AttributeSystem", "attribute");
        addCommand(new Info(), "查看自身/指定玩家属性状态");
        addCommand(new Look(), "查看10格内视线目标的属性状态");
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
                    Entity target = player.getLineOfSightEntity(LOOK_RANGE, entity -> entity instanceof IAttribute);
                    if (target == null) {
                        player.sendMessage(Component.text("10格内视线中没有可查看属性的实体。", NamedTextColor.RED));
                        return;
                    }
                    player.sendMessage(createStatus(target, "目标 " + getEntityName(target)));
                }

            });
        }
    }

    private static Component createStatus(Entity entity, String title) {
        IAttribute holder = (IAttribute) entity;
        TextComponent.Builder builder = Component.text();

        builder.append(Component.text("❖ ").color(TextColor.fromHexString("#00fff6")))
                .append(Component.text(title + " 属性状态").color(TextColor.fromHexString("#ffa200")))
                .append(Component.newline());

        boolean first = true;
        for (String attributeKey : AttributeManager.getAttributesDataConfigMap().keySet()) {
            if (!first) {
                builder.append(Component.newline());
            }
            first = false;
            builder.append(createAttributeLine(holder, attributeKey));
        }
        return builder.build();
    }

    private static Component createAttributeLine(IAttribute holder, String attributeKey) {
        Double total = holder.getAttributeTotal(attributeKey);
        Double amount = holder.getAttributeAmount(attributeKey);
        Double percent = holder.getAttributePercent(attributeKey);
        Double min = holder.getAttributeMin(attributeKey);
        Double max = holder.getAttributeMax(attributeKey);

        String strMax = max == null ? "null" : max.toString();
        String strMin = min == null ? "null" : min.toString();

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
                        .append(createAttributeSources(holder, attributeKey))
                        .color(TextColor.fromHexString("#ffffff"))))
                .build();
    }

    private static Component createAttributeSources(IAttribute holder, String attributeKey) {
        Component sources = Component.empty();
        for (Map.Entry<String, AttributeCompileGroup> sourceEntry : holder.getEntityAttributesData().getAttributeSourceMap().entrySet()) {
            AttributeCompileGroup.CompileData sourceData = sourceEntry.getValue().getCompileDataMap().get(attributeKey);
            if (sourceData == null) {
                continue;
            }
            sources = sources.append(Component.newline())
                    .append(Component.text(sourceEntry.getKey() + " -> " + attributeKey + ": amount="
                            + sourceData.getAmount() + ", percent=" + sourceData.getPercent()));
        }
        return sources;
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
