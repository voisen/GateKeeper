package com.voisen.gatekeeper.security;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 管理端密码编码：前端 SHA-256 摘要 + 服务端 HmacSHA256(salt, digest) 存储。
 */
@Component
public class AdminPasswordEncoder {

    public static final Pattern CLIENT_DIGEST_PATTERN = Pattern.compile("^[a-fA-F0-9]{64}$");

    private static final int SALT_BYTES = 16;
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final SecureRandom secureRandom = new SecureRandom();

    public EncodedPassword encode(String clientDigest) {
        validateClientDigest(clientDigest);
        byte[] salt = new byte[SALT_BYTES];
        secureRandom.nextBytes(salt);
        return new EncodedPassword(encodeSalt(salt), hmac(clientDigest, salt));
    }

    public boolean matches(String clientDigest, String saltEncoded, String storedHash) {
        if (!StringUtils.hasText(clientDigest) || !StringUtils.hasText(saltEncoded) || !StringUtils.hasText(storedHash)) {
            return false;
        }
        if (!CLIENT_DIGEST_PATTERN.matcher(clientDigest).matches()) {
            return false;
        }
        try {
            byte[] salt = decodeSalt(saltEncoded);
            String computed = hmac(clientDigest, salt);
            return MessageDigest.isEqual(
                    computed.getBytes(StandardCharsets.UTF_8),
                    storedHash.getBytes(StandardCharsets.UTF_8));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public void validateClientDigest(String clientDigest) {
        if (!StringUtils.hasText(clientDigest) || !CLIENT_DIGEST_PATTERN.matcher(clientDigest).matches()) {
            throw new IllegalArgumentException("Invalid password digest");
        }
    }

    private String hmac(String clientDigest, byte[] salt) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(salt, HMAC_ALGORITHM));
            byte[] digest = mac.doFinal(clientDigest.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute password HMAC", ex);
        }
    }

    private String encodeSalt(byte[] salt) {
        return HexFormat.of().formatHex(salt);
    }

    private byte[] decodeSalt(String saltEncoded) {
        return HexFormat.of().parseHex(saltEncoded);
    }

    public record EncodedPassword(String salt, String hash) {
    }
}
