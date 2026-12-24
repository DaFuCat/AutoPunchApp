package com.puch.autopunchapp.feature.heybox.api;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Random;
import java.util.TimeZone;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 小黑盒 Native 签名算法（APP 1.3.398 / shader 14）
 * 从 heybox-daily 的 native-algorithm.ts 移植到 Java
 * 使用自定义 SHA-512/HMAC 变体，与官方 native so 库输出一致
 */
public class HeyboxNativeSignature {

    // ==================== SHA-512 常量 ====================

    private static final long[] K = {
        0x428a2f98d728ae22L, 0x7137449123ef65cdL, 0xb5c0fbcfec4d3b2fL, 0xe9b5dba58189dbbcL,
        0x3956c25bf348b538L, 0x59f111f1b605d019L, 0x923f82a4af194f9bL, 0xab1c5ed5da6d8118L,
        0xd807aa98a3030242L, 0x12835b0145706fbeL, 0x243185be4ee4b28cL, 0x550c7dc3d5ffb4e2L,
        0x72be5d74f27b896fL, 0x80deb1fe3b1696b1L, 0x9bdc06a725c71235L, 0xc19bf174cf692694L,
        0xe49b69c19ef14ad2L, 0xefbe4786384f25e3L, 0xfc19dc68b8cd5b5L, 0x240ca1cc77ac9c65L,
        0x2de92c6f592b0275L, 0x4a7484aa6ea6e483L, 0x5cb0a9dcbd41fbd4L, 0x76f988da831153b5L,
        0x983e5152ee66dfabL, 0xa831c66d2db43210L, 0xb00327c898fb213fL, 0xbf597fc7beef0ee4L,
        0xc6e00bf33da88fc2L, 0xd5a79147930aa725L, 0x6ca6351e003826fL, 0x142929670a0e6e70L,
        0x27b70a8546d22ffcL, 0x2e1b21385c26c926L, 0x4d2c6dfc5ac42aedL, 0x53380d139d95b3dfL,
        0x650a73548baf63deL, 0x766a0abb3c77b2a8L, 0x81c2c92e47edaee6L, 0x92722c851482353bL,
        0xa2bfe8a14cf10364L, 0xa81a664bbc423001L, 0xc24b8b70d0f89791L, 0xc76c51a30654be30L,
        0xd192e819d6ef5218L, 0xd69906245565a910L, 0xf40e35855771202aL, 0x106aa07032bbd1b8L,
        0x19a4c116b8d2d0c8L, 0x1e376c085141ab53L, 0x2748774cdf8eeb99L, 0x34b0bcb5e19b48a8L,
        0x391c0cb3c5c95a63L, 0x4ed8aa4ae3418acbL, 0x5b9cca4f7763e373L, 0x682e6ff3d6b2b8a3L,
        0x748f82ee5defb2fcL, 0x78a5636f43172f60L, 0x84c87814a1f0ab72L, 0x8cc702081a6439ecL,
        0x7ba0ea2d98160007L, 0x7eabf2d0c21f964aL, 0x8dbe8d038b409545L, 0x90bb1721582e8285L,
        0x99a2ad45936d4e61L, 0x9f86e289fe03e73aL, 0xa84c4472faa9a82fL, 0xb3df34fce89e0532L,
        0xb99bb8d7b173534fL, 0xbc76cbab1aea1f9cL, 0xc226a69a780f3cc3L, 0xd304f19aa233957dL,
        0xde1be20a212129ddL, 0xe39bb43755141950L, 0xee84927cea48ddd2L, 0xf3edd2773c523b67L,
        0xfbfdfe53a8d32f2aL, 0xbee2c7ab77e9e25L, 0xe90181cf1b09e56L, 0x25f57204c725bed8L,
    };

    private static final long[] IV = {
        0x6a09e667f3bcc908L, 0xbb67ae8584caa73bL, 0x3c6ef372fe94f82bL, 0xa54ff53a5f1d36f1L,
        0x510e527fade682d1L, 0x9b05688c2b3e6c1fL, 0x1f83d9abfb41bd6bL, 0x5be0cd19137e2179L
    };

    private static final byte[] HKEY_KEY = "LFEJGJJOKCEHODNMNFIKKONFBKIHJFKB".getBytes(StandardCharsets.US_ASCII);
    private static final String DAILY_ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    // ==================== 位运算辅助 ====================

    private static long ror(long x, int bits) {
        return ((x >>> bits) | (x << (64 - bits)));
    }

    private static long S0(long x) {
        return ror(x, 21) ^ ror(x, 31) ^ ror(x, 39);
    }

    private static long S1(long x) {
        return ror(x, 14) ^ ror(x, 18) ^ ror(x, 41);
    }

    private static long s0(long x) {
        return ror(x, 1) ^ ror(x, 8) ^ (x >>> 7);
    }

    private static long s1(long x) {
        return ror(x, 38) ^ ror(x, 55) ^ (x >>> 6);
    }

    /** 自定义 Ch（与标准 SHA-512 不同） */
    private static long Ch(long x, long y, long z) {
        return (x & (y ^ z)) ^ y;
    }

    private static long Maj(long x, long y, long z) {
        return (x & (y | z)) | (y & z);
    }

    private static void writeBigUInt64BE(byte[] buf, long value, int offset) {
        for (int i = 0; i < 8; i++) {
            buf[offset + 7 - i] = (byte) (value & 0xFF);
            value >>>= 8;
        }
    }

    private static long readBigUInt64BE(byte[] buf, int offset) {
        long value = 0;
        for (int i = 0; i < 8; i++) {
            value = (value << 8) | (buf[offset + i] & 0xFFL);
        }
        return value;
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] result = new byte[a.length + b.length];
        System.arraycopy(a, 0, result, 0, a.length);
        System.arraycopy(b, 0, result, a.length, b.length);
        return result;
    }

    // ==================== 自定义 SHA-512 ====================

    private static byte[] customSHA512(byte[] input) {
        byte[] data = input.clone();
        int size = (int) Math.ceil((data.length + 1 + 16) / 128.0) * 128;
        byte[] padded = new byte[size];
        System.arraycopy(data, 0, padded, 0, data.length);
        padded[data.length] = (byte) 0x80;
        long bits = (long) data.length * 8L;
        writeBigUInt64BE(padded, 0L, size - 16);
        writeBigUInt64BE(padded, bits, size - 8);

        long[] state = IV.clone();

        for (int offset = 0; offset < size; offset += 128) {
            long[] W = new long[80];
            for (int i = 0; i < 16; i++) {
                W[i] = readBigUInt64BE(padded, offset + i * 8);
            }
            for (int i = 16; i < 80; i++) {
                W[i] = s1(W[i - 2]) + W[i - 7] + s0(W[i - 15]) + W[i - 16];
            }

            long a = state[0], b = state[1], c = state[2], d = state[3];
            long e = state[4], f = state[5], g = state[6], h = state[7];

            for (int i = 0; i < 80; i++) {
                long t1 = h + S1(e) + Ch(e, f, g) + K[i] + W[i];
                long t2 = S0(a) + Maj(a, b, c);
                h = g;
                g = f;
                f = e;
                e = d + t1;
                d = c;
                c = b;
                b = a;
                a = t1 + t2;
            }

            state[0] += a;
            state[1] += b;
            state[2] += c;
            state[3] += d;
            state[4] += e;
            state[5] += f;
            state[6] += g;
            state[7] += h;
        }

        byte[] out = new byte[64];
        for (int i = 0; i < 8; i++) {
            writeBigUInt64BE(out, state[i], i * 8);
        }
        return out;
    }

    // ==================== 自定义 HMAC-SHA512 ====================

    private static byte[] customHmacSHA512(byte[] keyInput, byte[] data) {
        byte[] key = keyInput.clone();
        if (key.length > 128) {
            key = customSHA512(key);
        }
        byte[] ipad = new byte[128];
        byte[] opad = new byte[128];
        Arrays.fill(ipad, (byte) 0x52);
        Arrays.fill(opad, (byte) 0x6c);
        for (int i = 0; i < key.length; i++) {
            ipad[i] ^= key[i];
            opad[i] ^= key[i];
        }
        return customSHA512(concat(opad, customSHA512(concat(ipad, data))));
    }

    // ==================== eE2 / eE3 编码 ====================

    private static byte[] eE2(String input) {
        byte[] bytes = input.getBytes(StandardCharsets.UTF_8);
        int nul = -1;
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] == 0) {
                nul = i;
                break;
            }
        }
        int len = Math.min(127, nul < 0 ? bytes.length : nul);
        byte[] output = Arrays.copyOf(bytes, len);
        for (int i = 0; i < output.length; i++) {
            int c = output[i] & 0xFF;
            int x = (c & 0x7f) ^ 0x37;
            output[i] = (byte) (x == 0 || (i + 1) % 3 == 0 ? ((c & 7) << 4) ^ 0x37 : x);
        }
        return output;
    }

    private static byte[] eE3(String input) {
        byte[] output = eE2(input);
        for (int i = 0; i < output.length; i++) {
            int c = output[i] & 0xFF;
            int x = (c & 0x7f) ^ 0x46;
            output[i] = (byte) (x == 0 || (i + 1) % 5 == 0 ? ((c & 31) << 2) ^ 0x46 : x);
        }
        return output;
    }

    // ==================== Nonce 生成 ====================

    private static int utcDateKey(long timeSeconds) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.setTimeInMillis(timeSeconds * 1000);
        return cal.get(Calendar.YEAR) * 10000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH);
    }

    private static String dailyNonceAlphabet(long timeSeconds) {
        int day = utcDateKey(timeSeconds);
        StringBuilder sb = new StringBuilder(32);
        for (int i = 0; i < 32; i++) {
            sb.append(DAILY_ALPHABET.charAt((day + 705 + i * 7) % 62));
        }
        return sb.toString();
    }

    public static String makeNativeNonce(long timeSeconds) {
        String alphabet = dailyNonceAlphabet(timeSeconds);
        StringBuilder sb = new StringBuilder(32);
        Random random = new Random();
        for (int i = 0; i < 32; i++) {
            sb.append(alphabet.charAt(random.nextInt(32)));
        }
        return sb.toString();
    }

    // ==================== CRC32 / Hex ====================

    private static long reflectedCrc32(byte[] bytes, long polynomial) {
        long crc = 0xffffffffL;
        for (byte b : bytes) {
            crc ^= (b & 0xFFL);
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc >>> 1) ^ ((crc & 1) == 1 ? polynomial : 0);
            }
        }
        return (crc ^ 0xffffffffL) >>> 0;
    }

    private static String hex(long value) {
        return Long.toHexString(value).toUpperCase();
    }

    // ==================== 路径规范化 ====================

    public static String normalizePath(String path) {
        String[] parts = path.split("/");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                sb.append("/").append(part);
            }
        }
        sb.append("/");
        return sb.toString();
    }

    // ==================== 主签名函数 ====================

    /**
     * 生成 Native 签名
     *
     * @param path      API endpoint 路径（如 "/account/login_code/"）
     * @param time      Unix 时间戳（秒）
     * @param debugInfo device_id + heybox_id 拼接
     * @param osVersion 操作系统版本（如 "17"）
     * @param version   App 版本（如 "1.3.398"）
     * @return 签名结果
     */
    public static NativeSignature signNative(String path, long time, String debugInfo,
                                              String osVersion, String version) {
        String normPath = normalizePath(path);
        String timeStr = String.valueOf(time);

        // 标准 HMAC-SHA512
        byte[] digest;
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(HKEY_KEY, "HmacSHA512"));
            digest = mac.doFinal((normPath + timeStr + debugInfo).getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("HMAC-SHA512 初始化失败", e);
        }

        // 自定义 HMAC-SHA512
        byte[] hash = customHmacSHA512(
                eE2(normPath + timeStr),
                eE3(debugInfo + osVersion + version)
        );
        String hashHex = bytesToHex(hash);

        return new NativeSignature(
                timeStr,
                makeNativeNonce(time),
                hex(reflectedCrc32(digest, 0x88a4b5a0L)),
                "14:" + hex(reflectedCrc32(hashHex.getBytes(StandardCharsets.US_ASCII), 0xad350290L))
        );
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xFF));
        }
        return sb.toString();
    }

    // ==================== 结果类 ====================

    public static class NativeSignature {
        public final String _time;
        public final String nonce;
        public final String hkey;
        public final String _rnd;

        public NativeSignature(String _time, String nonce, String hkey, String _rnd) {
            this._time = _time;
            this.nonce = nonce;
            this.hkey = hkey;
            this._rnd = _rnd;
        }
    }
}
