package com.skwayzi.skwmarket.core.crypto;

import com.skwayzi.skwmarket.core.util.Hex;
import org.junit.Test;

import java.io.UnsupportedEncodingException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class CryptoTest {

    private static byte[] utf8(String s) {
        try {
            return s.getBytes("UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---- RFC 6070 PBKDF2-HMAC-SHA1 test vectors ----

    @Test
    public void pbkdf2Rfc6070Vector1() {
        assertEquals("0c60c80f961f0e71f3a9b524af6012062fe037a6",
                Pbkdf2.deriveHex(utf8("password"), utf8("salt"), 1, 20));
    }

    @Test
    public void pbkdf2Rfc6070Vector2() {
        assertEquals("ea6c014dc72d6f8ccd1ed92ace1d41f0d8de8957",
                Pbkdf2.deriveHex(utf8("password"), utf8("salt"), 2, 20));
    }

    @Test
    public void pbkdf2Rfc6070Vector3() {
        assertEquals("4b007901b765489abead49d926f721d065a429c1",
                Pbkdf2.deriveHex(utf8("password"), utf8("salt"), 4096, 20));
    }

    @Test
    public void pbkdf2Rfc6070MultiBlockVector() {
        String password = "passwordPASSWORDpassword";
        String salt = "saltSALTsaltSALTsaltSALTsaltSALTsalt";
        assertEquals("3d2eec4fe41c849b80c8d83662c0e44a8b291a964cf2f07038",
                Pbkdf2.deriveHex(utf8(password), utf8(salt), 4096, 25));
    }

    @Test
    public void pbkdf2Rfc6070NullBytesVector() {
        byte[] password = new byte[] {'p', 'a', 's', 's', 0, 'w', 'o', 'r', 'd'};
        byte[] salt = new byte[] {'s', 'a', 0, 'l', 't'};
        assertEquals("56fa6aa75548099dcc37d7f03425e0c3",
                Pbkdf2.deriveHex(password, salt, 4096, 16));
    }

    @Test
    public void pbkdf2ValidatesArguments() {
        try {
            Pbkdf2.derive(utf8("p"), utf8("s"), 0, 20);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            Pbkdf2.derive(utf8("p"), utf8("s"), 1, 0);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    // ---- RFC 4231 / RFC 2202 HMAC vectors ----

    @Test
    public void hmacSha256Rfc4231Case1() {
        byte[] key = new byte[20];
        for (int i = 0; i < key.length; i++) {
            key[i] = 0x0b;
        }
        assertEquals("b0344c61d8db38535ca8afceaf0bf12b881dc200c9833da726e9376c2e32cff7",
                Hmac.hmacSha256Hex(key, utf8("Hi There")));
    }

    @Test
    public void hmacSha1Rfc2202Case1() {
        byte[] key = new byte[20];
        for (int i = 0; i < key.length; i++) {
            key[i] = 0x0b;
        }
        assertEquals("b617318655057264e28bc0b6fb378c8ef146be00",
                Hmac.hmacSha1Hex(key, utf8("Hi There")));
    }

    @Test
    public void constantTimeEquals() {
        assertTrue(Hmac.constantTimeEquals(new byte[] {1, 2, 3}, new byte[] {1, 2, 3}));
        assertFalse(Hmac.constantTimeEquals(new byte[] {1, 2, 3}, new byte[] {1, 2, 4}));
        assertFalse(Hmac.constantTimeEquals(new byte[] {1, 2}, new byte[] {1, 2, 3}));
        assertFalse(Hmac.constantTimeEquals(null, new byte[] {1}));
    }

    @Test
    public void hexRoundTrip() {
        byte[] data = new byte[] {0, 1, 15, 16, (byte) 127, (byte) 128, (byte) 255};
        String hex = Hex.encode(data);
        assertEquals("00010f107f80ff", hex);
        byte[] back = Hex.decode(hex);
        assertEquals(data.length, back.length);
        for (int i = 0; i < data.length; i++) {
            assertEquals(data[i], back[i]);
        }
        assertEquals("00010f107f80ff", Hex.encode(Hex.decode("00010F107F80FF")));
        try {
            Hex.decode("0");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            Hex.decode("zz");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }
}
