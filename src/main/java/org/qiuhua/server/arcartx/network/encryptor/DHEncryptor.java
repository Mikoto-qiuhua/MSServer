package org.qiuhua.server.arcartx.network.encryptor;

import javax.crypto.KeyAgreement;
import javax.crypto.SecretKey;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

/**
 * Diffie-Hellman 加密器单例类
 * 用于生成DH密钥对和协商共享密钥
 */
public class DHEncryptor {

    /**
     * 生成Diffie-Hellman密钥对
     * @return 生成的密钥对，如果失败则返回null
     */
    public static KeyPair generateKeyPair() {
        try {
            // 创建DH密钥对生成器
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("DH");

            // 初始化密钥长度为1024位
            keyPairGenerator.initialize(2048);

            // 生成密钥对
            return keyPairGenerator.generateKeyPair();

        } catch (NoSuchAlgorithmException e) {
            // 如果DH算法不可用，打印堆栈跟踪并返回null
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 根据对方的公钥和本地的私钥生成共享密钥
     * @param publicKey 对方的公钥字节数组
     * @param privateKey 本地的私钥字节数组
     * @return 生成的AES共享密钥
     * @throws RuntimeException 如果密钥生成过程中发生异常
     */
    public static SecretKey getSecretKey(byte[] publicKey, byte[] privateKey) {
        try {
            // 设置系统属性以启用旧版KDF（密钥派生函数）
            // 这是为了兼容某些Java版本
            System.getProperties().setProperty("jdk.crypto.KeyAgreement.legacyKDF", "true");

            // 创建密钥工厂
            KeyFactory keyFactory = KeyFactory.getInstance("DH");

            // 从字节数组恢复公钥
            X509EncodedKeySpec pubKeySpec = new X509EncodedKeySpec(publicKey);
            PublicKey pubKey = keyFactory.generatePublic(pubKeySpec);

            // 从字节数组恢复私钥
            PKCS8EncodedKeySpec priKeySpec = new PKCS8EncodedKeySpec(privateKey);
            PrivateKey priKey = keyFactory.generatePrivate(priKeySpec);

            // 创建密钥协商实例
            KeyAgreement keyAgreement = KeyAgreement.getInstance("DH");

            // 用私钥初始化密钥协商
            keyAgreement.init(priKey);

            // 执行密钥协商阶段，传入公钥
            keyAgreement.doPhase(pubKey, true);

            // 生成共享密钥，指定算法为AES
            SecretKey secretKey = keyAgreement.generateSecret("AES");

            return secretKey;

        } catch (Exception e) {
            // 将检查异常转换为运行时异常抛出
            throw new RuntimeException(e);
        }
    }
}
