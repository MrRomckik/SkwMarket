package com.skwayzi.skwmarket.core.resolve;

import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.compat.CompatibilityResult;

/**
 * Result of picking the best version of an app for a device.
 *
 * <p>If {@link #getVersion()} is non-null, the version is installable (COMPATIBLE or
 * WARNINGS) and {@link #getResult()} describes it. If {@link #getVersion()} is null,
 * no version is installable and {@link #getResult()} explains why the newest version
 * was rejected.</p>
 */
public final class Selection {

    private final AppVersion version;
    private final CompatibilityResult result;

    public Selection(AppVersion version, CompatibilityResult result) {
        this.version = version;
        this.result = result;
    }

    public boolean hasVersion() {
        return version != null;
    }

    public AppVersion getVersion() {
        return version;
    }

    public CompatibilityResult getResult() {
        return result;
    }

    @Override
    public String toString() {
        return "Selection{" + (version == null ? "none" : version) + ", result=" + result + "}";
    }
}
