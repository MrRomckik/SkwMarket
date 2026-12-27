package com.skwayzi.skwmarket.core.device;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Full device capability profile used by compatibility checks.
 *
 * <p>Unknown numeric values use these conventions: {@code densityDpi == 0},
 * {@code ramMb < 0}, {@code freeStorageMb < 0}, {@code glEsVersion == 0}.</p>
 */
public final class DeviceProfile {

    private final String manufacturer;
    private final String model;
    private final String androidRelease;
    private final int sdkInt;
    private final List<String> abis;
    private final int densityDpi;
    private final int ramMb;
    private final int freeStorageMb;
    private final int glEsVersion;

    private DeviceProfile(Builder b) {
        this.manufacturer = b.manufacturer;
        this.model = b.model;
        this.androidRelease = b.androidRelease;
        this.sdkInt = b.sdkInt;
        this.abis = Collections.unmodifiableList(new ArrayList<String>(b.abis));
        this.densityDpi = b.densityDpi;
        this.ramMb = b.ramMb;
        this.freeStorageMb = b.freeStorageMb;
        this.glEsVersion = b.glEsVersion;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public String getModel() {
        return model;
    }

    public String getAndroidRelease() {
        return androidRelease;
    }

    public int getSdkInt() {
        return sdkInt;
    }

    public List<String> getAbis() {
        return abis;
    }

    public int getDensityDpi() {
        return densityDpi;
    }

    public int getRamMb() {
        return ramMb;
    }

    public int getFreeStorageMb() {
        return freeStorageMb;
    }

    public int getGlEsVersion() {
        return glEsVersion;
    }

    /** Projects the profile onto the legacy four-field description. */
    public DeviceInfo toDeviceInfo() {
        String primaryAbi = abis.isEmpty() ? "" : abis.get(0);
        return new DeviceInfo(manufacturer, model, androidRelease, primaryAbi);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DeviceProfile)) {
            return false;
        }
        DeviceProfile p = (DeviceProfile) o;
        return sdkInt == p.sdkInt
                && densityDpi == p.densityDpi
                && ramMb == p.ramMb
                && freeStorageMb == p.freeStorageMb
                && glEsVersion == p.glEsVersion
                && manufacturer.equals(p.manufacturer)
                && model.equals(p.model)
                && androidRelease.equals(p.androidRelease)
                && abis.equals(p.abis);
    }

    @Override
    public int hashCode() {
        int result = manufacturer.hashCode();
        result = 31 * result + model.hashCode();
        result = 31 * result + androidRelease.hashCode();
        result = 31 * result + sdkInt;
        result = 31 * result + abis.hashCode();
        result = 31 * result + densityDpi;
        result = 31 * result + ramMb;
        result = 31 * result + freeStorageMb;
        result = 31 * result + glEsVersion;
        return result;
    }

    @Override
    public String toString() {
        return "DeviceProfile{" + manufacturer + " " + model + ", sdk=" + sdkInt
                + ", abis=" + abis + ", dpi=" + densityDpi + ", ramMb=" + ramMb
                + ", freeMb=" + freeStorageMb + ", glEs=0x" + Integer.toHexString(glEsVersion) + "}";
    }

    public static final class Builder {
        private String manufacturer = "";
        private String model = "";
        private String androidRelease = "";
        private int sdkInt = 1;
        private List<String> abis = new ArrayList<String>();
        private int densityDpi = 0;
        private int ramMb = -1;
        private int freeStorageMb = -1;
        private int glEsVersion = 0;

        private Builder() {
        }

        public Builder manufacturer(String v) {
            this.manufacturer = v == null ? "" : v;
            return this;
        }

        public Builder model(String v) {
            this.model = v == null ? "" : v;
            return this;
        }

        public Builder androidRelease(String v) {
            this.androidRelease = v == null ? "" : v;
            return this;
        }

        public Builder sdkInt(int v) {
            this.sdkInt = v;
            return this;
        }

        public Builder abis(String... values) {
            this.abis = new ArrayList<String>();
            if (values != null) {
                for (String v : values) {
                    if (v != null && v.trim().length() > 0) {
                        this.abis.add(Abi.normalize(v));
                    }
                }
            }
            return this;
        }

        public Builder abis(List<String> values) {
            this.abis = new ArrayList<String>();
            if (values != null) {
                for (String v : values) {
                    if (v != null && v.trim().length() > 0) {
                        this.abis.add(Abi.normalize(v));
                    }
                }
            }
            return this;
        }

        public Builder densityDpi(int v) {
            this.densityDpi = v;
            return this;
        }

        public Builder ramMb(int v) {
            this.ramMb = v;
            return this;
        }

        public Builder freeStorageMb(int v) {
            this.freeStorageMb = v;
            return this;
        }

        public Builder glEsVersion(int v) {
            this.glEsVersion = v;
            return this;
        }

        public DeviceProfile build() {
            if (sdkInt < 1) {
                throw new IllegalArgumentException("sdkInt must be >= 1");
            }
            if (densityDpi < 0) {
                throw new IllegalArgumentException("densityDpi must be >= 0");
            }
            if (glEsVersion < 0) {
                throw new IllegalArgumentException("glEsVersion must be >= 0");
            }
            return new DeviceProfile(this);
        }
    }
}
