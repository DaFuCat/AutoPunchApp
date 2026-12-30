package com.puch.autopunchapp.core.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * 敏感配置值的 AES-GCM 加解密格式。
 *
 * <p>密文格式为 {@code enc:v1:base64(ivLength || iv || ciphertext || tag)}。加密时由底层
 * 密钥提供方生成随机 IV；Android Keystore 不允许调用方为其指定加密 IV。字段名作为附加认证
 * 数据，防止将一条配置的密文复制到另一个字段后仍能解密。</p>
 */
public final class SecretValueCodec {

    private static final String PREFIX = "enc:v1:";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int TAG_BITS = 128;

    private SecretValueCodec() {
    }

    public static String encrypt(SecretKey key, String fieldName, String plaintext)
            throws GeneralSecurityException {
        if (key == null || fieldName == null || plaintext == null) {
            throw new IllegalArgumentException("加密参数不能为空");
        }
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        // 不传入 IV：Android Keystore 会在安全硬件/系统内生成随机 IV 并返回。
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] iv = cipher.getIV();
        if (iv == null || iv.length == 0 || iv.length > 255) {
            throw new GeneralSecurityException("加密提供方返回了无效的 IV");
        }
        cipher.updateAAD(additionalData(fieldName));
        byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        byte[] payload = new byte[1 + iv.length + encrypted.length];
        payload[0] = (byte) iv.length;
        System.arraycopy(iv, 0, payload, 1, iv.length);
        System.arraycopy(encrypted, 0, payload, 1 + iv.length, encrypted.length);
        return PREFIX + Base64.getEncoder().encodeToString(payload);
    }

    public static String decrypt(SecretKey key, String fieldName, String encoded)
            throws GeneralSecurityException {
        if (key == null || fieldName == null || encoded == null) {
            throw new IllegalArgumentException("解密参数不能为空");
        }
        if (!encoded.startsWith(PREFIX)) {
            throw new GeneralSecurityException("不支持的密文格式");
        }

        byte[] payload;
        try {
            payload = Base64.getDecoder().decode(encoded.substring(PREFIX.length()));
        } catch (IllegalArgumentException e) {
            throw new GeneralSecurityException("密文编码无效", e);
        }
        if (payload.length < 1) {
            throw new GeneralSecurityException("密文长度无效");
        }
        int ivLength = payload[0] & 0xff;
        if (ivLength == 0 || payload.length < 1 + ivLength + TAG_BITS / 8) {
            throw new GeneralSecurityException("密文长度无效");
        }

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, key,
                new GCMParameterSpec(TAG_BITS, Arrays.copyOfRange(payload, 1, 1 + ivLength)));
        cipher.updateAAD(additionalData(fieldName));
        byte[] plaintext = cipher.doFinal(payload, 1 + ivLength, payload.length - 1 - ivLength);
        return new String(plaintext, StandardCharsets.UTF_8);
    }

    private static byte[] additionalData(String fieldName) {
        return ("autopunch-secret:v1:" + fieldName).getBytes(StandardCharsets.UTF_8);
    }
}
