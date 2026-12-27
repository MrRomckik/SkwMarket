package com.skwayzi.skwmarket.core.compat;

import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.device.Abi;
import com.skwayzi.skwmarket.core.device.DeviceProfile;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure, deterministic compatibility rules: {@link DeviceProfile} x {@link AppVersion}.
 */
public final class CompatibilityEngine {

    private static final long BYTES_PER_MB = 1024L * 1024L;
    /** Extra free space reserved on top of the download size. */
    private static final long EXTRA_INSTALL_MB = 10L;

    public CompatibilityResult check(DeviceProfile profile, AppVersion version) {
        return check(profile, version, CompatHints.NONE);
    }

    public CompatibilityResult check(DeviceProfile profile, AppVersion version, CompatHints hints) {
        if (profile == null) {
            throw new IllegalArgumentException("profile == null");
        }
        if (version == null) {
            throw new IllegalArgumentException("version == null");
        }
        CompatHints h = hints == null ? CompatHints.NONE : hints;
        List<Reason> reasons = new ArrayList<Reason>();
        int sdk = profile.getSdkInt();

        if (sdk < version.getMinSdk()) {
            reasons.add(new Reason(ReasonCode.MIN_SDK_TOO_HIGH,
                    "Requires Android API " + version.getMinSdk() + ", device has API " + sdk));
        }
        if (version.getMaxSdk() != null && sdk > version.getMaxSdk().intValue()) {
            reasons.add(new Reason(ReasonCode.MAX_SDK_TOO_LOW,
                    "Supports Android up to API " + version.getMaxSdk() + ", device has API " + sdk));
        }
        if (version.isNativeCode() && !version.getAbis().isEmpty()
                && !Abi.intersects(profile.getAbis(), version.getAbis())) {
            reasons.add(new Reason(ReasonCode.NO_MATCHING_ABI,
                    "Native code supports " + version.getAbis() + ", device has " + profile.getAbis()));
        }
        if (version.getMinRamMb() != null && profile.getRamMb() > 0
                && profile.getRamMb() < version.getMinRamMb().intValue()) {
            reasons.add(new Reason(ReasonCode.LOW_RAM,
                    "Needs at least " + version.getMinRamMb() + " MB RAM, device has " + profile.getRamMb() + " MB"));
        }
        if (version.getMinGlEs() != null && profile.getGlEsVersion() > 0
                && profile.getGlEsVersion() < version.getMinGlEs().intValue()) {
            reasons.add(new Reason(ReasonCode.GLES_TOO_LOW,
                    "Needs OpenGL ES " + formatGlEs(version.getMinGlEs().intValue())
                            + ", device has " + formatGlEs(profile.getGlEsVersion())));
        }
        if (profile.getFreeStorageMb() >= 0) {
            long requiredMb = requiredStorageMb(version.getSize());
            if (profile.getFreeStorageMb() < requiredMb) {
                reasons.add(new Reason(ReasonCode.LOW_STORAGE,
                        "Needs about " + requiredMb + " MB free, device has "
                                + profile.getFreeStorageMb() + " MB"));
            }
        }
        if (!version.getDensities().isEmpty() && profile.getDensityDpi() > 0
                && !version.getDensities().contains(Integer.valueOf(profile.getDensityDpi()))) {
            reasons.add(new Reason(ReasonCode.DENSITY_MISMATCH,
                    "Supported densities " + version.getDensities()
                            + " do not include device density " + profile.getDensityDpi() + " dpi"));
        }
        if (h.hasProblemsOnDeviceModel()) {
            reasons.add(new Reason(ReasonCode.CROWD_PROBLEMS,
                    "Users with this device model reported problems with this version"));
        }

        Verdict verdict = Verdict.COMPATIBLE;
        for (Reason r : reasons) {
            if (r.isBlocking()) {
                verdict = Verdict.INCOMPATIBLE;
                break;
            }
            verdict = Verdict.WARNINGS;
        }
        return new CompatibilityResult(verdict, reasons);
    }

    /** Free space required to download and install: download size + unpack reserve. */
    public static long requiredStorageMb(long sizeBytes) {
        if (sizeBytes <= 0) {
            return EXTRA_INSTALL_MB;
        }
        long sizeMb = (sizeBytes + BYTES_PER_MB - 1) / BYTES_PER_MB;
        return sizeMb + EXTRA_INSTALL_MB;
    }

    /** Formats an encoded GLES version (e.g. 0x00020000) as "2.0". */
    public static String formatGlEs(int encoded) {
        return ((encoded >> 16) & 0xFFFF) + "." + (encoded & 0xFFFF);
    }
}
