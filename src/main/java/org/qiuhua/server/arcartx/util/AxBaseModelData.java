package org.qiuhua.server.arcartx.util;

import lombok.Getter;
import net.minestom.server.coordinate.Vec;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.StringUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

public class AxBaseModelData implements Cloneable {


    /**
     * 模型id
     */
    @Getter
    private final String id;

    /**
     * 模型大小
     */
    @Getter
    private final double scale;

    /**
     * 碰撞箱
     * 客户端碰撞箱大小,交互触发大小
     * 这个关系到可见范围 高,宽
     */
    @Getter
    private final Vec displayBox;



    public AxBaseModelData(String id, double scale, double displayBoxWidth, double displayBoxHeight){
        this.id = id;
        this.scale = scale;
        this.displayBox = new Vec(displayBoxWidth, displayBoxHeight);
    }

    public AxBaseModelData(ConfigurationSection config){
        id = config.getString("id", "");
        scale = config.getDouble("scale", 1);
        String displayBox = config.getString("displayBox", "0,0").replaceAll(" ", "");
        String[] boxSplit = displayBox.split(",");
        if(boxSplit.length == 2){
            this.displayBox = new Vec(StringUtils.stringToDouble(boxSplit[0]), StringUtils.stringToDouble(boxSplit[1]));
        }else {
            this.displayBox = new Vec(0, 0);
        }
    }

    public double getDisplayBoxWidth(){
        return displayBox.x();
    }
    public double getDisplayBoxHeight(){
        return displayBox.z();
    }


    @Nullable
    public AxBaseModelData clone(){
        try {
            return (AxBaseModelData) super.clone();
        } catch (CloneNotSupportedException e) {
            MSLogger.error("克隆AX模型配置对象失败", e);
        }
        return null;
    }


}
