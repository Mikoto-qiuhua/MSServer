package org.qiuhua.server.arcartx.core.config.modellink;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class ModelLinkData {

    @SerializedName(value="targetModelID")
    private String targetModelID = "";

    @SerializedName(value="import")
    private List<String> importList = new ArrayList();



}
