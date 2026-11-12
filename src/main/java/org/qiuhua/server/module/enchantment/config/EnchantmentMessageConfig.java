package org.qiuhua.server.module.enchantment.config;

import org.qiuhua.server.base.config.AbstractMessageConfig;

public class EnchantmentMessageConfig extends AbstractMessageConfig {

    public static EnchantmentMessageConfig instance;

    public EnchantmentMessageConfig() {
        super("enchantment");
        instance = this;
    }

}
