package org.qiuhua.server.module.enchantment;

import lombok.Getter;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class EnchantmentNBTData {

    @Getter
    private final String enchantmentId;

    @Getter
    private final int level;

    @Getter
    private final String uuid;

    public EnchantmentNBTData(String enchantmentId, int level, String uuid) {
        this.enchantmentId = enchantmentId;
        this.level = level;
        this.uuid = uuid;
    }

    public EnchantmentNBTData(String enchantmentId, int level) {
        this(enchantmentId, level, UUID.randomUUID().toString());
    }


}
