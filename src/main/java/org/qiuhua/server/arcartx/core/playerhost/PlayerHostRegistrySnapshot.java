package org.qiuhua.server.arcartx.core.playerhost;

import java.util.Collections;
import java.util.Map;

/**
 * 玩家宿主配置注册表快照。
 * revision 在配置内容实际变化时递增，供客户端判断是否需要刷新。
 */
public record PlayerHostRegistrySnapshot(long revision, Map<String, Map<String, Object>> profiles) {

    public PlayerHostRegistrySnapshot {
        profiles = profiles == null ? Collections.emptyMap() : Collections.unmodifiableMap(profiles);
    }

    public static PlayerHostRegistrySnapshot empty() {
        return new PlayerHostRegistrySnapshot(0L, Collections.emptyMap());
    }
}
