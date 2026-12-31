package com.puch.autopunchapp.core.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import java.security.Key;
import java.security.KeyStore;
import java.security.GeneralSecurityException;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/**
 * 使用 Android Keystore 中不可导出的 AES-256 密钥加密保存敏感配置。
 *
 * <p>旧版明文值会先以 {@code commit()} 写入加密文件，再从事务所用的普通
 * SharedPreferences 中删除。即使迁移中途被终止，旧值也不会丢失。</p>
 */
public final class SecretPreferences {

    public static final String SECURE_PREFS_NAME = "autopunch_secrets";
    private static final String TAG = "SecretPreferences";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "autopunch_secrets_v1";
    private static final Object LOCK = new Object();
    // 进程级缓存：Keystore 密钥与已解密的明文，避免每次构造或重复读取都触发 Keystore 运算。
    private static volatile SecretKey cachedKey;
    private static final Map<String, String> plainCache = new HashMap<>();

    private final SharedPreferences legacy;
    private final SharedPreferences encrypted;

    public SecretPreferences(Context context, SharedPreferences legacy) {
        Context appContext = context.getApplicationContext();
        this.legacy = legacy;
        this.encrypted = appContext.getSharedPreferences(SECURE_PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * 将指定的旧版明文配置迁移到加密存储。
     *
     * <p>只处理仍留在旧偏好文件中的键；已经迁移过的键不会再次触发解密，
     * 避免每次构造 AppSettings 都产生 Keystore 运算。</p>
     */
    public void migrateAll(String... keys) {
        if (keys == null) {
            return;
        }
        for (String key : keys) {
            if (legacy.contains(key)) {
                getString(key, "");
            }
        }
    }

    public String getString(String key, String defaultValue) {
        synchronized (LOCK) {
            String cached = plainCache.get(key);
            if (cached != null) {
                return cached;
            }
            String encryptedValue = encrypted.getString(key, null);
            if (encryptedValue != null) {
                try {
                    String value = SecretValueCodec.decrypt(getOrCreateKey(), key, encryptedValue);
                    plainCache.put(key, value);
                    if (legacy.contains(key)) {
                        legacy.edit().remove(key).apply();
                    }
                    return value;
                } catch (Exception e) {
                    Log.e(TAG, "读取加密配置失败: " + key + " (" + e.getClass().getSimpleName() + ")");
                    return defaultValue;
                }
            }

            if (legacy.contains(key)) {
                Object rawValue = legacy.getAll().get(key);
                if (!(rawValue instanceof String)) {
                    legacy.edit().remove(key).apply();
                    return defaultValue;
                }
                String value = (String) rawValue;
                // 先确保密文落盘，再移除明文；加密失败时保留旧值，避免用户配置丢失。
                if (writeEncrypted(key, value)) {
                    plainCache.put(key, value);
                    legacy.edit().remove(key).apply();
                }
                return value;
            }
            return defaultValue;
        }
    }

    public void putString(String key, String value) {
        String safeValue = value != null ? value : "";
        synchronized (LOCK) {
            if (writeEncrypted(key, safeValue)) {
                plainCache.put(key, safeValue);
                if (legacy.contains(key)) {
                    legacy.edit().remove(key).apply();
                }
            }
        }
    }

    private boolean writeEncrypted(String key, String value) {
        try {
            String encoded = SecretValueCodec.encrypt(getOrCreateKey(), key, value);
            boolean stored = encrypted.edit().putString(key, encoded).commit();
            if (!stored) {
                Log.e(TAG, "加密配置写入失败: " + key);
            }
            return stored;
        } catch (Exception e) {
            Log.e(TAG, "加密配置写入失败: " + key + " (" + e.getClass().getSimpleName() + ")");
            return false;
        }
    }

    private SecretKey getOrCreateKey() throws GeneralSecurityException, java.io.IOException {
        SecretKey key = cachedKey;
        if (key != null) {
            return key;
        }
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);
        Key existing = keyStore.getKey(KEY_ALIAS, null);
        if (existing != null) {
            if (!(existing instanceof SecretKey)) {
                throw new GeneralSecurityException("密钥类型不匹配");
            }
            SecretKey secretKey = (SecretKey) existing;
            cachedKey = secretKey;
            return secretKey;
        }

        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
        generator.init(new KeyGenParameterSpec.Builder(
                KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build());
        SecretKey generated = generator.generateKey();
        cachedKey = generated;
        return generated;
    }
}
