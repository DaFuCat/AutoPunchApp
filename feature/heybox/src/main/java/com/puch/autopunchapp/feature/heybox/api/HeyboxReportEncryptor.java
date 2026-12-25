package com.puch.autopunchapp.feature.heybox.api;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.X509EncodedKeySpec;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 小黑盒分享行为上报数据加密器
 * 对齐 heybox-daily src/report.ts 的 encryptReport 实现
 */
public class HeyboxReportEncryptor {

    private static final String PUBLIC_KEY =
            "-----BEGIN PUBLIC KEY-----\n" +
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDZgjVwAiKTjZ55nG+mW6r3TSU4\n" +
            "ECvNYqDMIS/bhCj2QaH5GI/KZb2TBp+CBvUj9SLFnmJQ0kzHzHoGZCQ88VevCffF\n" +
            "7JePGF9cmKQqotlfTKbV4oxV5iLz7JSG6b/Vg7AXtrTolNtWsa8HiB0tI0YClYaQ\n" +
            "lOXm4UxLeSxQwSFETwIDAQAB\n" +
            "-----END PUBLIC KEY-----";

    private static final String IV = "abcdefghijklmnop";

    public static class EncryptedReport {
        public final String data;
        public final String key;
        public final String sid;
        public final String time;

        public EncryptedReport(String data, String key, String sid, String time) {
            this.data = data;
            this.key = key;
            this.sid = sid;
            this.time = time;
        }
    }

    /**
     * 加密上报事件
     *
     * @param events 事件列表
     * @return 加密结果
     */
    public static EncryptedReport encryptReport(List<Map<String, Object>> events) {
        try {
            String time = String.valueOf(System.currentTimeMillis() / 1000);

            // 1. 构造 JSON
            JSONObject root = new JSONObject();
            JSONArray arr = new JSONArray();
            for (Map<String, Object> event : events) {
                arr.put(new JSONObject(event));
            }
            root.put("events", arr);
            String jsonStr = root.toString();

            // 2. Gzip 压缩
            byte[] gzipped = gzip(jsonStr.getBytes(StandardCharsets.UTF_8));

            // 3. 随机 AES key（8 bytes = 16 hex chars）
            String aesKeyHex = randomHex(16);

            // 4. AES-128-CBC 加密
            Cipher aesCipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            SecretKeySpec keySpec = new SecretKeySpec(aesKeyHex.getBytes(StandardCharsets.UTF_8), "AES");
            IvParameterSpec ivSpec = new IvParameterSpec(IV.getBytes(StandardCharsets.UTF_8));
            aesCipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec);
            byte[] encrypted = aesCipher.doFinal(gzipped);

            // 5. Base64（android 风格：每 76 字符加换行）
            String data = androidBase64(encrypted);

            // 6. RSA 加密 AES key
            X509EncodedKeySpec spec = new X509EncodedKeySpec(
                    java.util.Base64.getDecoder().decode(extractBase64Key(PUBLIC_KEY))
            );
            java.security.KeyFactory kf = java.security.KeyFactory.getInstance("RSA");
            java.security.PublicKey pubKey = kf.generatePublic(spec);
            Cipher rsaCipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            rsaCipher.init(Cipher.ENCRYPT_MODE, pubKey);
            byte[] encryptedKey = rsaCipher.doFinal(aesKeyHex.getBytes(StandardCharsets.UTF_8));

            // 7. Base64 key
            String key = androidBase64(encryptedKey);

            // 8. sid = md5(key + time) + md5(data)
            String sid = md5(key + time) + md5(data);

            return new EncryptedReport(data, key, sid, time);
        } catch (Exception e) {
            throw new RuntimeException("加密上报数据失败", e);
        }
    }

    private static byte[] gzip(byte[] data) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (GZIPOutputStream gzos = new GZIPOutputStream(baos)) {
            gzos.write(data);
        }
        return baos.toByteArray();
    }

    private static String randomHex(int length) {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(String.format("%01x", random.nextInt(16)));
        }
        return sb.toString();
    }

    /**
     * Android 风格 Base64：每 76 字符加换行，末尾也加换行
     */
    private static String androidBase64(byte[] bytes) {
        String encoded = java.util.Base64.getEncoder().encodeToString(bytes);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < encoded.length(); i += 76) {
            int end = Math.min(i + 76, encoded.length());
            sb.append(encoded, i, end);
            sb.append('\n');
        }
        return sb.toString();
    }

    private static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static String extractBase64Key(String pem) {
        return pem.replaceAll("-----BEGIN PUBLIC KEY-----", "")
                .replaceAll("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
    }
}
