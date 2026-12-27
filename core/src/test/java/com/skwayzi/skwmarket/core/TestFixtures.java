package com.skwayzi.skwmarket.core;

import com.skwayzi.skwmarket.core.catalog.AppEntry;
import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.device.DeviceProfile;

/** Shared test fixtures. */
public final class TestFixtures {

    public static final String SHA_A = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
    public static final String SHA_B = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

    private TestFixtures() {
    }

    /** Default legacy-ish device: Android 2.3.3, ARMv7, 240 dpi, 512 MB RAM. */
    public static DeviceProfile.Builder device(int sdkInt) {
        return DeviceProfile.builder()
                .manufacturer("HTC")
                .model("Desire")
                .androidRelease("2.3.3")
                .sdkInt(sdkInt)
                .abis("armeabi-v7a", "armeabi")
                .densityDpi(240)
                .ramMb(512)
                .freeStorageMb(1024)
                .glEsVersion(0x00020000);
    }

    public static AppVersion.Builder version(int versionCode, int minSdk) {
        return AppVersion.builder()
                .versionCode(versionCode)
                .versionName("1." + versionCode)
                .minSdk(minSdk)
                .size(2L * 1024L * 1024L)
                .apk("org.example.app_" + versionCode + ".apk")
                .sha256(SHA_A)
                .signerSha256(SHA_B)
                .addedAt(1790000000L);
    }

    public static AppEntry app(String packageName, AppVersion... versions) {
        AppEntry.Builder b = AppEntry.builder()
                .packageName(packageName)
                .name(packageName)
                .summary("Summary of " + packageName)
                .category("tools")
                .license("GPL-3.0");
        for (AppVersion v : versions) {
            b.version(v);
        }
        return b.build();
    }
}
