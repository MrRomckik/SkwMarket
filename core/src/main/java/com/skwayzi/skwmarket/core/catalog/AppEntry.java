package com.skwayzi.skwmarket.core.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** An application in the catalog with all of its known versions. */
public final class AppEntry {

    private final String packageName;
    private final String name;
    private final String summary;
    private final String category;
    private final String license;
    private final List<AppVersion> versions;

    private AppEntry(Builder b) {
        this.packageName = b.packageName;
        this.name = b.name;
        this.summary = b.summary;
        this.category = b.category;
        this.license = b.license;
        this.versions = Collections.unmodifiableList(new ArrayList<AppVersion>(b.versions));
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getPackageName() {
        return packageName;
    }

    public String getName() {
        return name;
    }

    public String getSummary() {
        return summary;
    }

    public String getCategory() {
        return category;
    }

    public String getLicense() {
        return license;
    }

    public List<AppVersion> getVersions() {
        return versions;
    }

    /** Returns the version with the given versionCode, or null. */
    public AppVersion findVersion(int versionCode) {
        for (AppVersion v : versions) {
            if (v.getVersionCode() == versionCode) {
                return v;
            }
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AppEntry)) {
            return false;
        }
        AppEntry a = (AppEntry) o;
        return packageName.equals(a.packageName)
                && name.equals(a.name)
                && summary.equals(a.summary)
                && category.equals(a.category)
                && license.equals(a.license)
                && versions.equals(a.versions);
    }

    @Override
    public int hashCode() {
        int r = packageName.hashCode();
        r = 31 * r + name.hashCode();
        r = 31 * r + summary.hashCode();
        r = 31 * r + category.hashCode();
        r = 31 * r + license.hashCode();
        r = 31 * r + versions.hashCode();
        return r;
    }

    @Override
    public String toString() {
        return "AppEntry{" + packageName + ", versions=" + versions.size() + "}";
    }

    public static final class Builder {
        private String packageName;
        private String name;
        private String summary = "";
        private String category = "";
        private String license = "";
        private final List<AppVersion> versions = new ArrayList<AppVersion>();

        private Builder() {
        }

        public Builder packageName(String v) {
            this.packageName = v;
            return this;
        }

        public Builder name(String v) {
            this.name = v;
            return this;
        }

        public Builder summary(String v) {
            this.summary = v == null ? "" : v;
            return this;
        }

        public Builder category(String v) {
            this.category = v == null ? "" : v;
            return this;
        }

        public Builder license(String v) {
            this.license = v == null ? "" : v;
            return this;
        }

        public Builder versions(List<AppVersion> v) {
            this.versions.clear();
            if (v != null) {
                this.versions.addAll(v);
            }
            return this;
        }

        public Builder version(AppVersion v) {
            if (v != null) {
                this.versions.add(v);
            }
            return this;
        }

        public AppEntry build() {
            if (isBlank(packageName)) {
                throw new IllegalArgumentException("packageName is required");
            }
            if (isBlank(name)) {
                throw new IllegalArgumentException("name is required");
            }
            if (versions.isEmpty()) {
                throw new IllegalArgumentException("at least one version is required for " + packageName);
            }
            Set<Integer> codes = new HashSet<Integer>();
            for (AppVersion v : versions) {
                if (v == null) {
                    throw new IllegalArgumentException("null version in " + packageName);
                }
                if (!codes.add(Integer.valueOf(v.getVersionCode()))) {
                    throw new IllegalArgumentException("duplicate versionCode " + v.getVersionCode()
                            + " in " + packageName);
                }
            }
            return new AppEntry(this);
        }

        private static boolean isBlank(String s) {
            return s == null || s.trim().length() == 0;
        }
    }
}
