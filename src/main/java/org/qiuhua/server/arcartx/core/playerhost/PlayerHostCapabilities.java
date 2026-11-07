package org.qiuhua.server.arcartx.core.playerhost;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 客户端能力协商。
 * 缺失能力列表表示旧客户端；格式非法时返回 null，由调用方决定是否拒绝握手。
 */
public final class PlayerHostCapabilities {

    /** 支持自定义玩家宿主协议 */
    public static final String CUSTOM_PLAYER_HOST = "custom_player_host_v1";

    /** 支持按 render_roots 筛选时装渲染根 */
    public static final String COSTUME_RENDER_ROOTS = "custom_costume_render_roots_v1";

    private static final Pattern CAPABILITY_PATTERN = Pattern.compile("[a-z][a-z0-9_.-]{0,63}");
    private static final int MAX_CAPABILITIES = 64;

    private PlayerHostCapabilities() {
    }

    /**
     * 解析客户端能力列表。
     *
     * @param values 客户端上报的能力列表，null 表示旧客户端
     * @return 不可变能力集合；格式非法时返回 null
     */
    public static Set<String> parse(List<String> values) {
        if (values == null) {
            return Collections.emptySet();
        }
        if (values.size() > MAX_CAPABILITIES) {
            return null;
        }
        Set<String> result = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null || !CAPABILITY_PATTERN.matcher(value).matches()) {
                return null;
            }
            result.add(value);
        }
        return Collections.unmodifiableSet(result);
    }
}
