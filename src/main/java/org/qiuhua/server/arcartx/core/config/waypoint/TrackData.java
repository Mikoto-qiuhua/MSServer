package org.qiuhua.server.arcartx.core.config.waypoint;

import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

public class TrackData {

    @Getter
    private final String id;
    @Getter
    private final String title;

    public TrackData(String id, String title) {
        this.id = id;
        this.title = title;
    }

    public TrackData(ConfigurationSection config){
        id = config.getString("trackId", "");
        title = config.getString("trackTitle", "");
    }
}
