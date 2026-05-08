package com.sinz.iot.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 设备安全与固件校验工具服务。
 *
 * <p>演示项目使用 HMAC-SHA256 做设备签名校验，使用 SHA256 做固件完整性校验。
 * 生产环境中建议将私钥放入 KMS/HSM，不要写在代码或配置文件中。</p>
 */
@Service
public class CryptoService {

    /**
     * 计算字符串的 SHA256 十六进制摘要。
     *
     * @param text 待计算文本
     * @return 小写十六进制 SHA256
     */
    public String sha256Hex(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte b : bytes) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (Exception e) {
            throw new IllegalStateException("计算SHA256失败", e);
        }
    }

    /**
     * 使用 HMAC-SHA256 生成设备签名。
     *
     * @param secret 设备一机一密 DeviceSecret
     * @param payload 参与签名的明文
     * @return Base64 编码的签名
     */
    public String hmacSha256(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("计算HMAC签名失败", e);
        }
    }

    /**
     * 校验设备签名是否正确。
     *
     * @param secret 设备密钥
     * @param payload 签名原文
     * @param sign 客户端上传签名
     * @return true 表示签名正确
     */
    public boolean verifyHmac(String secret, String payload, String sign) {
        return hmacSha256(secret, payload).equals(sign);
    }
}
