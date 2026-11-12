package org.qiuhua.server.module.player;

import net.minestom.server.entity.Player;
import net.minestom.server.network.PlayerProvider;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.player.command.PlayerCommand;
import org.qiuhua.server.module.player.config.LevelConfig;
import org.qiuhua.server.module.player.config.PlayerConfig;
import org.qiuhua.server.module.player.config.PlayerMessageConfig;
import org.qiuhua.server.module.player.listener.PlayerListener;
import org.qiuhua.server.module.player.ui.PlayerBackpackUi;
import org.qiuhua.server.module.player.ui.PlayerMainHUD;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.player.database.PlayerDataModule;

public class RPGPlayerProvider implements PlayerProvider {
    static {
        ConfigManager.loadConfig("player", "message", new PlayerMessageConfig());
        ConfigManager.loadConfig("player", "level", new LevelConfig());
        ConfigManager.loadConfig("player", "config", new PlayerConfig());
        ConfigManager.loadConfig("player", "backpackUi", new PlayerBackpackUi());
        ConfigManager.loadConfig("player", "hud", new PlayerMainHUD());
        new PlayerCommand();
        new PlayerListener();
        DatabaseManager.register(new PlayerDataModule());
    }


    @Override
    public Player createPlayer(PlayerConnection playerConnection, GameProfile gameProfile) {
        return new RPGPlayer(playerConnection, gameProfile);
    }
}
