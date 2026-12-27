package com.skwayzi.skwmarket.core.integrity;

import com.skwayzi.skwmarket.core.catalog.CatalogIndex;
import com.skwayzi.skwmarket.core.catalog.IndexJson;
import com.skwayzi.skwmarket.core.json.JsonException;

import java.io.UnsupportedEncodingException;
import java.security.PublicKey;

/**
 * Verifies the detached signature of a catalog index.
 *
 * <p>The signature is computed over the canonical UTF-8 bytes of the index
 * ({@link IndexJson#toCanonicalJson(CatalogIndex)}).</p>
 */
public final class IndexVerifier {

    private IndexVerifier() {
    }

    public static byte[] canonicalBytes(CatalogIndex index) {
        if (index == null) {
            throw new IllegalArgumentException("index == null");
        }
        return utf8(IndexJson.toCanonicalJson(index));
    }

    /** Verifies an already parsed index against the pinned repository public key. */
    public static boolean verify(CatalogIndex index, byte[] signature, PublicKey repoKey) {
        if (index == null || signature == null || repoKey == null) {
            return false;
        }
        return SignatureVerifier.verifyRsaSha256(canonicalBytes(index), signature, repoKey);
    }

    /**
     * Parses raw index JSON, canonicalizes it and verifies the signature.
     * Returns false on malformed JSON as well as on a bad signature.
     */
    public static boolean verifyJson(String indexJson, byte[] signature, PublicKey repoKey) {
        if (indexJson == null || signature == null || repoKey == null) {
            return false;
        }
        try {
            CatalogIndex index = IndexJson.parse(indexJson);
            return verify(index, signature, repoKey);
        } catch (JsonException ex) {
            return false;
        }
    }

    private static byte[] utf8(String s) {
        try {
            return s.getBytes("UTF-8");
        } catch (UnsupportedEncodingException ex) {
            throw new IllegalStateException("UTF-8 unavailable", ex);
        }
    }
}
