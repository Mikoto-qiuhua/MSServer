package org.qiuhua.server.arcartx.network.encryptor;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class Base64Encryptor {

    /**
     * 将字符串进行Base64编码
     * @param data 待编码的字符串
     * @return Base64编码后的字符串
     */
    public static String base64Encrypt(String data) {
        // 获取Base64编码器
        Base64.Encoder encoder = Base64.getEncoder();

        // 将字符串转换为UTF-8字节数组
        byte[] bytes = data.getBytes(StandardCharsets.UTF_8);

        // 进行Base64编码
        byte[] encodedBytes = encoder.encode(bytes);

        // 将编码后的字节数组转换回字符串
        return new String(encodedBytes, StandardCharsets.UTF_8);
    }

    /**
     * 将字节数组进行Base64编码
     * @param data 待编码的字节数组
     * @return Base64编码后的字符串
     */
    public static String base64Encrypt(byte[] data) {
        // 对字节数组进行Base64编码
        byte[] encodedBytes = Base64.getEncoder().encode(data);

        // 将编码后的字节数组转换回字符串
        return new String(encodedBytes, StandardCharsets.UTF_8);
    }

    /**
     * 将Base64编码的字符串解码为原始字符串
     * @param data Base64编码的字符串
     * @return 解码后的原始字符串
     */
    public static String base64Decrypt(String data) {
        // 进行Base64解码
        byte[] decodedBytes = Base64.getDecoder().decode(data);

        // 将解码后的字节数组转换回字符串
        return new String(decodedBytes, StandardCharsets.UTF_8);
    }


    /**
     * 将Base64编码的字符串解码为字节数组
     * @param data Base64编码的字符串
     * @return 解码后的原始字节数组
     */
    public static byte[] base64DecryptByte(String data) {
        // 进行Base64解码并返回字节数组
        return Base64.getDecoder().decode(data);
    }


}
