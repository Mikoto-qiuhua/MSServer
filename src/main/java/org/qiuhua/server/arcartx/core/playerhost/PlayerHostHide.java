package org.qiuhua.server.arcartx.core.playerhost;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 宿主几何隐藏范围。
 * parts 隐藏整个部位（HEAD/BODY/LEGS/FEET/OTHER），bones 只隐藏精确骨骼自身。
 */
public final class PlayerHostHide {

    private final List<String> parts;

    private final List<String> bones;

    public PlayerHostHide() {
        this(Collections.emptyList(), Collections.emptyList());
    }

    public PlayerHostHide(List<String> parts, List<String> bones) {
        this.parts = Collections.unmodifiableList(new ArrayList<>(parts));
        this.bones = Collections.unmodifiableList(new ArrayList<>(bones));
    }

    /**
     * 明确不隐藏任何宿主几何。
     */
    public static PlayerHostHide none() {
        return new PlayerHostHide();
    }

    public List<String> getParts() {
        return parts;
    }

    public List<String> getBones() {
        return bones;
    }
}
