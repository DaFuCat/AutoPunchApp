package com.puch.autopunchapp.core.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

public class SecretValueCodecTest {

    private static final SecretKey KEY = key((byte) 0x31);
    private static final SecretKey OTHER_KEY = key((byte) 0x42);

    @Test
    public void roundTrip_preservesUnicodeAndEmptyValues() throws Exception {
        String unicode = "账号-Test@123；Cookie: SESSDATA=abc%中文😀";
        String encrypted = SecretValueCodec.encrypt(KEY, "password", unicode);

        assertTrue(encrypted.startsWith("enc:v1:"));
        assertNotEquals(unicode, encrypted);
        assertEquals(unicode, SecretValueCodec.decrypt(KEY, "password", encrypted));
        assertEquals("", SecretValueCodec.decrypt(KEY, "empty",
                SecretValueCodec.encrypt(KEY, "empty", "")));
    }

    @Test
    public void samePlaintext_usesFreshIvAndProducesDifferentCiphertext() throws Exception {
        String first = SecretValueCodec.encrypt(KEY, "cookie", "session=secret");
        String second = SecretValueCodec.encrypt(KEY, "cookie", "session=secret");

        assertNotEquals(first, second);
        assertEquals("session=secret", SecretValueCodec.decrypt(KEY, "cookie", first));
        assertEquals("session=secret", SecretValueCodec.decrypt(KEY, "cookie", second));
    }

    @Test
    public void ciphertext_isBoundToFieldName() throws Exception {
        String encrypted = SecretValueCodec.encrypt(KEY, "password", "value");

        assertThrows(GeneralSecurityException.class,
                () -> SecretValueCodec.decrypt(KEY, "tieba_cookie", encrypted));
    }

    @Test
    public void wrongKeyAndTamperedCiphertext_areRejected() throws Exception {
        String encrypted = SecretValueCodec.encrypt(KEY, "authorization", "Bearer token");

        assertThrows(GeneralSecurityException.class,
                () -> SecretValueCodec.decrypt(OTHER_KEY, "authorization", encrypted));

        byte[] payload = Base64.getDecoder().decode(encrypted.substring("enc:v1:".length()));
        payload[payload.length - 1] ^= 0x01;
        String tampered = "enc:v1:" + Base64.getEncoder().encodeToString(payload);
        assertThrows(GeneralSecurityException.class,
                () -> SecretValueCodec.decrypt(KEY, "authorization", tampered));
    }

    @Test
    public void unsupportedOrTruncatedFormat_areRejected() {
        String invalidBase64 = "enc:v1:not-base64";
        String truncated = "enc:v1:" + Base64.getEncoder().encodeToString(new byte[] {1, 2, 3});

        assertThrows(GeneralSecurityException.class,
                () -> SecretValueCodec.decrypt(KEY, "password", "plain:value"));
        assertThrows(GeneralSecurityException.class,
                () -> SecretValueCodec.decrypt(KEY, "password", invalidBase64));
        assertThrows(GeneralSecurityException.class,
                () -> SecretValueCodec.decrypt(KEY, "password", truncated));
    }

    private static SecretKey key(byte fill) {
        byte[] bytes = new byte[32];
        Arrays.fill(bytes, fill);
        return new SecretKeySpec(bytes, "AES");
    }
}
