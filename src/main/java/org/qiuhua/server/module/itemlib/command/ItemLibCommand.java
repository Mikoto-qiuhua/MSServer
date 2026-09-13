package org.qiuhua.server.module.itemlib.command;

import java.util.List;

import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.module.itemlib.ItemData;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.itemlib.ui.ItemMainUi;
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
            ArgumentString itemId = ArgumentType.String("itemId");
            ArgumentInteger amount = ArgumentType.Integer("amount");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();
            amount.setDefaultValue(1);
            itemId.setSuggestionCallback((sender, context, suggestion)->{
                ItemManager.items.keySet().forEach(key ->{
                    suggestion.addEntry(new SuggestionEntry(key));
                });
            });

            addSyntax((sender, context)->{
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null) {
                    return;
                }
                int count = context.get(amount);
                String requestedItemId = context.get(itemId);
                List<ItemStack> itemStacks = ItemManager.create(requestedItemId, count, targetPlayer);
                if (itemStacks.isEmpty()) {
                    return;
                }
                itemStacks.forEach(targetPlayer.getInventory()::addItemStack);
            }, itemId, amount, playerName);
        }
    }

    private static class Inspect extends Command {

        private Inspect() {
            super("inspect");
            setDefaultExecutor((sender, context) -> {
                if (sender instanceof RPGPlayer rpgPlayer) {
                    inspectItem(rpgPlayer).forEach(sender::sendMessage);
                }
            });
        }
    }

    private static class Refresh extends Command {

        private Refresh() {
            super("refresh");
            setDefaultExecutor((sender, context) -> {
                if (sender instanceof RPGPlayer rpgPlayer) {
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
                if (sender instanceof RPGPlayer rpgPlayer) {
                    rpgPlayer.setItemInMainHand(ItemManager.reroll(rpgPlayer.getItemInMainHand(), rpgPlayer));
                }
            });
        }
    }

    private static class Serialize extends Command {

        private Serialize() {
            super("serialize");
            setDefaultExecutor((sender, context) -> {
                if (sender instanceof RPGPlayer rpgPlayer) {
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
                "创建时间：" + (itemData.getCreatedAt() == null
                        ? "未记录"
                        : TimeUtils.timestampToString(itemData.getCreatedAt()))
        );
    }

}
