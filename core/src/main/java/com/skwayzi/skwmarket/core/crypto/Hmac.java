package com.skwayzi.skwmarket.core.crypto;

import com.skwayzi.skwmarket.core.util.Hex;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;

/** HMAC helpers and constant-time comparison. */
public final class Hmac {

    public static final String HMAC_SHA1 = "HmacSHA1";
    public static final String HMAC_SHA256 = "HmacSHA256";

    private Hmac() {
    }

    public static byte[] hmacSha1(byte[] key, byte[] data) {
        return mac(HMAC_SHA1, key, data);
    }

    public static byte[] hmacSha256(byte[] key, byte[] data) {
        return mac(HMAC_SHA256, key, data);
    }

    public static String hmacSha1Hex(byte[] key, byte[] data) {
        return Hex.encode(hmacSha1(key, data));
    }

    public static String hmacSha256Hex(byte[] key, byte[] data) {
        return Hex.encode(hmacSha256(key, data));
    }

    private static byte[] mac(String algorithm, byte[] key, byte[] data) {
        if (key == null) {
            throw new IllegalArgumentException("key == null");
        }
        if (data == null) {
            throw new IllegalArgumentException("data == null");
        }
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(key, algorithm));
            return mac.doFinal(data);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC " + algorithm + " unavailable", ex);
        }
    }

    /** Compares two byte arrays without leaking timing information about the first mismatch. */
    public static boolean constantTimeEquals(byte[] a, byte[] b) {
        if (a == null || b == null) {
            return false;
        }
        if (a.length != b.length) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < a.length; i++) {
            diff |= a[i] ^ b[i];
        }
        return diff == 0;
    }

    /** Compares a digest against a byte array in constant time (MessageDigest.isEqual). */
    public static boolean digestsEqual(byte[] a, byte[] b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a, b);
    }
}
