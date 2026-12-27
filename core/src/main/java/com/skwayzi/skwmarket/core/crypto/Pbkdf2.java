package com.skwayzi.skwmarket.core.crypto;

import com.skwayzi.skwmarket.core.util.Hex;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;

/**
 * PBKDF2 with HMAC-SHA1 (RFC 2898) implemented on top of {@code Mac}, because
 * {@code SecretKeyFactory} PBKDF2 is not available on Android 1.6.
 */
public final class Pbkdf2 {

    private static final String HMAC = "HmacSHA1";
    private static final int HASH_LEN = 20;

    private Pbkdf2() {
    }

    /**
     * @param password   password bytes (UTF-8 of the password)
     * @param salt       random salt
     * @param iterations iteration count, >= 1
     * @param dkLen      derived key length in bytes, >= 1
     */
    public static byte[] derive(byte[] password, byte[] salt, int iterations, int dkLen) {
        if (password == null) {
            throw new IllegalArgumentException("password == null");
        }
        if (salt == null) {
            throw new IllegalArgumentException("salt == null");
        }
        if (iterations < 1) {
            throw new IllegalArgumentException("iterations must be >= 1");
        }
        if (dkLen < 1) {
            throw new IllegalArgumentException("dkLen must be >= 1");
        }
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(password, HMAC));
            int blocks = (dkLen + HASH_LEN - 1) / HASH_LEN;
            byte[] out = new byte[dkLen];
            int offset = 0;
            for (int block = 1; block <= blocks; block++) {
                byte[] input = new byte[salt.length + 4];
                System.arraycopy(salt, 0, input, 0, salt.length);
                input[salt.length] = (byte) (block >>> 24);
                input[salt.length + 1] = (byte) (block >>> 16);
                input[salt.length + 2] = (byte) (block >>> 8);
                input[salt.length + 3] = (byte) block;

                byte[] u = mac.doFinal(input);
                byte[] t = new byte[HASH_LEN];
                System.arraycopy(u, 0, t, 0, HASH_LEN);
                for (int i = 1; i < iterations; i++) {
                    u = mac.doFinal(u);
                    for (int j = 0; j < t.length; j++) {
                        t[j] ^= u[j];
                    }
                }
                int take = Math.min(t.length, dkLen - offset);
                System.arraycopy(t, 0, out, offset, take);
                offset += take;
            }
            return out;
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC-SHA1 unavailable", ex);
        }
    }

    public static String deriveHex(byte[] password, byte[] salt, int iterations, int dkLen) {
        return Hex.encode(derive(password, salt, iterations, dkLen));
    }
}
