package org.qiuhua.server.module.party.config;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class PartyConfig implements IConfig {

    /**
     * 派对的大小
     */
    public static int size = 4;

    /**
     * 被邀请持续的时间 (秒)
     */
    public static int inviteTime = 10;

    /**
     * 当拒绝邀请后 再次被邀请的间隔 (秒)
     */
    public static int inviteCd = 60;

    /**
     * 派对邀请界面中显示的玩家列表，以派对主人为中心多少格以内的玩家
     */
    public static double inviteNearbyScanRadius = 64;


    /**
     * 重载配置
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if(!(new File(FileUtils.getDataFolder() , "party/config.yml").exists())){
            FileUtils.saveResource("party/config.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("party/config.yml");
        size = config.getInt("Size", 4);
        inviteTime = config.getInt("InviteTime", 10);
        inviteCd = config.getInt("InviteCd", 60);
        inviteNearbyScanRadius = config.getDouble("InviteNearbyScanRadius", 64);


    }

}
