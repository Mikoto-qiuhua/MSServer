package org.qiuhua.server.module.relic;

import java.util.ArrayList;
import java.util.List;

import net.minestom.server.item.ItemStack;

/**
 * 遗物组件外部写入 API。
 * <p>供其他模块（如附魔功能）向已有的遗物物品写入一个新效果；物品尚无遗物数据时按空组件处理。
 * 写入后返回新的物品实例。</p>
 */
public final class RelicDataEditor {

    private RelicDataEditor() {
    }

    /**
     * 向物品追加一条遗物效果。
     *
     * @param itemStack 物品
     * @param id 效果 id
     * @param description 效果描述
     * @return 写入后的物品；物品为空时返回原样
     */
    public static ItemStack addEffect(ItemStack itemStack, String id, List<String> description) {
        if (itemStack == null || id == null || id.isEmpty()) {
            return itemStack;
        }
        RelicEffectData data = RelicDataCodec.read(itemStack);
        List<RelicEffectEntry> entries = data == null ? new ArrayList<>()
                : new ArrayList<>(data.getEntries());
        entries.add(new RelicEffectEntry(id, description));
        return RelicDataCodec.write(itemStack, new RelicEffectData(data == null ? 1 : data.getSchemaVersion(), entries));
    }
}