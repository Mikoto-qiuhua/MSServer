package org.qiuhua.server.arcartx.core.config.animation;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.ToString;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.LinkedHashMap;
import java.util.List;

@ToString
public class State {

    @SerializedName(value="animation")
    private final String animation;

    @SerializedName(value="in")
    private final LinkedHashMap<String, String> inAnimation = new LinkedHashMap<>();

    @SerializedName(value="to")
    private final LinkedHashMap<String, String> toAnimation = new LinkedHashMap<>();

    @SerializedName(value="weight")
    private final double weight;

    @SerializedName(value="speed")
    private final double speed;

    @SerializedName(value="inTick")
    private final int inTick;

    @SerializedName(value="outTick")
    private final int outTick;

    @SerializedName(value="exclusive")
    private final boolean exclusive;

    @SerializedName(value="moveLimit")
    private final double moveLimit;

    @SerializedName(value="clientLock")
    private final ClientLock clientLockData;

    @SerializedName(value="onStart")
    private final String onStart;

    @SerializedName(value="onEnd")
    private final String onEnd;


    public State(ConfigurationSection config){
        animation = config.getString("animation", "");

        ConfigurationSection inAnimationSection = config.getConfigurationSection("in");
        if(inAnimationSection != null){
            for (String inKey : inAnimationSection.getKeys(false)){
                inAnimation.put(inKey, inAnimationSection.getString(inKey));
            }
        }

        ConfigurationSection toAnimationSection = config.getConfigurationSection("to");
        if(toAnimationSection != null){
            for (String toKey : toAnimationSection.getKeys(false)){
                toAnimation.put(toKey, toAnimationSection.getString(toKey));
            }
        }

        weight = config.getDouble("weight", 1);
        speed = config.getDouble("speed", 1);
        inTick = config.getInt("inTick", 5);
        outTick = config.getInt("outTick", -1);
        exclusive = config.getBoolean("exclusive", false);
        moveLimit = config.getDouble("moveLimit", 1);
        clientLockData = new ClientLock(config.getStringList("clientLock.input"), config.getStringList("clientLock.action"));
        onStart = config.getString("onStart", "");
        onEnd = config.getString("onEnd", "");

    }
}
