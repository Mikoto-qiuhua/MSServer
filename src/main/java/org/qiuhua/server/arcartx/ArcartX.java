package org.qiuhua.server.arcartx;

import org.qiuhua.server.arcartx.core.config.Setting;
import org.qiuhua.server.arcartx.core.config.animation.ControllerFolder;
import org.qiuhua.server.arcartx.core.config.bossbar.BossBarFolder;
import org.qiuhua.server.arcartx.core.config.camera.CameraPresetFolder;
import org.qiuhua.server.arcartx.core.config.camera.CameraSetting;
import org.qiuhua.server.arcartx.core.config.camera.SceneCameraFolder;
import org.qiuhua.server.arcartx.core.config.card.ChatCardFolder;
import org.qiuhua.server.arcartx.core.config.damagedisplay.DamageDisplayFolder;
import org.qiuhua.server.arcartx.core.config.font.FontIconFolder;
import org.qiuhua.server.arcartx.core.config.hologram.data.HologramFolder;
import org.qiuhua.server.arcartx.core.config.hologram.entity.HologramEntityFolder;
import org.qiuhua.server.arcartx.core.config.hologram.world.HologramLocationFolder;
import org.qiuhua.server.arcartx.core.config.itemeffect.ItemEffectFolder;
import org.qiuhua.server.arcartx.core.config.key.simple.SimpleKeyElement;
import org.qiuhua.server.arcartx.core.config.model.EntityModelFolder;
import org.qiuhua.server.arcartx.core.config.ui.folder.TipFolder;
import org.qiuhua.server.arcartx.core.config.waypoint.WaypointFolder;
import org.qiuhua.server.arcartx.core.keybind.ArcartXKeyBindRegistry;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostProfiles;
import org.qiuhua.server.arcartx.network.NetWorkManager;
import org.qiuhua.server.arcartx.network.NetworkMessageSender;
import org.qiuhua.server.arcartx.network.OutgoingPacketDispatcher;
import org.qiuhua.server.arcartx.listener.ArcartXListener;
import org.qiuhua.server.arcartx.util.collections.KeyCallBack;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.List;


public class ArcartX {

    /** 玩家宿主配置注册表；未初始化前为 null */
    private static PlayerHostProfiles playerHostProfiles;

    public static PlayerHostProfiles getPlayerHostProfiles() {
        return playerHostProfiles;
    }

    public static void init(){
        //加载配置文件
        ConfigManager.loadConfig("arcartx", "setting", new Setting());
        ConfigManager.loadConfig("arcartx", "tip", new TipFolder());
        ConfigManager.loadConfig("arcartx", "font_icon", new FontIconFolder());
        ConfigManager.loadConfig("arcartx", "camera_setting", new CameraSetting());
        ConfigManager.loadConfig("arcartx", "camera_preset", new CameraPresetFolder());
        ConfigManager.loadConfig("arcartx", "camera_scene", new SceneCameraFolder());
        ConfigManager.loadConfig("arcartx", "boss_bar", new BossBarFolder());
        ConfigManager.loadConfig("arcartx", "chat_card", new ChatCardFolder());
        ConfigManager.loadConfig("arcartx", "controller", new ControllerFolder());
        ConfigManager.loadConfig("arcartx", "damage_display", new DamageDisplayFolder());
        ConfigManager.loadConfig("arcartx", "item_effect", new ItemEffectFolder());
        ConfigManager.loadConfig("arcartx", "entity_model", new EntityModelFolder());
        playerHostProfiles = new PlayerHostProfiles();
        ConfigManager.loadConfig("arcartx", "player_host", playerHostProfiles);
        ConfigManager.loadConfig("arcartx", "hologram_data", new HologramFolder());
        ConfigManager.loadConfig("arcartx", "hologram_entity_heal_bar", new HologramEntityFolder());
        ConfigManager.loadConfig("arcartx", "hologram_location", new HologramLocationFolder());
        ConfigManager.loadConfig("arcartx", "waypoint", new WaypointFolder());
        new ArcartXListener();
        new NetWorkManager();

        //这里注册ali+r 去重载玩家的配置 只有管理员有效果 注册的简单按键
        SimpleKeyElement simpleKeyElement = new SimpleKeyElement("重载配置", List.of("LEFT_ALT", "R"));
        simpleKeyElement.setCallBack(new KeyCallBack() {
            @Override
            public void onPress(RPGPlayer rpgPlayer) {
                if(rpgPlayer.isAdmin()){
                    ConfigManager.reloadAllConfig("arcartx");
                    NetworkMessageSender.sendSettingReload(rpgPlayer);
                    NetworkMessageSender.sendResourceReload(rpgPlayer, false);
                    rpgPlayer.sendMessage("Arcartx 重载完成");
                }
            }

            @Override
            public void onRelease(RPGPlayer rpgPlayer) {

            }
        });
        ArcartXKeyBindRegistry.simpleKeyBind.put("重载配置", simpleKeyElement);

    }

    /** 关闭 ArcartX 的出站消息处理资源。 */
    public static void shutdown() {
        OutgoingPacketDispatcher.shutdown();
    }
}
