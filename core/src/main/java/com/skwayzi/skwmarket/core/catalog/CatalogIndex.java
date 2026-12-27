package com.skwayzi.skwmarket.core.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Root of a signed repository index (schema v1). */
public final class CatalogIndex {

    public static final int SCHEMA = 1;

    private final int schema;
    private final String repoId;
    private final String repoName;
    private final long generatedAt;
    private final List<AppEntry> apps;

    private CatalogIndex(Builder b) {
        this.schema = b.schema;
        this.repoId = b.repoId;
        this.repoName = b.repoName;
        this.generatedAt = b.generatedAt;
        this.apps = Collections.unmodifiableList(new ArrayList<AppEntry>(b.apps));
    }

    public static Builder builder() {
        return new Builder();
    }

    public int getSchema() {
        return schema;
    }

    public String getRepoId() {
        return repoId;
    }

    public String getRepoName() {
        return repoName;
    }

    public long getGeneratedAt() {
        return generatedAt;
    }

    public List<AppEntry> getApps() {
        return apps;
    }

    /** Returns the application with the given package name, or null. */
    public AppEntry findApp(String packageName) {
        if (packageName == null) {
            return null;
        }
        for (AppEntry app : apps) {
            if (packageName.equals(app.getPackageName())) {
                return app;
            }
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CatalogIndex)) {
            return false;
        }
        CatalogIndex c = (CatalogIndex) o;
        return schema == c.schema
                && generatedAt == c.generatedAt
                && repoId.equals(c.repoId)
                && repoName.equals(c.repoName)
                && apps.equals(c.apps);
    }

    @Override
    public int hashCode() {
        int r = schema;
        r = 31 * r + repoId.hashCode();
        r = 31 * r + repoName.hashCode();
        r = 31 * r + (int) (generatedAt ^ (generatedAt >>> 32));
        r = 31 * r + apps.hashCode();
        return r;
    }

    @Override
    public String toString() {
        return "CatalogIndex{" + repoId + ", apps=" + apps.size() + "}";
    }

    public static final class Builder {
        private int schema = SCHEMA;
        private String repoId;
        private String repoName;
        private long generatedAt;
        private final List<AppEntry> apps = new ArrayList<AppEntry>();

        private Builder() {
        }

        public Builder schema(int v) {
            this.schema = v;
            return this;
        }

        public Builder repoId(String v) {
            this.repoId = v;
            return this;
        }

        public Builder repoName(String v) {
            this.repoName = v;
            return this;
        }

        public Builder generatedAt(long v) {
            this.generatedAt = v;
            return this;
        }

        public Builder apps(List<AppEntry> v) {
            this.apps.clear();
            if (v != null) {
                this.apps.addAll(v);
            }
            return this;
        }

        public Builder app(AppEntry v) {
            if (v != null) {
                this.apps.add(v);
            }
            return this;
        }

        public CatalogIndex build() {
            if (schema != SCHEMA) {
                throw new IllegalArgumentException("Unsupported schema: " + schema);
            }
            if (repoId == null || repoId.trim().length() == 0) {
                throw new IllegalArgumentException("repoId is required");
            }
            if (repoName == null || repoName.trim().length() == 0) {
                throw new IllegalArgumentException("repoName is required");
            }
            Set<String> packages = new HashSet<String>();
            for (AppEntry app : apps) {
                if (app == null) {
                    throw new IllegalArgumentException("null app in catalog");
                }
                if (!packages.add(app.getPackageName())) {
                    throw new IllegalArgumentException("duplicate package: " + app.getPackageName());
                }
            }
            return new CatalogIndex(this);
        }
    }
}
