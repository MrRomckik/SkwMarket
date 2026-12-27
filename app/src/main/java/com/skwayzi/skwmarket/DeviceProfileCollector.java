package com.skwayzi.skwmarket;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ConfigurationInfo;
import android.os.Build;
import android.os.StatFs;
import android.util.DisplayMetrics;

import com.skwayzi.skwmarket.core.device.DeviceProfile;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Collects a {@link DeviceProfile} from the running device.
 * Written for Android 2.2 (API 8): newer APIs are guarded by SDK_INT checks.
 */
final class DeviceProfileCollector {

    private static final long BYTES_PER_MB = 1024L * 1024L;

    private DeviceProfileCollector() {
    }

    @SuppressWarnings("deprecation")
    static DeviceProfile collect(Context context) {
        int sdk = Build.VERSION.SDK_INT;
        DeviceProfile.Builder builder = DeviceProfile.builder()
                .manufacturer(nonNull(Build.MANUFACTURER))
                .model(nonNull(Build.MODEL))
                .androidRelease(nonNull(Build.VERSION.RELEASE))
                .sdkInt(Math.max(1, sdk));

        List<String> abis = new ArrayList<String>();
        if (sdk >= 21) {
            String[] supported = Build.SUPPORTED_ABIS;
            if (supported != null) {
                for (int i = 0; i < supported.length; i++) {
                    addAbi(abis, supported[i]);
                }
            }
        } else {
            addAbi(abis, Build.CPU_ABI);
            addAbi(abis, Build.CPU_ABI2);
        }
        builder.abis(abis);

        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        if (metrics != null && metrics.densityDpi > 0) {
            builder.densityDpi(metrics.densityDpi);
        }

        int ramMb = totalRamMb(context);
        if (ramMb > 0) {
            builder.ramMb(ramMb);
        }
        int freeMb = freeStorageMb(context);
        if (freeMb >= 0) {
            builder.freeStorageMb(freeMb);
        }
        int glEs = glEsVersion(context);
        if (glEs > 0) {
            builder.glEsVersion(glEs);
        }
        return builder.build();
    }

    private static void addAbi(List<String> abis, String value) {
        if (value == null) {
            return;
        }
        String trimmed = value.trim();
        if (trimmed.length() > 0) {
            abis.add(trimmed);
        }
    }

    private static String nonNull(String value) {
        return value == null ? "" : value;
    }

    @SuppressWarnings("deprecation")
    private static int totalRamMb(Context context) {
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null && Build.VERSION.SDK_INT >= 16) {
                ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(info);
                if (info.totalMem > 0) {
                    return (int) (info.totalMem / BYTES_PER_MB);
                }
            }
        } catch (Throwable ignored) {
            // fall back to /proc/meminfo below
        }

        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader("/proc/meminfo"));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("MemTotal:")) {
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 2) {
                        long kb = Long.parseLong(parts[1]);
                        return (int) (kb / 1024L);
                    }
                }
            }
        } catch (Throwable ignored) {
            // unknown
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                    // ignore
                }
            }
        }
        return -1;
    }

    @SuppressWarnings("deprecation")
    private static int freeStorageMb(Context context) {
        try {
            File dir = context.getFilesDir();
            String path = dir != null ? dir.getPath() : "/data";
            StatFs stat = new StatFs(path);
            long bytes;
            if (Build.VERSION.SDK_INT >= 18) {
                bytes = stat.getAvailableBytes();
            } else {
                bytes = (long) stat.getAvailableBlocks() * (long) stat.getBlockSize();
            }
            return (int) (bytes / BYTES_PER_MB);
        } catch (Throwable ignored) {
            return -1;
        }
    }

    private static int glEsVersion(Context context) {
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ConfigurationInfo info = am.getDeviceConfigurationInfo();
                if (info != null && info.reqGlEsVersion > 0) {
                    return info.reqGlEsVersion;
                }
            }
        } catch (Throwable ignored) {
            // unknown
        }
        return 0;
    }
}
