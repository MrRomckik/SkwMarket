package com.skwayzi.skwmarket.core.integrity;

import com.skwayzi.skwmarket.core.TestFixtures;
import com.skwayzi.skwmarket.core.catalog.AppEntry;
import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.catalog.CatalogIndex;
import com.skwayzi.skwmarket.core.catalog.IndexJson;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.UnsupportedEncodingException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class IntegrityTest {

    private static byte[] utf8(String s) {
        try {
            return s.getBytes("UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static KeyPair rsaKeyPair() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        return gen.generateKeyPair();
    }

    private static byte[] sign(byte[] data, PrivateKey key) throws Exception {
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(key);
        s.update(data);
        return s.sign();
    }

    private static CatalogIndex sampleIndex() {
        AppVersion v1 = TestFixtures.version(1, 4).build();
        AppVersion v2 = TestFixtures.version(2, 8).build();
        AppEntry app = TestFixtures.app("org.example.app", v1, v2);
        return CatalogIndex.builder()
                .repoId("main").repoName("SkwMarket").generatedAt(1790000000L)
                .app(app).build();
    }

    @Test
    public void sha256KnownVectors() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                Sha256.hash(new byte[0]));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                Sha256.hash(utf8("abc")));
    }

    @Test
    public void sha256StreamAndFileMatchByteHash() throws Exception {
        byte[] data = utf8("some data to hash in chunks");
        String expected = Sha256.hash(data);
        assertEquals(expected, Sha256.hash(new ByteArrayInputStream(data)));

        File temp = File.createTempFile("skwmarket-test", ".bin");
        try {
            FileOutputStream out = new FileOutputStream(temp);
            try {
                out.write(data);
            } finally {
                out.close();
            }
            assertEquals(expected, Sha256.hashFile(temp));
        } finally {
            temp.delete();
        }
    }

    @Test
    public void signatureVerifiesAndRejectsTampering() throws Exception {
        KeyPair keys = rsaKeyPair();
        CatalogIndex index = sampleIndex();
        byte[] signature = sign(IndexVerifier.canonicalBytes(index), keys.getPrivate());

        assertTrue(IndexVerifier.verify(index, signature, keys.getPublic()));

        // Parsed public key from X.509 DER works the same.
        PublicKey parsedKey = SignatureVerifier.rsaPublicKey(keys.getPublic().getEncoded());
        assertTrue(IndexVerifier.verify(index, signature, parsedKey));

        // Different key -> false.
        KeyPair other = rsaKeyPair();
        assertFalse(IndexVerifier.verify(index, signature, other.getPublic()));

        // Tampered content -> false.
        CatalogIndex tampered = CatalogIndex.builder()
                .repoId("main").repoName("SkwMarket").generatedAt(1790000000L)
                .app(TestFixtures.app("org.example.app",
                        TestFixtures.version(1, 4).versionName("1.0-hacked").build()))
                .build();
        assertFalse(IndexVerifier.verify(tampered, signature, keys.getPublic()));

        // Corrupted signature -> false.
        byte[] badSig = new byte[signature.length];
        System.arraycopy(signature, 0, badSig, 0, signature.length);
        badSig[10] ^= 0x01;
        assertFalse(IndexVerifier.verify(index, badSig, keys.getPublic()));
    }

    @Test
    public void verifyJsonAcceptsPrettyFormAndRejectsGarbage() throws Exception {
        KeyPair keys = rsaKeyPair();
        CatalogIndex index = sampleIndex();
        byte[] signature = sign(IndexVerifier.canonicalBytes(index), keys.getPrivate());

        // Non-canonical formatting on the wire is fine: signature covers canonical bytes.
        String pretty = IndexJson.toJson(index);
        assertTrue(IndexVerifier.verifyJson(pretty, signature, keys.getPublic()));
        // Canonical form works too.
        assertTrue(IndexVerifier.verifyJson(IndexJson.toCanonicalJson(index), signature, keys.getPublic()));

        // Modified JSON value -> signature mismatch.
        String modified = pretty.replace("1.2", "9.9");
        assertFalse(IndexVerifier.verifyJson(modified, signature, keys.getPublic()));

        // Malformed or missing input -> false, not an exception.
        assertFalse(IndexVerifier.verifyJson("not json", signature, keys.getPublic()));
        assertFalse(IndexVerifier.verifyJson(null, signature, keys.getPublic()));
        assertFalse(IndexVerifier.verifyJson(pretty, null, keys.getPublic()));
        assertFalse(IndexVerifier.verifyJson(pretty, signature, null));
    }

    @Test
    public void invalidPublicKeyIsRejected() {
        try {
            SignatureVerifier.rsaPublicKey(new byte[] {1, 2, 3});
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }
}
