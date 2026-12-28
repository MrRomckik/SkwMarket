package com.skwayzi.skwmarket;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Built-in APK download manager for the Legacy client.
 *
 * <p>Downloads to a .part file in Downloads, verifies it is a real package
 * (ZIP with AndroidManifest.xml, or an XAPK containing base.apk), verifies
 * SHA-256 when the source provides one, then opens the system installer.
 * No system DownloadManager and no browser are involved.</p>
 */
final class ApkDownloader {

    interface Listener {
        void onStarted(String appName);

        void onDone(String appName, File apk);

        void onError(String appName, String reason);
    }

    private ApkDownloader() {
    }

    static void download(final Context context, final String url, final String packageName,
                         final String appName, final String expectedSha256,
                         final String referer, final Listener listener) {
        new Thread(new Runnable() {
            public void run() {
                File part = null;
                try {
                    postStarted(context, listener, appName);

                    File dir = downloadDir(context);
                    String safe = packageName.replaceAll("[^A-Za-z0-9._-]", "_");
                    part = new File(dir, safe + ".part");
                    File downloaded = new File(dir, safe + ".apk");

                    downloadWithFallback(context, url, referer, part);

                    File apk = prepareInstallable(part, downloaded);

                    if (expectedSha256 != null && expectedSha256.length() == 64
                            && !isAllZeros(expectedSha256)) {
                        String actual = sha256(apk);
                        if (actual == null || !actual.equalsIgnoreCase(expectedSha256)) {
                            apk.delete();
                            throw new Exception("SHA-256 mismatch");
                        }
                    }

                    if (part.exists() && downloaded != apk) {
                        part.delete();
                    }
                    postDone(context, listener, appName, apk);
                    openInstaller(context, apk);
                } catch (final Exception e) {
                    android.util.Log.e("SkwMarketDL", "download failed: " + url, e);
                    if (part != null && part.exists()) {
                        part.delete();
                    }
                    postError(context, listener, appName,
                            e.getMessage() == null ? "" : e.getMessage());
                }
            }
        }).start();
    }

    private static void downloadWithFallback(final Context context, String url, String referer,
                                             File part) throws Exception {
        try {
            LegacyHttp.downloadToFile(url, referer, part, null);
        } catch (Exception first) {
            // Many legacy mirrors answer HTTP correctly when their HTTPS
            // certificate uses a modern chain old Android cannot verify.
            if (url != null && url.startsWith("https://")) {
                LegacyHttp.downloadToFile("http://" + url.substring("https://".length()),
                        referer, part, null);
            } else {
                throw first;
            }
        }
    }

    /** Returns a plain APK file; extracts base.apk when the download is an XAPK. */
    private static File prepareInstallable(File part, File downloaded) throws Exception {
        if (part.length() < 1000) {
            throw new Exception("File too small");
        }
        ZipFile zip = new ZipFile(part);
        try {
            if (zip.getEntry("AndroidManifest.xml") != null) {
                if (downloaded.exists()) {
                    downloaded.delete();
                }
                if (!part.renameTo(downloaded)) {
                    copy(part, downloaded);
                }
                return downloaded;
            }
            ZipEntry base = zip.getEntry("base.apk");
            if (base == null) {
                throw new Exception("Not an APK package");
            }
            InputStream input = zip.getInputStream(base);
            OutputStream output = null;
            try {
                output = new FileOutputStream(downloaded, false);
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                }
                output.flush();
            } finally {
                if (output != null) {
                    output.close();
                }
                input.close();
            }
            if (downloaded.length() < 1000) {
                downloaded.delete();
                throw new Exception("Extracted base APK is empty");
            }
            // Verify extracted package too.
            ZipFile check = new ZipFile(downloaded);
            try {
                if (check.getEntry("AndroidManifest.xml") == null) {
                    throw new Exception("Extracted file is not an APK");
                }
            } finally {
                check.close();
            }
            Enumeration<? extends ZipEntry> ignored = zip.entries();
            return downloaded;
        } finally {
            zip.close();
        }
    }

    private static void copy(File from, File to) throws Exception {
        InputStream input = new FileInputStream(from);
        OutputStream output = null;
        try {
            output = new FileOutputStream(to, false);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            output.flush();
        } finally {
            if (output != null) {
                output.close();
            }
            input.close();
        }
    }

    static String sha256(File file) {
        InputStream input = null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            input = new FileInputStream(file);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            byte[] hash = digest.digest();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < hash.length; i++) {
                String hex = Integer.toHexString(hash[i] & 0xff);
                if (hex.length() == 1) {
                    sb.append('0');
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (Exception ignored) {
            return null;
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static boolean isAllZeros(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) != '0') {
                return false;
            }
        }
        return true;
    }

    static File downloadDir(Context context) {
        File[] candidates = new File[]{
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                new File(context.getFilesDir(), "downloads")
        };
        for (int i = 0; i < candidates.length; i++) {
            File dir = candidates[i];
            if (dir == null) {
                continue;
            }
            try {
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                if (!dir.exists() || !dir.isDirectory() || !dir.canWrite()) {
                    continue;
                }
                File test = new File(dir, ".skw_write_test");
                FileOutputStream out = new FileOutputStream(test, false);
                out.close();
                test.delete();
                return dir;
            } catch (Exception ignored) {
            }
        }
        File fallback = new File(context.getFilesDir(), "downloads");
        if (!fallback.exists()) {
            fallback.mkdirs();
        }
        return fallback;
    }

    private static void openInstaller(final Context context, final File apk) {
        Activity activity = context instanceof Activity ? (Activity) context : null;
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(new Runnable() {
            public void run() {
                makeReadable(apk);
                try {
                    Intent install = new Intent(Intent.ACTION_VIEW);
                    install.setDataAndType(Uri.fromFile(apk),
                            "application/vnd.android.package-archive");
                    install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(install);
                    return;
                } catch (Exception ignored) {
                }
                try {
                    Intent install = new Intent(Intent.ACTION_VIEW);
                    install.setDataAndType(ApkProvider.uriFor(context, apk),
                            "application/vnd.android.package-archive");
                    install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    context.startActivity(install);
                } catch (Exception ignored) {
                    Ui.toast(context, R.string.source_open_failed);
                }
            }
        });
    }

    private static void makeReadable(File apk) {
        try {
            File dir = apk.getParentFile();
            while (dir != null) {
                dir.setReadable(true, false);
                dir.setExecutable(true, false);
                if (dir.getParentFile() == null) {
                    break;
                }
                // Stop at the app files directory; higher parents are
                // traversed by the installer via its own privileges.
                if ("files".equals(dir.getName())) {
                    break;
                }
                dir = dir.getParentFile();
            }
            apk.setReadable(true, false);
            apk.setExecutable(false, false);
        } catch (Throwable ignored) {
        }
    }

    private static void postStarted(Context context, final Listener listener,
                                    final String appName) {
        Activity activity = context instanceof Activity ? (Activity) context : null;
        if (activity == null || listener == null) {
            return;
        }
        activity.runOnUiThread(new Runnable() {
            public void run() {
                listener.onStarted(appName);
            }
        });
    }

    private static void postDone(Context context, final Listener listener,
                                 final String appName, final File apk) {
        Activity activity = context instanceof Activity ? (Activity) context : null;
        if (activity == null || listener == null) {
            return;
        }
        activity.runOnUiThread(new Runnable() {
            public void run() {
                listener.onDone(appName, apk);
            }
        });
    }

    private static void postError(Context context, final Listener listener,
                                  final String appName, final String reason) {
        Activity activity = context instanceof Activity ? (Activity) context : null;
        if (activity == null || listener == null) {
            return;
        }
        activity.runOnUiThread(new Runnable() {
            public void run() {
                listener.onError(appName, reason);
            }
        });
    }
}
