package org.qiuhua.server.arcartx.network.encryptor;

import lombok.Getter;
import lombok.Setter;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.SecureRandom;
import java.util.Locale;

public class AESEncryptor {


    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    /**
     * GCM 推荐 IV 长度
     */
    private static final int GCM_IV_LENGTH = 12;

    /**
     * 认证标签位长度
     */
    private static final int GCM_TAG_BITS = 128;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public static final Companion Companion = new Companion();

    @Getter @Setter
    private Key aesKey;


    /**
     * AES-GCM 加密（字节数组）
     * <p>
     * 生成随机 IV，使用 GCM 模式加密，返回 IV + 密文 的拼接数组。
     *
     * @param input 明文数据
     * @return 加密后的字节数组（IV + 密文）
     * @throws GeneralSecurityException 加密异常
     */
    private byte[] encryptAES(byte[] input) throws GeneralSecurityException {
        // 生成随机 IV
        byte[] iv = new byte[GCM_IV_LENGTH];
        SECURE_RANDOM.nextBytes(iv);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_BITS, iv));

        byte[] cipherText = cipher.doFinal(input);

        // 拼接 IV 和密文
        byte[] result = new byte[iv.length + cipherText.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(cipherText, 0, result, iv.length, cipherText.length);
        return result;
    }


    /**
     * AES-GCM 解密（字节数组）
     * <p>
     * 从输入中提取前 12 字节作为 IV，剩余部分为密文，进行 GCM 解密。
     *
     * @param input 密文（IV + 密文）
     * @return 解密后的明文
     * @throws GeneralSecurityException 解密异常或长度不足
     */
    private byte[] decryptAES(byte[] input) throws GeneralSecurityException {
        if (input.length < GCM_IV_LENGTH) {
            throw new GeneralSecurityException("密文长度不足");
        }

        // 提取 IV
        byte[] iv = new byte[GCM_IV_LENGTH];
        System.arraycopy(input, 0, iv, 0, GCM_IV_LENGTH);

        // 提取密文
        int cipherTextLen = input.length - GCM_IV_LENGTH;
        byte[] cipherText = new byte[cipherTextLen];
        System.arraycopy(input, GCM_IV_LENGTH, cipherText, 0, cipherTextLen);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_BITS, iv));

        return cipher.doFinal(cipherText);
    }

    /**
     * 加密字符串为十六进制字符串
     *
     * @param data 待加密的原始字符串（UTF-8）
     * @return 加密后的十六进制字符串，失败返回 null
     */
    public String encode(String data) {
        try {
            byte[] plain = data.getBytes(StandardCharsets.UTF_8);
            byte[] encrypted = encryptAES(plain);
            return Companion.parseByte2HexStr(encrypted);
        } catch (GeneralSecurityException e) {
            return null;
        }
    }

    /**
     * 解密十六进制字符串
     *
     * @param data 十六进制格式的加密字符串
     * @return 解密后的原始字符串，失败返回 null
     */
    public String decode(String data) {
        try {
            byte[] encrypted = Companion.parseHexStr2Byte(data);
            if (encrypted == null) {
                return null;
            }
            byte[] plain = decryptAES(encrypted);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            return null;
        }
    }




    /**
     * 伴生对象，提供字节数组与十六进制字符串之间的转换
     */
    public static final class Companion {

        private Companion() {
        }

        /**
         * 将字节数组转换为大写十六进制字符串
         *
         * @param buf 字节数组
         * @return 十六进制字符串
         */
        public String parseByte2HexStr(byte[] buf) {
            StringBuilder sb = new StringBuilder();
            for (byte b : buf) {
                String hex = Integer.toHexString(b & 0xFF);
                if (hex.length() == 1) {
                    hex = "0" + hex;
                }
                sb.append(hex.toUpperCase(Locale.getDefault()));
            }
            return sb.toString();
        }

        /**
         * 将十六进制字符串转换为字节数组
         *
         * @param hexStr 十六进制字符串（可为空）
         * @return 字节数组，若输入为空则返回 null
         */
        public byte[] parseHexStr2Byte(String hexStr) {
            if (hexStr == null || hexStr.isEmpty()) {
                return null;
            }

            int len = hexStr.length();
            byte[] result = new byte[len / 2];
            for (int i = 0; i < len / 2; i++) {
                int high = Integer.parseInt(hexStr.substring(i * 2, i * 2 + 1), 16);
                int low = Integer.parseInt(hexStr.substring(i * 2 + 1, i * 2 + 2), 16);
                result[i] = (byte) (high * 16 + low);
            }
            return result;
        }
    }

}
