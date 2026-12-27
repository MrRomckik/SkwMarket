package com.skwayzi.skwmarket.core.resolve;

import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.compat.CompatibilityResult;

/** One planned update: the installed version and the best installable version for the device. */
public final class UpdateItem {

    private final String packageName;
    private final int installedVersionCode;
    private final AppVersion target;
    private final CompatibilityResult result;

    public UpdateItem(String packageName, int installedVersionCode, AppVersion target,
                      CompatibilityResult result) {
        this.packageName = packageName;
        this.installedVersionCode = installedVersionCode;
        this.target = target;
        this.result = result;
    }

    public String getPackageName() {
        return packageName;
    }

    public int getInstalledVersionCode() {
        return installedVersionCode;
    }

    public AppVersion getTarget() {
        return target;
    }

    public CompatibilityResult getResult() {
        return result;
    }

    @Override
    public String toString() {
        return "UpdateItem{" + packageName + ": " + installedVersionCode + " -> "
                + target.getVersionCode() + "}";
    }
}
