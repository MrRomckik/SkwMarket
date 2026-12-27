package com.skwayzi.skwmarket.core.integrity;

/** Metadata extracted from an APK archive, used to verify it against the catalog index. */
public final class ApkInfo {

    private final String packageName;
    private final int versionCode;
    private final String versionName;
    private final String signerSha256;

    public ApkInfo(String packageName, int versionCode, String versionName, String signerSha256) {
        this.packageName = packageName;
        this.versionCode = versionCode;
        this.versionName = versionName;
        this.signerSha256 = signerSha256;
    }

    public String getPackageName() {
        return packageName;
    }

    public int getVersionCode() {
        return versionCode;
    }

    public String getVersionName() {
        return versionName;
    }

    public String getSignerSha256() {
        return signerSha256;
    }
}
