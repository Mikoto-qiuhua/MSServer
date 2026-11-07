package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;

/**
 * 单个动态时装槽的穿戴数据。
 */
@Getter
@EqualsAndHashCode
public final class PlayerHostCostume {

    /** 时装模型 ID */
    private final String model;

    /** 与宿主骨架的绑定方式 */
    private final PlayerHostBinding binding;

    /** 可选的隐藏配置 */
    private final PlayerHostHide hide;

    /** 该时装模型的渲染根骨骼筛选，空表示使用模型默认根 */
    @SerializedName("render_roots")
    @JsonAdapter(PlayerHostRenderRootsAdapter.class)
    private final List<String> renderRoots;

    public PlayerHostCostume(String model) {
        this(model, new PlayerHostBinding(), null, null);
    }

    public PlayerHostCostume(String model, PlayerHostBinding binding) {
        this(model, binding, null, null);
    }

    public PlayerHostCostume(String model, PlayerHostBinding binding, PlayerHostHide hide) {
        this(model, binding, hide, null);
    }

    public PlayerHostCostume(String model, PlayerHostBinding binding,
                             PlayerHostHide hide, List<String> renderRoots) {
        this.model = model;
        this.binding = binding;
        this.hide = hide;
        this.renderRoots = renderRoots;
    }
}
