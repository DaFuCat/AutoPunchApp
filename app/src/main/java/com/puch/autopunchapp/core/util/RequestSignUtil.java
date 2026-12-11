package com.puch.autopunchapp.core.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * 请求签名工具类
 * 模拟官方APP的 X-Request-Sign 签名机制
 */
public class RequestSignUtil {

    private static final String SECRET = "Zx9mK2pL7qR4sZ8vW1yB5nC3dF6gH0jK";
    private static final String HEADER_NAME = "X-Request-Sign";
    private static final boolean INCLUDE_PATH = true;

    /**
     * 构建请求签名
     *
     * @param url 完整请求URL
     * @return 签名字符串，格式：timestamp.signatureHex
     */
    public static String buildRequestSign(String url) {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String path = extractPath(url);
        String data = INCLUDE_PATH ? timestamp + ":" + path : timestamp;
        String signature = hmacSha256Hex(data, SECRET);
        return timestamp + "." + signature;
    }

    /**
     * 提取请求路径（去掉QueryString）
     */
    private static String extractPath(String url) {
        if (url == null) {
            return "";
        }
        int queryStart = url.indexOf('?');
        return queryStart >= 0 ? url.substring(0, queryStart) : url;
    }

    /**
     * HMAC-SHA256 计算并转为Hex小写字符串
     */
    private static String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("HMAC-SHA256签名失败", e);
        }
    }

    public static String getHeaderName() {
        return HEADER_NAME;
    }
}
