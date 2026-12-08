package org.qiuhua.server.module.player;

public enum PlayerState {
    Unauthenticated, //未登入
    Authenticating, //账号记录已读取 等待登入
    Authenticated, //已登入
    LoadingPlayerData, //加载数据中
    Ready //已就绪
}
