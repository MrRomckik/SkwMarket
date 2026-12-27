package com.skwayzi.skwmarket.core.integrity;

import java.io.File;
import java.io.IOException;

/**
 * Platform adapter: reads package metadata from an APK file.
 * Clients implement it via {@code PackageManager}; tools use their own implementation.
 */
public interface ApkInspector {

    ApkInfo inspect(File apk) throws IOException;
}
