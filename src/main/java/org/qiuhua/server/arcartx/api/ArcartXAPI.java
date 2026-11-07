package org.qiuhua.server.arcartx.api;

import org.qiuhua.server.arcartx.ArcartX;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostProfiles;

/**
 * ArcartX 对外接口入口。
 */
public final class ArcartXAPI {

    private ArcartXAPI() {
    }

    /**
     * 获取玩家宿主配置注册表。
     * 批量注册/注销后调用 {@link PlayerHostProfiles#syncPlayers()} 同步在线客户端。
     */
    public static PlayerHostProfiles getPlayerHostRegistry() {
        return ArcartX.getPlayerHostProfiles();
    }
}
