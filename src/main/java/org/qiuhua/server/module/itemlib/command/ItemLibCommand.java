package org.qiuhua.server.module.itemlib.command;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.Argument;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentStringArray;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.command.builder.exception.ArgumentSyntaxException;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.itemlib.ItemData;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.itemlib.ui.ItemMainUi;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 物品库管理与功能测试指令。
 */
public class ItemLibCommand extends AbstractCommand {


    public ItemLibCommand() {
        super("ItemLibSystem", "itemlib");
        addCommand(new Give(), "给自己发放物品");
        addCommand(new Inspect(), "检查自己的手持物品");
        addCommand(new Refresh(), "刷新自己的手持物品");
        addCommand(new Reroll(), "重骰自己的手持物品");
        addCommand(new Serialize(), "序列化自己的手持物品");
        addCommand(new Ui(), "打开自己的物品界面");
    }




    private static class Give extends Command {

        private Give() {
            super("give");
            // 客户端需要用带引号的字符串解析中文；解析后的物品 ID 仍禁止空白字符。
            ArgumentString itemId = new ArgumentString("itemId");
            ArgumentInteger amount = ArgumentType.Integer("amount");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();
            ArgumentString data = ArgumentType.String("data");
            amount.setDefaultValue(1);
            data.setDefaultValue("{}");
            itemId.setSuggestionCallback((sender, context, suggestion)->{
                ItemManager.items.keySet().forEach(key ->{
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });
            amount.setSuggestionCallback((sender, context, suggestion)->{
                suggestion.addEntry(new SuggestionEntry("1"));
            });

            data.setSuggestionCallback((sender, context, suggestion)->{
                suggestion.addEntry(AbstractCommand.createStringSuggestion("{}"));
            });


            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null || targetPlayer.getPlayerState() != PlayerState.Ready) {
                    return;
                }
                Map<String, String> nodeData = parseData(context.get(data));
                List<ItemStack> itemStacks = ItemManager.create(context.get(itemId), context.get(amount), targetPlayer, nodeData);
                itemStacks.forEach(targetPlayer.getInventory()::addItemStack);
            },itemId, amount, playerName, data);
        }


        private static Map<String, String> parseData(String value) {
            try {
                JsonElement element = JsonParser.parseString(value);
                if (!element.isJsonObject()) {
                    MSLogger.warn("物品库 give 指令的 data 参数必须是 JSON map: {}", value);
                    return null;
                }
                JsonObject object = element.getAsJsonObject();
                Map<String, String> result = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                    if (!entry.getValue().isJsonPrimitive()
                            || !entry.getValue().getAsJsonPrimitive().isString()) {
                        MSLogger.warn("物品库 give 指令的 data 参数值必须是字符串: {}", entry.getKey());
                        return null;
                    }
                    result.put(entry.getKey(), entry.getValue().getAsString());
                }
                return result;
            } catch (JsonParseException | IllegalStateException exception) {
                MSLogger.warn("物品库 give 指令的 data 参数不是有效 JSON map: {}", value);
                return null;
            }
        }
    }

    private static class Inspect extends Command {

        private Inspect() {
            super("inspect");
            setDefaultExecutor((sender, context) -> {
                if (sender instanceof RPGPlayer rpgPlayer && rpgPlayer.getPlayerState() == PlayerState.Ready) {
                    inspectItem(rpgPlayer).forEach(sender::sendMessage);
                }
            });
        }
    }

    private static class Refresh extends Command {

        private Refresh() {
            super("refresh");
            setDefaultExecutor((sender, context) -> {
                if (sender instanceof RPGPlayer rpgPlayer && rpgPlayer.getPlayerState() == PlayerState.Ready) {
                    rpgPlayer.setItemInMainHand(ItemManager.refresh(
                            rpgPlayer.getItemInMainHand(), rpgPlayer));
                }
            });
        }
    }

    private static class Reroll extends Command {

        private Reroll() {
            super("reroll");
            setDefaultExecutor((sender, context) -> {
                if (sender instanceof RPGPlayer rpgPlayer && rpgPlayer.getPlayerState() == PlayerState.Ready) {
                    rpgPlayer.setItemInMainHand(ItemManager.reroll(rpgPlayer.getItemInMainHand(), rpgPlayer));
                }
            });
        }
    }

    private static class Serialize extends Command {

        private Serialize() {
            super("serialize");
            setDefaultExecutor((sender, context) -> {
                if (sender instanceof RPGPlayer rpgPlayer && rpgPlayer.getPlayerState() == PlayerState.Ready) {
                    String json = ItemSerializer.serialize(rpgPlayer.getItemInMainHand());
                    MSLogger.debug(rpgPlayer, "物品库物品 JSON: {}", json);
                }
            });
        }
    }

    private static class Ui extends Command {

        private Ui() {
            super("ui");
            setDefaultExecutor((sender, context) -> {
                if (sender instanceof RPGPlayer rpgPlayer) {
                    ItemMainUi.open(rpgPlayer);
                }
            });
        }
    }


    private static List<String> inspectItem(RPGPlayer player) {
        ItemStack itemStack = player.getItemInMainHand();
        if(itemStack.isAir()){
            return List.of("主手物品为空");
        }
        ItemData itemData = ItemManager.getItemData(itemStack);
        if (itemData == null) {
            return List.of("主手物品不含 item_data");
        }
        return List.of(
                "========== 物品库实例信息 ==========",
                "物品ID：" + itemData.getItemId(),
                "定义哈希：" + itemData.getDefinitionHash(),
                "刷新模式：" + itemData.getUpdatePolicy(),
                "节点默认值：" + itemData.getDefaultValues(),
                "节点覆盖值：" + itemData.getCurrentValues(),
                "技能 meta 默认值：" + itemData.getSkillMetaDefaultValues(),
                "技能 meta 覆盖值：" + itemData.getSkillMetaCurrentValues(),
                "自定义 NBT 默认值：" + itemData.getNbtDefaultValues(),
                "自定义 NBT 覆盖值：" + itemData.getNbtCurrentValues(),
                "属性默认值：" + itemData.getAttributeDefaultValues(),
                "附魔默认值：" + itemData.getEnchantmentDefaultValues(),
                "创建时间：" + (itemData.getCreatedAt() == null
                        ? "未记录"
                        : TimeUtils.timestampToString(itemData.getCreatedAt()))
        );
    }

}
