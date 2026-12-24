package com.puch.autopunchapp.feature.heybox.api;

import com.puch.autopunchapp.core.util.CryptoUtil;

import java.security.SecureRandom;
import java.util.Locale;

/**
 * 小黑盒 Web 端签名算法（Java 移植版）
 * 参考：Cansiny0320/heybox-daily 中的 webSignature 实现
 * 纯字符映射 + MD5 + 位运算，无原生依赖
 */
public final class HeyboxWebSignature {

    private static final String ALPHABET = "AB45STUVWZEFGJ6CH01D237IXYPQRKLMN89";
    private static final SecureRandom RANDOM = new SecureRandom();

    private HeyboxWebSignature() {
    }

    /**
     * 生成 Web 端请求签名参数
     *
     * @param path API 路径，如 /task/list_v2/
     * @return 包含 hkey、_time、nonce 的签名结果
     */
    public static SignatureResult sign(String path) {
        long time = System.currentTimeMillis() / 1000;
        byte[] nonceBytes = new byte[16];
        RANDOM.nextBytes(nonceBytes);
        String nonce = bytesToHex(nonceBytes).toUpperCase(Locale.ROOT);
        return sign(path, time, nonce);
    }

    static SignatureResult sign(String path, long time, String nonce) {
        String part1 = mapChars(String.valueOf(time + 1), ALPHABET.substring(0, ALPHABET.length() - 2));
        String part2 = mapChars(normalizePath(path), ALPHABET);
        String part3 = mapChars(nonce, ALPHABET);

        // 交错混合
        StringBuilder mixed = new StringBuilder();
        int maxLen = Math.max(part1.length(), Math.max(part2.length(), part3.length()));
        for (int i = 0; i < maxLen; i++) {
            if (i < part1.length()) mixed.append(part1.charAt(i));
            if (i < part2.length()) mixed.append(part2.charAt(i));
            if (i < part3.length()) mixed.append(part3.charAt(i));
        }

        String mixed20 = mixed.substring(0, Math.min(20, mixed.length()));
        String digest = CryptoUtil.md5(mixed20);
        String digestLast6 = digest.substring(digest.length() - 6);

        int[] input = new int[6];
        for (int i = 0; i < 6; i++) {
            input[i] = digestLast6.charAt(i);
        }

        int tail = input[4] + input[5];

        int[][] transforms = {
                {s(input[0]), c(input[1]), k(input[2]), triple(input[3])},
                {c(input[0]), k(input[1]), triple(input[2]), s(input[3])},
                {k(input[0]), triple(input[1]), s(input[2]), c(input[3])},
                {triple(input[0]), s(input[1]), c(input[2]), k(input[3])}
        };

        int total = tail;
        for (int row = 0; row < 4; row++) {
            int rowXor = 0;
            for (int col = 0; col < 4; col++) {
                rowXor ^= transforms[row][col];
            }
            total += rowXor;
        }

        String hkeyPrefix = mapChars(digest.substring(0, 5), ALPHABET.substring(0, ALPHABET.length() - 4));
        String hkeySuffix = String.format(Locale.ROOT, "%02d", Math.abs(total) % 100);

        return new SignatureResult(hkeyPrefix + hkeySuffix, String.valueOf(time), nonce);
    }

    /**
     * 规范化路径：确保以 / 开头和结尾
     */
    static String normalizePath(String path) {
        if (path == null || path.isEmpty()) return "/";
        String trimmed = path.trim();
        StringBuilder sb = new StringBuilder();
        if (!trimmed.startsWith("/")) sb.append("/");
        sb.append(trimmed);
        if (!trimmed.endsWith("/")) sb.append("/");
        return sb.toString();
    }

    /**
     * 将文本按字符映射到目标字符集
     */
    static String mapChars(String text, String chars) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            int idx = text.charAt(i) % chars.length();
            sb.append(chars.charAt(idx));
        }
        return sb.toString();
    }

    // 位运算函数（与 JS 版对应）
    static int doubleOp(int n) {
        return (n & 128) != 0 ? ((n << 1) ^ 27) & 255 : (n << 1) & 255;
    }

    static int triple(int n) {
        return doubleOp(n) ^ n;
    }

    static int k(int n) {
        return triple(doubleOp(n));
    }

    static int c(int n) {
        return k(triple(doubleOp(n)));
    }

    static int s(int n) {
        return c(n) ^ k(n) ^ triple(n);
    }

    static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        }
        return sb.toString();
    }

    /**
     * 签名结果封装
     */
    public static class SignatureResult {
        public final String hkey;
        public final String time;
        public final String nonce;

        public SignatureResult(String hkey, String time, String nonce) {
            this.hkey = hkey;
            this.time = time;
            this.nonce = nonce;
        }
    }
}
