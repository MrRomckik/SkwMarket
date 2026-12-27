package com.skwayzi.skwmarket.core.resolve;

import com.skwayzi.skwmarket.core.catalog.AppEntry;
import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.catalog.CatalogIndex;
import com.skwayzi.skwmarket.core.compat.CompatHints;
import com.skwayzi.skwmarket.core.compat.CompatibilityEngine;
import com.skwayzi.skwmarket.core.compat.CompatibilityResult;
import com.skwayzi.skwmarket.core.compat.Verdict;
import com.skwayzi.skwmarket.core.device.DeviceProfile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Picks the best installable version of an app for a device and builds update plans.
 */
public final class VersionResolver {

    private final CompatibilityEngine engine;

    public VersionResolver() {
        this(new CompatibilityEngine());
    }

    public VersionResolver(CompatibilityEngine engine) {
        if (engine == null) {
            throw new IllegalArgumentException("engine == null");
        }
        this.engine = engine;
    }

    public Selection resolve(DeviceProfile profile, AppEntry app) {
        return resolve(profile, app, CompatHints.NONE);
    }

    /**
     * Chooses the highest versionCode among COMPATIBLE versions; if none are COMPATIBLE,
     * the highest versionCode among WARNINGS versions. INCOMPATIBLE versions are never chosen.
     */
    public Selection resolve(DeviceProfile profile, AppEntry app, CompatHints hints) {
        if (profile == null) {
            throw new IllegalArgumentException("profile == null");
        }
        if (app == null) {
            throw new IllegalArgumentException("app == null");
        }
        CompatHints h = hints == null ? CompatHints.NONE : hints;

        AppVersion bestCompatible = null;
        CompatibilityResult bestCompatibleResult = null;
        AppVersion bestWarning = null;
        CompatibilityResult bestWarningResult = null;
        AppVersion newest = null;
        CompatibilityResult newestResult = null;

        for (AppVersion v : app.getVersions()) {
            CompatibilityResult result = engine.check(profile, v, h);
            if (newest == null || v.getVersionCode() > newest.getVersionCode()) {
                newest = v;
                newestResult = result;
            }
            if (result.getVerdict() == Verdict.COMPATIBLE) {
                if (bestCompatible == null || v.getVersionCode() > bestCompatible.getVersionCode()) {
                    bestCompatible = v;
                    bestCompatibleResult = result;
                }
            } else if (result.getVerdict() == Verdict.WARNINGS) {
                if (bestWarning == null || v.getVersionCode() > bestWarning.getVersionCode()) {
                    bestWarning = v;
                    bestWarningResult = result;
                }
            }
        }

        if (bestCompatible != null) {
            return new Selection(bestCompatible, bestCompatibleResult);
        }
        if (bestWarning != null) {
            return new Selection(bestWarning, bestWarningResult);
        }
        return new Selection(null, newestResult);
    }

    /**
     * For every installed package present in the catalog, selects the best installable
     * version and reports it when it is newer than the installed versionCode.
     */
    public UpdatePlan planUpdates(DeviceProfile profile, CatalogIndex index,
                                  Map<String, Integer> installedVersionCodes) {
        return planUpdates(profile, index, installedVersionCodes, CompatHints.NONE);
    }

    public UpdatePlan planUpdates(DeviceProfile profile, CatalogIndex index,
                                  Map<String, Integer> installedVersionCodes, CompatHints hints) {
        if (index == null) {
            throw new IllegalArgumentException("index == null");
        }
        if (installedVersionCodes == null || installedVersionCodes.isEmpty()) {
            return new UpdatePlan(Collections.<UpdateItem>emptyList());
        }
        List<UpdateItem> updates = new ArrayList<UpdateItem>();
        for (AppEntry app : index.getApps()) {
            Integer installed = installedVersionCodes.get(app.getPackageName());
            if (installed == null) {
                continue;
            }
            Selection selection = resolve(profile, app, hints);
            if (!selection.hasVersion()) {
                continue;
            }
            AppVersion target = selection.getVersion();
            if (target.getVersionCode() > installed.intValue()) {
                updates.add(new UpdateItem(app.getPackageName(), installed.intValue(),
                        target, selection.getResult()));
            }
        }
        return new UpdatePlan(updates);
    }
}
