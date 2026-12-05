package org.qiuhua.server.arcartx.core.playerhost;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 一个宿主时装槽位的穿戴数据。
 */
public class PlayerHostCostume {

    /**
     * 时装模型 ID
     */
    @Getter
    private final String model;

    /**
     * 时装到宿主骨架的绑定方式
     */
    @Getter
    private final PlayerHostBinding binding;

    /**
     * 穿戴后需要隐藏的宿主几何，可为空
     */
    @Nullable @Getter
    private final PlayerHostHide hide;

    /**
     * 该槽位需要渲染的时装根骨骼；用于把一套时装拆给多个槽位复用
     */
    @SerializedName("render_roots")
    @Nullable @Getter
    private final List<String> renderRoots;

    /**
     * 创建最简时装：mapped 绑定，不隐藏，不限制渲染根骨骼。
     *
     * @param model 时装模型 ID
     */
    public PlayerHostCostume(String model) {
        this(model, new PlayerHostBinding(), null, null);
    }

    /**
     * 创建指定绑定的时装。
     *
     * @param model   时装模型 ID
     * @param binding 绑定方式
     */
    public PlayerHostCostume(String model, PlayerHostBinding binding) {
        this(model, binding, null, null);
    }

    /**
     * 创建完整时装数据。
     *
     * @param model       时装模型 ID
     * @param binding     绑定方式
     * @param hide        穿戴后需要隐藏的宿主几何，可为空
     * @param renderRoots 需要渲染的时装根骨骼，可为空
     */
    public PlayerHostCostume(String model, PlayerHostBinding binding, @Nullable PlayerHostHide hide, @Nullable List<String> renderRoots) {
        PlayerHostValidation.validateCostume(model, binding, hide, renderRoots);
        this.model = model;
        this.binding = binding;
        this.hide = hide;
        this.renderRoots = renderRoots == null ? null : new ArrayList<>(renderRoots);
    }

}
