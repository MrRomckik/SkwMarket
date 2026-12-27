package com.skwayzi.skwmarket.core.device;

import java.util.List;
import java.util.Locale;

/** Known CPU architecture names used by Android APKs. */
public final class Abi {

    public static final String ARMEABI = "armeabi";
    public static final String ARMEABI_V7A = "armeabi-v7a";
    public static final String ARM64_V8A = "arm64-v8a";
    public static final String MIPS = "mips";
    public static final String MIPS64 = "mips64";
    public static final String X86 = "x86";
    public static final String X86_64 = "x86_64";

    private Abi() {
    }

    public static String normalize(String abi) {
        if (abi == null) {
            return "";
        }
        return abi.trim().toLowerCase(Locale.US);
    }

    public static boolean isKnown(String abi) {
        String n = normalize(abi);
        return ARMEABI.equals(n) || ARMEABI_V7A.equals(n) || ARM64_V8A.equals(n)
                || MIPS.equals(n) || MIPS64.equals(n) || X86.equals(n) || X86_64.equals(n);
    }

    /** Returns true if the two ABI lists have at least one common ABI (case-insensitive). */
    public static boolean intersects(List<String> left, List<String> right) {
        if (left == null || right == null) {
            return false;
        }
        for (String a : left) {
            String na = normalize(a);
            for (String b : right) {
                if (na.equals(normalize(b))) {
                    return true;
                }
            }
        }
        return false;
    }
}
