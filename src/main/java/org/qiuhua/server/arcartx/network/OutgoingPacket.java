package org.qiuhua.server.arcartx.network;

import org.qiuhua.server.arcartx.network.message.DecodeType;

import java.security.Key;

/** 已序列化的出站消息快照，不持有玩家或可变业务对象。 */
record OutgoingPacket(int id, int code, DecodeType decodeType, String packetJson, Key aesKey, long pendingBytes) {
}
