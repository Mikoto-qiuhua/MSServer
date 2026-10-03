package org.qiuhua.server.arcartx.core.config.modellink;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

public class ModelLinkSetting {

    @SerializedName(value="root")
    @Getter
    private Map<String, ModelLinkData> elements = new HashMap<>();




}
