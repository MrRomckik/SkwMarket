package com.skwayzi.skwmarket.core.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A single version of an application in the catalog. */
public final class AppVersion {

    private final int versionCode;
    private final String versionName;
    private final int minSdk;
    private final Integer maxSdk;
    private final boolean nativeCode;
    private final List<String> abis;
    private final List<Integer> densities;
    private final Integer minRamMb;
    private final Integer minGlEs;
    private final long size;
    private final String apk;
    private final String sha256;
    private final String signerSha256;
    private final List<String> permissions;
    private final long addedAt;

    private AppVersion(Builder b) {
        this.versionCode = b.versionCode;
        this.versionName = b.versionName;
        this.minSdk = b.minSdk;
        this.maxSdk = b.maxSdk;
        this.nativeCode = b.nativeCode;
        this.abis = Collections.unmodifiableList(new ArrayList<String>(b.abis));
        this.densities = Collections.unmodifiableList(new ArrayList<Integer>(b.densities));
        this.minRamMb = b.minRamMb;
        this.minGlEs = b.minGlEs;
        this.size = b.size;
        this.apk = b.apk;
        this.sha256 = b.sha256;
        this.signerSha256 = b.signerSha256;
        this.permissions = Collections.unmodifiableList(new ArrayList<String>(b.permissions));
        this.addedAt = b.addedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public int getVersionCode() {
        return versionCode;
    }

    public String getVersionName() {
        return versionName;
    }

    public int getMinSdk() {
        return minSdk;
    }

    public Integer getMaxSdk() {
        return maxSdk;
    }

    public boolean isNativeCode() {
        return nativeCode;
    }

    public List<String> getAbis() {
        return abis;
    }

    /** Supported screen densities in dpi; empty means "any". */
    public List<Integer> getDensities() {
        return densities;
    }

    public Integer getMinRamMb() {
        return minRamMb;
    }

    public Integer getMinGlEs() {
        return minGlEs;
    }

    public long getSize() {
        return size;
    }

    public String getApk() {
        return apk;
    }

    public String getSha256() {
        return sha256;
    }

    public String getSignerSha256() {
        return signerSha256;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    public long getAddedAt() {
        return addedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AppVersion)) {
            return false;
        }
        AppVersion v = (AppVersion) o;
        return versionCode == v.versionCode
                && versionName.equals(v.versionName)
                && minSdk == v.minSdk
                && eq(maxSdk, v.maxSdk)
                && nativeCode == v.nativeCode
                && abis.equals(v.abis)
                && densities.equals(v.densities)
                && eq(minRamMb, v.minRamMb)
                && eq(minGlEs, v.minGlEs)
                && size == v.size
                && apk.equals(v.apk)
                && sha256.equals(v.sha256)
                && signerSha256.equals(v.signerSha256)
                && permissions.equals(v.permissions)
                && addedAt == v.addedAt;
    }

    @Override
    public int hashCode() {
        int r = versionCode;
        r = 31 * r + versionName.hashCode();
        r = 31 * r + minSdk;
        r = 31 * r + (maxSdk != null ? maxSdk.hashCode() : 0);
        r = 31 * r + (nativeCode ? 1 : 0);
        r = 31 * r + abis.hashCode();
        r = 31 * r + densities.hashCode();
        r = 31 * r + (minRamMb != null ? minRamMb.hashCode() : 0);
        r = 31 * r + (minGlEs != null ? minGlEs.hashCode() : 0);
        r = 31 * r + (int) (size ^ (size >>> 32));
        r = 31 * r + apk.hashCode();
        r = 31 * r + sha256.hashCode();
        r = 31 * r + signerSha256.hashCode();
        r = 31 * r + permissions.hashCode();
        r = 31 * r + (int) (addedAt ^ (addedAt >>> 32));
        return r;
    }

    private static boolean eq(Object a, Object b) {
        return a == null ? b == null : a.equals(b);
    }

    @Override
    public String toString() {
        return "AppVersion{" + versionName + " (" + versionCode + "), minSdk=" + minSdk + "}";
    }

    public static final class Builder {
        private int versionCode = -1;
        private String versionName;
        private int minSdk = -1;
        private Integer maxSdk;
        private boolean nativeCode;
        private final List<String> abis = new ArrayList<String>();
        private final List<Integer> densities = new ArrayList<Integer>();
        private Integer minRamMb;
        private Integer minGlEs;
        private long size = -1;
        private String apk;
        private String sha256;
        private String signerSha256;
        private final List<String> permissions = new ArrayList<String>();
        private long addedAt;

        private Builder() {
        }

        public Builder versionCode(int v) {
            this.versionCode = v;
            return this;
        }

        public Builder versionName(String v) {
            this.versionName = v;
            return this;
        }

        public Builder minSdk(int v) {
            this.minSdk = v;
            return this;
        }

        public Builder maxSdk(Integer v) {
            this.maxSdk = v;
            return this;
        }

        public Builder nativeCode(boolean v) {
            this.nativeCode = v;
            return this;
        }

        public Builder abis(List<String> v) {
            this.abis.clear();
            if (v != null) {
                this.abis.addAll(v);
            }
            return this;
        }

        public Builder densities(List<Integer> v) {
            this.densities.clear();
            if (v != null) {
                this.densities.addAll(v);
            }
            return this;
        }

        public Builder minRamMb(Integer v) {
            this.minRamMb = v;
            return this;
        }

        public Builder minGlEs(Integer v) {
            this.minGlEs = v;
            return this;
        }

        public Builder size(long v) {
            this.size = v;
            return this;
        }

        public Builder apk(String v) {
            this.apk = v;
            return this;
        }

        public Builder sha256(String v) {
            this.sha256 = v;
            return this;
        }

        public Builder signerSha256(String v) {
            this.signerSha256 = v;
            return this;
        }

        public Builder permissions(List<String> v) {
            this.permissions.clear();
            if (v != null) {
                this.permissions.addAll(v);
            }
            return this;
        }

        public Builder addedAt(long v) {
            this.addedAt = v;
            return this;
        }

        public AppVersion build() {
            if (versionCode < 0) {
                throw new IllegalArgumentException("versionCode is required and must be >= 0");
            }
            if (isBlank(versionName)) {
                throw new IllegalArgumentException("versionName is required");
            }
            if (minSdk < 1) {
                throw new IllegalArgumentException("minSdk is required and must be >= 1");
            }
            if (maxSdk != null && maxSdk.intValue() < minSdk) {
                throw new IllegalArgumentException("maxSdk must be >= minSdk");
            }
            if (size < 0) {
                throw new IllegalArgumentException("size is required and must be >= 0");
            }
            if (isBlank(apk)) {
                throw new IllegalArgumentException("apk is required");
            }
            if (isBlank(sha256)) {
                throw new IllegalArgumentException("sha256 is required");
            }
            if (isBlank(signerSha256)) {
                throw new IllegalArgumentException("signerSha256 is required");
            }
            if (minRamMb != null && minRamMb.intValue() < 1) {
                throw new IllegalArgumentException("minRamMb must be >= 1");
            }
            if (minGlEs != null && minGlEs.intValue() < 0) {
                throw new IllegalArgumentException("minGlEs must be >= 0");
            }
            return new AppVersion(this);
        }

        private static boolean isBlank(String s) {
            return s == null || s.trim().length() == 0;
        }
    }
}
