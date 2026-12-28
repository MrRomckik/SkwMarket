package com.skwayzi.skwmarket;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.skwayzi.skwmarket.core.catalog.AppEntry;
import com.skwayzi.skwmarket.core.catalog.AppVersion;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Per-app external sources: F-Droid repositories (a live index, see
 * {@link SourceCatalog}), APKMirror pages for old versions, official vendor
 * files and 4PDA sources. Downloads always go through {@link ApkDownloader}
 * inside the app; a browser is only opened for 4PDA sources, which require
 * a 4PDA forum account (login page) to reach their attachments.
 */
final class ExternalSource {

    static final String FOUR_PDA_LOGIN_URL =
            "https://4pda.to/forum/index.php?showuser=login";

    static final int MODE_DIRECT = 0;
    static final int MODE_MIRROR = 1;
    static final int MODE_PAGE = 2;

    static final class Source {
        final String sourceName;
        final String sourceUrl;
        final String apkUrl;
        final String modernPageUrl;
        final int mode;

        Source(String sourceName, String sourceUrl) {
            this(sourceName, sourceUrl, null);
        }

        Source(String sourceName, String sourceUrl, String apkUrl) {
            this(sourceName, sourceUrl, apkUrl, null, apkUrl == null ? MODE_PAGE : MODE_DIRECT);
        }

        Source(String sourceName, String sourceUrl, String apkUrl, String modernPageUrl, int mode) {
            this.sourceName = sourceName;
            this.sourceUrl = sourceUrl;
            this.apkUrl = apkUrl;
            this.modernPageUrl = modernPageUrl;
            this.mode = mode;
        }
    }

    private static final Map<String, Source> SOURCES = new HashMap<String, Source>();
    private static final Map<String, String> REMOTE_REPO_NAMES = new HashMap<String, String>();

    static {
        SOURCES.put("org.videolan.vlc", new Source("VLC / VideoLAN",
                "https://www.videolan.org/vlc/download-android.html",
                "https://download.videolan.org/pub/videolan/vlc-android/last/VLC-Android-3.7.1-x86.apk"));
        SOURCES.put("net.sourceforge.opencamera", new Source("Open Camera / F-Droid",
                "https://f-droid.org/packages/net.sourceforge.opencamera/",
                "https://f-droid.org/repo/net.sourceforge.opencamera_97.apk"));
        SOURCES.put("com.aimp.player", new Source("AIMP / 4PDA + official",
                FOUR_PDA_LOGIN_URL));
        SOURCES.put("com.nullsoft.winamp", new Source("Winamp / APKMirror",
                "https://www.apkmirror.com/apk/nullsoft-inc/winamp/winamp-1-4-15-release/winamp-1-4-15-android-apk-download/",
                null,
                "https://www.apkmirror.com/apk/winamp-sa/winamp-2/winamp-6-0-7-release/winamp-6-0-7-android-apk-download/",
                MODE_MIRROR));
    }

    private ExternalSource() {
    }

    static void registerRemote(String packageName, String repoName) {
        if (packageName != null && repoName != null
                && !REMOTE_REPO_NAMES.containsKey(packageName)) {
            REMOTE_REPO_NAMES.put(packageName, repoName);
        }
    }

    static boolean isExternal(String packageName) {
        return SOURCES.containsKey(packageName)
                || REMOTE_REPO_NAMES.containsKey(packageName);
    }

    static boolean isDownloadable(AppEntry app, AppVersion version) {
        if (app == null || version == null) {
            // The resolver found no version for this device/Android:
            // the app stays visible in the catalog, but it is not loaded.
            return false;
        }
        if (version.getApk() != null && version.getApk().startsWith("http")) {
            return true;
        }
        Source source = SOURCES.get(app.getPackageName());
        return source != null && (source.mode == MODE_MIRROR || source.apkUrl != null
                || source.mode == MODE_PAGE);
    }

    static Source get(String packageName) {
        return SOURCES.get(packageName);
    }

    static String sourceNameFor(AppEntry app, AppVersion version) {
        if (app == null) {
            return null;
        }
        Source source = SOURCES.get(app.getPackageName());
        if (source != null && !REMOTE_REPO_NAMES.containsKey(app.getPackageName())) {
            return source.sourceName;
        }
        String repoName = REMOTE_REPO_NAMES.get(app.getPackageName());
        if (repoName != null) {
            return repoName;
        }
        return source == null ? null : source.sourceName;
    }

    static void download(final Context context, final AppEntry app, AppVersion version) {
        if (app == null) {
            return;
        }
        if (version == null) {
            Ui.toast(context, R.string.source_download_unavailable);
            return;
        }
        final AppVersion downloadVersion = version;
        final String packageName = app.getPackageName();
        final Source source = SOURCES.get(packageName);
        final String sourceName = sourceNameFor(app, version);

        // Version-specific direct URL (remote repositories and curated files).
        if (version != null && version.getApk() != null
                && version.getApk().startsWith("http")) {
            downloadDirect(context, version.getApk(), packageName, app.getName(),
                    version.getSha256(), sourceName,
                    source == null ? null : source.sourceUrl);
            return;
        }

        if (source == null) {
            Ui.toast(context, R.string.source_download_unavailable);
            return;
        }

        if (source.mode == MODE_MIRROR) {
            final String pageUrl = mirrorPageFor(source, version);
            new Thread(new Runnable() {
                public void run() {
                    try {
                        String html = LegacyHttp.getText(pageUrl, null, 2000000);
                        String downloadUrl = extractMirrorDownloadUrl(html, pageUrl);
                        if (downloadUrl == null) {
                            throw new Exception("No download key on mirror page");
                        }
                        downloadDirect(context, downloadUrl, packageName, app.getName(),
                                downloadVersion == null ? null : downloadVersion.getSha256(),
                                sourceName, pageUrl);
                    } catch (Exception ignored) {
                        postToast(context, R.string.source_download_failed);
                    }
                }
            }).start();
            return;
        }

        if (source.apkUrl != null) {
            downloadDirect(context, source.apkUrl, packageName, app.getName(),
                    version == null ? null : version.getSha256(), sourceName, source.sourceUrl);
            return;
        }

        // 4PDA sources need a forum account; open the login page in a browser.
        openSource(context, source);
    }

    private static String mirrorPageFor(Source source, AppVersion version) {
        if (version != null && version.getVersionCode() < 1000
                && source.modernPageUrl != null) {
            return source.modernPageUrl;
        }
        return source.sourceUrl;
    }

    private static String extractMirrorDownloadUrl(String html, String pageUrl) {
        Pattern pattern = Pattern.compile("download/\\?key=([a-fA-F0-9]{20,})");
        Matcher matcher = pattern.matcher(html);
        if (!matcher.find()) {
            return null;
        }
        String base = pageUrl.endsWith("/") ? pageUrl : pageUrl + "/";
        return base + "download/?key=" + matcher.group(1);
    }

    private static void downloadDirect(final Context context, String url,
                                       final String packageName, final String appName,
                                       String sha256, String sourceName, final String referer) {
        ApkDownloader.download(context, url, packageName, appName, sha256, referer,
                new ApkDownloader.Listener() {
                    public void onStarted(String name) {
                        Ui.toast(context, R.string.source_download_started);
                    }

                    public void onDone(String name, File apk) {
                        Ui.toast(context, R.string.source_download_done);
                    }

                    public void onError(String name, String reason) {
                        Ui.toast(context, R.string.source_download_failed);
                    }
                });
    }

    private static void postToast(final Context context, final int stringRes) {
        if (context instanceof Activity) {
            ((Activity) context).runOnUiThread(new Runnable() {
                public void run() {
                    Ui.toast(context, stringRes);
                }
            });
        }
    }

    static void openSource(Context context, Source source) {
        if (source == null) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(source.sourceUrl));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception ignored) {
            Ui.toast(context, R.string.source_open_failed);
        }
    }
}
