package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.annotations.SerializedName;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 一个宿主时装槽位的穿戴数据。
 */
public final class PlayerHostCostume {

    private final String model;

    private final PlayerHostBinding binding;

    @Nullable
    private final PlayerHostHide hide;

    @SerializedName("render_roots")
    @Nullable
    private final List<String> renderRoots;

    public PlayerHostCostume(String model) {
        this(model, new PlayerHostBinding(), null, null);
    }

    public PlayerHostCostume(String model, PlayerHostBinding binding) {
        this(model, binding, null, null);
    }

    public PlayerHostCostume(String model, PlayerHostBinding binding, @Nullable PlayerHostHide hide,
                             @Nullable List<String> renderRoots) {
        PlayerHostValidation.validateCostume(model, binding, hide, renderRoots);
        this.model = model;
        this.binding = binding;
        this.hide = hide;
        this.renderRoots = renderRoots == null
                ? null
                : Collections.unmodifiableList(new ArrayList<>(renderRoots));
    }

    public String getModel() {
        return model;
    }

    public PlayerHostBinding getBinding() {
        return binding;
    }

    @Nullable
    public PlayerHostHide getHide() {
        return hide;
    }

    @Nullable
    public List<String> getRenderRoots() {
        return renderRoots;
    }
}
