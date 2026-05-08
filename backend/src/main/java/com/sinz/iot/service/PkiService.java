package com.sinz.iot.service;

import com.sinz.iot.dto.CertificateAuthRequest;
import com.sinz.iot.dto.IssueCertRequest;
import com.sinz.iot.dto.RevokeCertRequest;
import com.sinz.iot.entity.Device;
import com.sinz.iot.entity.DeviceCertificate;
import com.sinz.iot.repository.DeviceCertificateRepository;
import com.sinz.iot.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.bouncycastle.openssl.jcajce.JcaPEMWriter;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.StringWriter;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * PKI 与设备证书安全服务。
 *
 * <p>实现 Root CA 初始化、设备证书签发、证书吊销、证书认证、防克隆校验和安全芯片模拟。
 * 注意：演示环境会把设备私钥返回给前端，真实生产必须由设备安全芯片生成私钥，平台只签 CSR。</p>
 */
@Service
@RequiredArgsConstructor
public class PkiService {

    private final DeviceRepository deviceRepo;
    private final DeviceCertificateRepository certRepo;

    /** CA证书文件路径；Docker环境会挂载 EMQX 使用的同一套 CA。 */
    @Value("${app.pki.ca-cert-file:}")
    private String caCertFile;

    /** CA私钥文件路径；仅演示环境使用，生产应放在 HSM/KMS。 */
    @Value("${app.pki.ca-key-file:}")
    private String caKeyFile;

    /** 演示 Root CA 密钥对，生产环境应放在 HSM/KMS。 */
    private KeyPair caKeyPair;

    /** 演示 Root CA 证书。 */
    private X509Certificate caCertificate;

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    /**
     * 签发设备证书。
     *
     * @param request 证书签发请求
     * @return 证书、私钥、CA证书、序列号等信息
     */
    @Transactional
    public Map<String, Object> issueDeviceCertificate(IssueCertRequest request) {
        ensureCaReady();
        Device device = deviceRepo.findBySn(request.sn())
                .orElseThrow(() -> new IllegalArgumentException("设备不存在，必须先完成PCBA烧录/白名单导入"));

        if (!Objects.equals(device.getChipId(), request.chipId())) {
            throw new IllegalArgumentException("chipId 与出厂烧录记录不一致，疑似克隆设备");
        }

        try {
            int validDays = Optional.ofNullable(request.validDays()).orElse(3650);
            KeyPair deviceKeyPair = generateRsaKeyPair();
            BigInteger serial = new BigInteger(128, new SecureRandom()).abs();
            X500Name issuer = new X500Name(caCertificate.getSubjectX500Principal().getName());
            X500Name subject = new X500Name("CN=" + request.sn() + ",OU=" + request.chipId() + ",O=Sinz IoT");
            Date notBefore = new Date();
            Date notAfter = Date.from(LocalDateTime.now().plusDays(validDays).atZone(ZoneId.systemDefault()).toInstant());

            JcaX509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                    issuer,
                    serial,
                    notBefore,
                    notAfter,
                    subject,
                    deviceKeyPair.getPublic()
            );
            ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                    .setProvider("BC")
                    .build(caKeyPair.getPrivate());
            X509CertificateHolder holder = builder.build(signer);
            X509Certificate deviceCert = new JcaX509CertificateConverter()
                    .setProvider("BC")
                    .getCertificate(holder);

            String certPem = toPem(deviceCert);
            String privateKeyPem = toPem(deviceKeyPair.getPrivate());
            String caPem = toPem(caCertificate);
            String fingerprint = sha256(Base64.getEncoder().encodeToString(deviceCert.getEncoded()));

            DeviceCertificate saved = certRepo.save(DeviceCertificate.builder()
                    .sn(request.sn())
                    .chipId(request.chipId())
                    .secureElementType(Optional.ofNullable(request.secureElementType()).orElse("SOFTWARE_DEMO"))
                    .certSerial(serial.toString(16))
                    .subject(subject.toString())
                    .certPem(certPem)
                    .privateKeyPem(privateKeyPem)
                    .caCertPem(caPem)
                    .fingerprintSha256(fingerprint)
                    .revoked(false)
                    .issuedAt(LocalDateTime.now())
                    .expiresAt(LocalDateTime.now().plusDays(validDays))
                    .build());

            return Map.of(
                    "sn", saved.getSn(),
                    "chipId", saved.getChipId(),
                    "certSerial", saved.getCertSerial(),
                    "fingerprintSha256", saved.getFingerprintSha256(),
                    "secureElementType", saved.getSecureElementType(),
                    "certPem", saved.getCertPem(),
                    "privateKeyPem", saved.getPrivateKeyPem(),
                    "caCertPem", saved.getCaCertPem(),
                    "mtlsUrl", "mqtts://localhost:8883",
                    "notice", "演示环境返回私钥；生产环境应由设备SE/TPM生成私钥并上传CSR"
            );
        } catch (Exception e) {
            throw new IllegalStateException("签发设备证书失败", e);
        }
    }

    /**
     * 证书认证和防克隆校验。
     *
     * <p>EMQX mTLS 会先校验证书链；这里负责业务层校验：证书是否吊销、证书是否属于该SN、chipId是否匹配。</p>
     */
    public Map<String, Object> verifyCertificate(CertificateAuthRequest request) {
        Device device = deviceRepo.findBySn(request.sn())
                .orElseThrow(() -> new IllegalArgumentException("设备不存在"));
        DeviceCertificate cert = certRepo.findByCertSerial(request.certSerial())
                .orElseThrow(() -> new IllegalArgumentException("证书不存在"));

        if (Boolean.TRUE.equals(cert.getRevoked())) {
            throw new IllegalArgumentException("证书已吊销：" + cert.getRevokeReason());
        }
        if (!Objects.equals(cert.getSn(), request.sn())) {
            throw new IllegalArgumentException("证书不属于该设备SN");
        }
        if (!Objects.equals(device.getChipId(), request.chipId()) || !Objects.equals(cert.getChipId(), request.chipId())) {
            throw new IllegalArgumentException("chipId 不匹配，疑似复制证书或克隆设备");
        }
        if (cert.getExpiresAt() != null && cert.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("证书已过期");
        }

        return Map.of(
                "allow", true,
                "sn", request.sn(),
                "certSerial", request.certSerial(),
                "chipId", request.chipId(),
                "secureElementType", Optional.ofNullable(cert.getSecureElementType()).orElse("UNKNOWN"),
                "message", "证书有效，chipId 匹配，防克隆校验通过"
        );
    }

    /**
     * 吊销设备证书。
     *
     * @param request 吊销请求
     * @return 吊销后的证书记录
     */
    @Transactional
    public DeviceCertificate revokeCertificate(RevokeCertRequest request) {
        DeviceCertificate cert = certRepo.findByCertSerial(request.certSerial())
                .orElseThrow(() -> new IllegalArgumentException("证书不存在"));
        cert.setRevoked(true);
        cert.setRevokeReason(request.reason());
        cert.setRevokedAt(LocalDateTime.now());
        return certRepo.save(cert);
    }

    /** 查询某台设备的证书列表。 */
    public List<DeviceCertificate> listDeviceCertificates(String sn) {
        return certRepo.findBySnOrderByIdDesc(sn);
    }

    /** 查询证书吊销列表（CRL演示）。 */
    public List<Map<String, Object>> crl() {
        return certRepo.findAll().stream()
                .filter(c -> Boolean.TRUE.equals(c.getRevoked()))
                .map(c -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("certSerial", c.getCertSerial());
                    item.put("sn", c.getSn());
                    item.put("reason", c.getRevokeReason());
                    item.put("revokedAt", c.getRevokedAt());
                    return item;
                })
                .toList();
    }

    /** 返回演示 CA 证书。 */
    public Map<String, Object> ca() {
        ensureCaReady();
        try {
            return Map.of("caCertPem", toPem(caCertificate), "subject", caCertificate.getSubjectX500Principal().getName());
        } catch (Exception e) {
            throw new IllegalStateException("读取CA证书失败", e);
        }
    }

    /** 确保演示 Root CA 已经初始化。 */
    private synchronized void ensureCaReady() {
        if (caKeyPair != null && caCertificate != null) {
            return;
        }
        try {
            if (caCertFile != null && !caCertFile.isBlank()
                    && caKeyFile != null && !caKeyFile.isBlank()
                    && new File(caCertFile).exists() && new File(caKeyFile).exists()) {
                caCertificate = loadCertificate(caCertFile);
                PrivateKey privateKey = loadPrivateKey(caKeyFile);
                caKeyPair = new KeyPair(caCertificate.getPublicKey(), privateKey);
                return;
            }

            caKeyPair = generateRsaKeyPair();
            BigInteger serial = new BigInteger(128, new SecureRandom()).abs();
            X500Name subject = new X500Name("CN=Sinz-IoT-Demo-Root-CA,O=Sinz IoT");
            Date notBefore = new Date();
            Date notAfter = Date.from(LocalDateTime.now().plusYears(20).atZone(ZoneId.systemDefault()).toInstant());
            JcaX509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                    subject,
                    serial,
                    notBefore,
                    notAfter,
                    subject,
                    caKeyPair.getPublic()
            );
            ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                    .setProvider("BC")
                    .build(caKeyPair.getPrivate());
            caCertificate = new JcaX509CertificateConverter()
                    .setProvider("BC")
                    .getCertificate(builder.build(signer));
        } catch (Exception e) {
            throw new IllegalStateException("初始化Root CA失败", e);
        }
    }

    /** 从 PEM 文件加载 CA 证书。 */
    private X509Certificate loadCertificate(String file) throws Exception {
        try (FileInputStream input = new FileInputStream(file)) {
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            return (X509Certificate) factory.generateCertificate(input);
        }
    }

    /** 从 PEM 文件加载 PKCS#8 私钥。 */
    private PrivateKey loadPrivateKey(String file) throws Exception {
        try (PEMParser parser = new PEMParser(new FileReader(file))) {
            Object object = parser.readObject();
            JcaPEMKeyConverter converter = new JcaPEMKeyConverter().setProvider("BC");
            if (object instanceof org.bouncycastle.asn1.pkcs.PrivateKeyInfo privateKeyInfo) {
                return converter.getPrivateKey(privateKeyInfo);
            }
            throw new IllegalArgumentException("不支持的CA私钥格式，请使用PKCS#8 PEM");
        }
    }

    /** 生成 RSA 密钥对。 */
    private KeyPair generateRsaKeyPair() throws GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    /** 把证书或私钥转换为 PEM 文本。 */
    private String toPem(Object object) throws Exception {
        StringWriter writer = new StringWriter();
        try (JcaPEMWriter pemWriter = new JcaPEMWriter(writer)) {
            pemWriter.writeObject(object);
        }
        return writer.toString();
    }

    /** SHA256 计算工具。 */
    private String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA256计算失败", e);
        }
    }
}
