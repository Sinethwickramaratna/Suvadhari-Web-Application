package com.suvadhari.adminapi.common.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import com.suvadhari.adminapi.config.AppProperties;

import org.springframework.stereotype.Component;

/**
 * Encrypts national ID numbers before they are stored (users.national_id_encrypted).
 *
 * <p>AES-256-GCM with a random 96-bit IV per value, so the same NIC encrypts differently each
 * time and any change to the stored text is detected on decryption. Stored form:
 * {@code "v1:" + base64(iv || ciphertext || tag)}. The key comes from NATIONAL_ID_ENCRYPTION_KEY
 * (base64 of 32 random bytes) and must never change once data exists, or the values can no
 * longer be read; the "v1" prefix leaves room for key rotation later.
 */
@Component
public class NationalIdCipher {

    private static final String PREFIX = "v1:";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    public NationalIdCipher(AppProperties properties) {
        byte[] raw;
        try {
            raw = Base64.getDecoder().decode(properties.encryption().nationalIdKey().trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("NATIONAL_ID_ENCRYPTION_KEY must be base64", e);
        }
        if (raw.length != 32) {
            throw new IllegalStateException("NATIONAL_ID_ENCRYPTION_KEY must be 32 bytes (base64 of 32 random bytes)");
        }
        this.key = new SecretKeySpec(raw, "AES");
    }

    public String encrypt(String plain) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] sealed = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out = ByteBuffer.allocate(iv.length + sealed.length).put(iv).put(sealed).array();
            return PREFIX + Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not encrypt national ID", e);
        }
    }

    public String decrypt(String stored) {
        if (stored == null || !stored.startsWith(PREFIX)) {
            throw new IllegalArgumentException("Unknown national ID format");
        }
        try {
            byte[] in = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, in, 0, IV_BYTES));
            byte[] plain = cipher.doFinal(in, IV_BYTES, in.length - IV_BYTES);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not decrypt national ID", e);
        }
    }
}
