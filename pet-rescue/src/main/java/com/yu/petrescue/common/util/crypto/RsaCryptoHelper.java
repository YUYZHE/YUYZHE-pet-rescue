package com.yu.petrescue.common.util.crypto;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

/**
 * RSA 加解密工具，用于前端密码加密传输。
 * <p>
 * 服务启动时自动生成 2048 位 RSA 密钥对，公钥通过接口暴露给前端，
 * 私钥用于解密前端加密后的密码，解密后再走 BCrypt 校验流程。
 * </p>
 */
@Slf4j
@Component
public class RsaCryptoHelper {

    @Getter
    private String publicKey;

    private java.security.PrivateKey privateKey;

    @PostConstruct
    public void init() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair keyPair = generator.generateKeyPair();
            String base64 = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
            this.publicKey = toPem("PUBLIC KEY", base64);
            this.privateKey = keyPair.getPrivate();
            log.info("RSA 密钥对已生成（PEM 格式）");
        } catch (Exception e) {
            log.error("RSA 密钥对生成失败", e);
            throw new RuntimeException("RSA 密钥对初始化失败", e);
        }
    }

    /**
     * 将 Base64 密钥转换为 PEM 格式，兼容前端 JSEncrypt 库。
     */
    private static String toPem(String type, String base64) {
        StringBuilder sb = new StringBuilder();
        sb.append("-----BEGIN ").append(type).append("-----\n");
        for (int i = 0; i < base64.length(); i += 64) {
            sb.append(base64, i, Math.min(i + 64, base64.length())).append('\n');
        }
        sb.append("-----END ").append(type).append("-----\n");
        return sb.toString();
    }

    /**
     * 使用私钥解密 Base64 编码的密文。
     *
     * @param encryptedBase64 Base64 编码的 RSA 密文
     * @return 解密后的明文；解密失败返回 null
     */
    public String decrypt(String encryptedBase64) {
        try {
            Cipher cipher = Cipher.getInstance("RSA");
            cipher.init(Cipher.DECRYPT_MODE, privateKey);
            byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(encryptedBase64));
            return new String(decrypted, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("RSA 解密失败", e);
            return null;
        }
    }
}
