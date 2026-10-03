package org.qiuhua.server.arcartx.network;

import org.qiuhua.server.arcartx.network.encryptor.AESEncryptor;
import org.qiuhua.server.arcartx.network.encryptor.Base64Encryptor;
import org.qiuhua.server.arcartx.network.message.DecodeType;
import org.qiuhua.server.arcartx.util.ByteArrayUtils;
import org.qiuhua.server.arcartx.util.JsonUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class OutgoingPacketEncoder {

    private static final int MAX_FRAGMENT_LENGTH = 30000;

    private OutgoingPacketEncoder() {
    }

    static List<byte[]> encode(OutgoingPacket packet) {
        String payload;
        if (packet.decodeType() == DecodeType.AES) {
            AESEncryptor encryptor = new AESEncryptor();
            encryptor.setAesKey(packet.aesKey());
            payload = encryptor.encode(packet.packetJson());
            if (payload == null) {
                throw new IllegalStateException("AES 加密出站消息失败");
            }
        } else {
            payload = Base64Encryptor.base64Encrypt(packet.packetJson());
        }

        int fragmentCount = Math.max(1, (payload.length() + MAX_FRAGMENT_LENGTH - 1) / MAX_FRAGMENT_LENGTH);
        List<byte[]> frames = new ArrayList<>(fragmentCount);
        for (int part = 0; part < fragmentCount; part++) {
            int start = part * MAX_FRAGMENT_LENGTH;
            int end = Math.min(start + MAX_FRAGMENT_LENGTH, payload.length());

            BaseMessage message = new BaseMessage();
            message.setType(packet.decodeType().getId());
            message.setId(packet.id());
            message.setCode(packet.code());
            message.setPart(part);
            message.setSize(fragmentCount);
            message.setMessage(payload.substring(start, end));

            byte[] json = JsonUtils.toJson(message).getBytes(StandardCharsets.UTF_8);
            byte[] compressed = ByteArrayUtils.compressIfNeeded(json);
            byte[] frame = new byte[compressed.length + 1];
            frame[0] = (byte) NetWorkManager.COMPRESSED_FLAG;
            System.arraycopy(compressed, 0, frame, 1, compressed.length);
            frames.add(frame);
        }
        return frames;
    }
}
