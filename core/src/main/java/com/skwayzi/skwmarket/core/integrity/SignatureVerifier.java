package com.skwayzi.skwmarket.core.integrity;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;

/** RSA/SHA-256 verification using only {@code java.security} (available since Android 1.6). */
public final class SignatureVerifier {

    private static final String ALGORITHM = "SHA256withRSA";

    private SignatureVerifier() {
    }

    /** Parses an X.509 DER-encoded RSA public key. */
    public static PublicKey rsaPublicKey(byte[] x509Der) {
        if (x509Der == null) {
            throw new IllegalArgumentException("x509Der == null");
        }
        try {
            KeyFactory kf = KeyFactory.getInstance("RSA");
            return kf.generatePublic(new X509EncodedKeySpec(x509Der));
        } catch (GeneralSecurityException ex) {
            throw new IllegalArgumentException("Invalid RSA public key", ex);
        }
    }

    public static boolean verifyRsaSha256(byte[] data, byte[] signature, PublicKey key) {
        if (data == null || signature == null || key == null) {
            return false;
        }
        try {
            Signature s = Signature.getInstance(ALGORITHM);
            s.initVerify(key);
            s.update(data);
            return s.verify(signature);
        } catch (GeneralSecurityException ex) {
            return false;
        }
    }
}
