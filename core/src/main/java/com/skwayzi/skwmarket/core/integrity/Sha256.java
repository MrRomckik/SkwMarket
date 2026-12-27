package com.skwayzi.skwmarket.core.integrity;

import com.skwayzi.skwmarket.core.util.Hex;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** SHA-256 helpers (hex output is lower-case). */
public final class Sha256 {

    private static final int BUFFER_SIZE = 8192;

    private Sha256() {
    }

    public static byte[] digest(byte[] data) {
        if (data == null) {
            throw new IllegalArgumentException("data == null");
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(data);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public static String hash(byte[] data) {
        return Hex.encode(digest(data));
    }

    public static String hash(InputStream in) throws IOException {
        if (in == null) {
            throw new IllegalArgumentException("in == null");
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[BUFFER_SIZE];
            int read;
            while ((read = in.read(buf)) != -1) {
                if (read > 0) {
                    md.update(buf, 0, read);
                }
            }
            return Hex.encode(md.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public static String hashFile(File file) throws IOException {
        if (file == null) {
            throw new IllegalArgumentException("file == null");
        }
        InputStream in = new FileInputStream(file);
        try {
            return hash(in);
        } finally {
            in.close();
        }
    }
}
