package com.skwayzi.skwmarket;

import com.skwayzi.skwmarket.core.catalog.AppEntry;
import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.catalog.CatalogIndex;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Remote catalogs fetched from public APK repositories.
 *
 * <p>F-Droid main/archive and IzzyOnDroid expose signed index-v1.json files.
 * They are parsed as a stream (the full index is tens of megabytes and does
 * not fit the heap of an Android 4.4 device). APKMirror and 4PDA have no
 * stable public index, so they are used as curated per-app sources in
 * {@link ExternalSource} instead of pretending to parse their HTML.</p>
 */
final class SourceCatalog {

    interface Callback {
        void onStatus(String repoName);

        void onLoaded(List<AppEntry> apps, Map<String, String> repoByPackage, String repoName);

        void onFinished();
    }

    private static final String[][] REPOS = {
            {"F-Droid", "https://f-droid.org/repo"},
            {"F-Droid Archive", "https://f-droid.org/archive"},
            {"IzzyOnDroid", "https://apt.izzysoft.de/fdroid/repo"}
    };

    private static final String ZERO_SHA =
            "0000000000000000000000000000000000000000000000000000000000000000";

    private SourceCatalog() {
    }

    static void loadRemote(final List<String> preferredAbis, final Callback callback) {
        new Thread(new Runnable() {
            public void run() {
                LinkedHashMap<String, AppEntry> merged = new LinkedHashMap<String, AppEntry>();
                Map<String, String> repoByPackage = new HashMap<String, String>();
                for (int r = 0; r < REPOS.length; r++) {
                    final String repoName = REPOS[r][0];
                    String base = REPOS[r][1];
                    if (callback != null) {
                        callback.onStatus(repoName);
                    }
                    long startedAt = System.currentTimeMillis();
                    try {
                        android.util.Log.e("SkwMarketDL",
                                "repo start: " + repoName + " " + base);
                        LegacyHttp.Response response = LegacyHttp.open(
                                base + "/index-v1.json", null);
                        try {
                            if (response.code < 200 || response.code >= 300) {
                                android.util.Log.e("SkwMarketDL",
                                        "repo http " + response.code + ": " + repoName);
                                continue;
                            }
                            Map<String, RemoteApp> parsed = new IndexParser(
                                    response.stream, base, preferredAbis).parse();
                            mergeInto(merged, parsed, repoName, repoByPackage);
                        } finally {
                            response.close();
                        }
                        android.util.Log.e("SkwMarketDL",
                                "repo loaded: " + repoName + " merged=" + merged.size()
                                        + " ms=" + (System.currentTimeMillis() - startedAt));
                        // Publish after every repository: on a slow device the
                        // user sees the F-Droid library as soon as the first
                        // index is parsed instead of waiting for all three.
                        if (callback != null) {
                            callback.onLoaded(new ArrayList<AppEntry>(merged.values()),
                                    new HashMap<String, String>(repoByPackage), repoName);
                        }
                    } catch (Throwable e) {
                        // Includes OutOfMemoryError on 64 MB-heap devices:
                        // log it and still try the next (smaller) repository.
                        android.util.Log.e("SkwMarketDL",
                                "repo failed: " + repoName + " " + base, e);
                    }
                }
                if (callback != null) {
                    callback.onFinished();
                }
            }
        }).start();
    }

    private static void mergeInto(Map<String, AppEntry> merged,
                                  Map<String, RemoteApp> parsed,
                                  String repoName,
                                  Map<String, String> repoByPackage) {
        // Remove each parsed app as it is converted so its transient
        // VersionMeta list can be collected on small-heap devices.
        java.util.Iterator<RemoteApp> it = parsed.values().iterator();
        while (it.hasNext()) {
            RemoteApp remote = it.next();
            it.remove();
            AppEntry entry = remote.toEntry();
            if (entry == null) {
                continue;
            }
            if (!repoByPackage.containsKey(entry.getPackageName())) {
                repoByPackage.put(entry.getPackageName(), repoName);
            }
            AppEntry existing = merged.get(entry.getPackageName());
            if (existing == null) {
                merged.put(entry.getPackageName(), entry);
            } else {
                merged.put(entry.getPackageName(), mergeVersions(existing, entry));
            }
        }
    }

    static CatalogIndex mergeCatalog(CatalogIndex base, List<AppEntry> remoteApps,
                                     Map<String, String> repoByPackage) {
        LinkedHashMap<String, AppEntry> map = new LinkedHashMap<String, AppEntry>();
        for (AppEntry app : base.getApps()) {
            map.put(app.getPackageName(), app);
        }
        for (AppEntry remote : remoteApps) {
            AppEntry existing = map.get(remote.getPackageName());
            if (existing == null) {
                map.put(remote.getPackageName(), remote);
            } else {
                map.put(remote.getPackageName(), mergeVersions(existing, remote));
            }
            String repoName = repoByPackage == null ? null
                    : repoByPackage.get(remote.getPackageName());
            if (repoName != null) {
                ExternalSource.registerRemote(remote.getPackageName(), repoName);
            }
        }
        // Popular real apps from the sources go first in the catalog.
        String[] featured = {
                "org.mozilla.firefox", "com.termux", "net.newpipe.newpipe",
                "org.telegram.messenger", "com.retroarch", "net.osmand",
                "org.wikipedia", "com.kunzisoft.keepass", "com.amaze.filemanager",
                "org.videolan.vlc", "net.sourceforge.opencamera"
        };
        LinkedHashMap<String, AppEntry> ordered = new LinkedHashMap<String, AppEntry>();
        for (int i = 0; i < featured.length; i++) {
            AppEntry featuredApp = map.get(featured[i]);
            if (featuredApp != null) {
                ordered.put(featured[i], featuredApp);
            }
        }
        for (Map.Entry<String, AppEntry> entry : map.entrySet()) {
            if (!ordered.containsKey(entry.getKey())) {
                ordered.put(entry.getKey(), entry.getValue());
            }
        }

        CatalogIndex.Builder builder = CatalogIndex.builder()
                .repoId("skwmarket")
                .repoName("SkwMarket")
                .generatedAt(System.currentTimeMillis() / 1000L);
        for (AppEntry app : ordered.values()) {
            builder.app(app);
        }
        return builder.build();
    }

    private static AppEntry mergeVersions(AppEntry first, AppEntry second) {
        LinkedHashMap<Integer, AppVersion> byCode = new LinkedHashMap<Integer, AppVersion>();
        // First entry in the combined catalog wins for a given versionCode;
        // callers pass the main repository before archive/Izzy entries.
        for (AppVersion v : first.getVersions()) {
            byCode.put(Integer.valueOf(v.getVersionCode()), v);
        }
        for (AppVersion v : second.getVersions()) {
            if (!byCode.containsKey(Integer.valueOf(v.getVersionCode()))) {
                byCode.put(Integer.valueOf(v.getVersionCode()), v);
            }
        }
        List<AppVersion> versions = new ArrayList<AppVersion>(byCode.values());
        Collections.sort(versions, new java.util.Comparator<AppVersion>() {
            public int compare(AppVersion a, AppVersion b) {
                return b.getVersionCode() - a.getVersionCode();
            }
        });
        if (versions.size() > 12) {
            versions = new ArrayList<AppVersion>(versions.subList(0, 12));
        }
        String name = second.getName() != null && second.getName().length() > 0
                ? second.getName() : first.getName();
        String summary = second.getSummary() != null && second.getSummary().length() > 0
                ? second.getSummary() : first.getSummary();
        String category = second.getCategory() != null && second.getCategory().length() > 0
                ? second.getCategory() : first.getCategory();
        try {
            return AppEntry.builder()
                    .packageName(first.getPackageName())
                    .name(name)
                    .summary(summary == null ? "" : summary)
                    .category(category == null ? "" : category)
                    .license(second.getLicense() == null ? "" : second.getLicense())
                    .versions(versions)
                    .build();
        } catch (Exception ignored) {
            return first;
        }
    }

    // ------------------------------------------------------------------ model

    private static final class RemoteApp {
        String packageName;
        String name;
        String summary;
        String license = "";
        String category = "other";
        long suggestedVersionCode = -1;
        final List<VersionMeta> versions = new ArrayList<VersionMeta>();
        String base;

        AppEntry toEntry() {
            if (packageName == null || versions.isEmpty()) {
                return null;
            }
            LinkedHashMap<Integer, List<VersionMeta>> byCode =
                    new LinkedHashMap<Integer, List<VersionMeta>>();
            for (VersionMeta vm : versions) {
                Integer code = Integer.valueOf(vm.versionCode);
                List<VersionMeta> list = byCode.get(code);
                if (list == null) {
                    list = new ArrayList<VersionMeta>();
                    byCode.put(code, list);
                }
                list.add(vm);
            }
            List<AppVersion> built = new ArrayList<AppVersion>();
            for (List<VersionMeta> variants : byCode.values()) {
                VersionMeta best = variants.get(0);
                built.add(best.toVersion());
            }
            Collections.sort(built, new java.util.Comparator<AppVersion>() {
                public int compare(AppVersion a, AppVersion b) {
                    return b.getVersionCode() - a.getVersionCode();
                }
            });
            if (built.size() > 12) {
                built = new ArrayList<AppVersion>(built.subList(0, 12));
            }
            try {
                return AppEntry.builder()
                        .packageName(packageName)
                        .name(name != null && name.length() > 0 ? name : packageName)
                        .summary(summary == null ? "" : summary)
                        .category(category == null ? "" : category)
                        .license(license == null ? "" : license)
                        .versions(built)
                        .build();
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private static final class VersionMeta {
        int versionCode;
        String versionName;
        String apkName;
        String hash;
        String signer;
        long size;
        int minSdk = 1;
        int targetSdk;
        long added;
        List<String> nativecode = new ArrayList<String>();
        String base;

        AppVersion toVersion() {
            String sha = (hash != null && hash.length() == 64) ? hash : ZERO_SHA;
            String sign = (signer != null && signer.length() == 64) ? signer : ZERO_SHA;
            AppVersion.Builder builder = AppVersion.builder()
                    .versionCode(versionCode)
                    .versionName(versionName != null && versionName.length() > 0
                            ? versionName : String.valueOf(versionCode))
                    .minSdk(minSdk < 1 ? 1 : minSdk)
                    .size(size < 0 ? 0 : size)
                    .apk(base + "/" + apkName)
                    .sha256(sha)
                    .signerSha256(sign)
                    .addedAt(added > 0 ? added / 1000L : 0L);
            if (nativecode != null && !nativecode.isEmpty()) {
                builder.nativeCode(true).abis(new ArrayList<String>(nativecode));
            }
            if (targetSdk > 0) {
                // Stored for completeness; core has no targetSdk field.
            }
            return builder.build();
        }
    }

    // ------------------------------------------------------------- streaming

    private static final class IndexParser {
        private final BufferedReader reader;
        private int peek = -2;
        private final String base;
        private final List<String> preferredAbis;
        private final LinkedHashMap<String, RemoteApp> appsByPackage =
                new LinkedHashMap<String, RemoteApp>();
        private final Map<String, List<VersionMeta>> packagesByName =
                new LinkedHashMap<String, List<VersionMeta>>();
        // Signer hashes repeat across versions of an app; share one String.
        private final Map<String, String> signerIntern =
                new HashMap<String, String>();

        IndexParser(InputStream input, String base, List<String> preferredAbis) {
            this.reader = new BufferedReader(
                    new InputStreamReader(input, java.nio.charset.Charset.forName("UTF-8")), 8192);
            this.base = base;
            this.preferredAbis = preferredAbis == null
                    ? new ArrayList<String>() : preferredAbis;
        }

        Map<String, RemoteApp> parse() throws Exception {
            expect('{');
            skipWs();
            if (peek() == '}') {
                next();
                return appsByPackage;
            }
            while (true) {
                String key = parseString();
                expect(':');
                if ("apps".equals(key)) {
                    parseApps();
                } else if ("packages".equals(key)) {
                    parsePackages();
                } else {
                    skipValue();
                }
                skipWs();
                int c = next();
                if (c == '}') {
                    break;
                }
                if (c != ',') {
                    throw new Exception("Bad index separator");
                }
            }
            attachPackages();
            return appsByPackage;
        }

        private void attachPackages() {
            for (Map.Entry<String, List<VersionMeta>> entry : packagesByName.entrySet()) {
                RemoteApp app = appsByPackage.get(entry.getKey());
                if (app == null) {
                    app = new RemoteApp();
                    app.packageName = entry.getKey();
                    appsByPackage.put(entry.getKey(), app);
                }
                app.versions.addAll(entry.getValue());
                if (app.versions.size() > 1) {
                    pickVariants(app.versions);
                }
            }
        }

        private void pickVariants(List<VersionMeta> versions) {
            // Group by versionCode, preferring a build for this device ABI.
            LinkedHashMap<Integer, VersionMeta> chosen =
                    new LinkedHashMap<Integer, VersionMeta>();
            for (VersionMeta vm : versions) {
                VersionMeta current = chosen.get(Integer.valueOf(vm.versionCode));
                if (current == null || isBetter(vm, current)) {
                    chosen.put(Integer.valueOf(vm.versionCode), vm);
                }
            }
            versions.clear();
            versions.addAll(chosen.values());
        }

        private boolean isBetter(VersionMeta candidate, VersionMeta current) {
            int candidateRank = abiRank(candidate);
            int currentRank = abiRank(current);
            return candidateRank < currentRank;
        }

        private int abiRank(VersionMeta vm) {
            if (vm.nativecode == null || vm.nativecode.isEmpty()) {
                return 0;
            }
            for (int i = 0; i < preferredAbis.size(); i++) {
                if (vm.nativecode.contains(preferredAbis.get(i))) {
                    return i + 1;
                }
            }
            return 1000;
        }

        private void parseApps() throws Exception {
            expect('[');
            skipWs();
            if (peek() == ']') {
                next();
                return;
            }
            while (true) {
                RemoteApp app = parseApp();
                if (app != null && app.packageName != null) {
                    appsByPackage.put(app.packageName, app);
                }
                skipWs();
                int c = next();
                if (c == ']') {
                    break;
                }
                if (c != ',') {
                    throw new Exception("Bad apps separator");
                }
            }
        }

        private RemoteApp parseApp() throws Exception {
            RemoteApp app = new RemoteApp();
            app.base = base;
            int bestRank = Integer.MAX_VALUE;
            expect('{');
            skipWs();
            if (peek() == '}') {
                next();
                return app;
            }
            while (true) {
                String key = parseString();
                expect(':');
                if ("packageName".equals(key)) {
                    app.packageName = parseStringValue();
                } else if ("license".equals(key)) {
                    app.license = parseStringValue();
                } else if ("suggestedVersionCode".equals(key)) {
                    app.suggestedVersionCode = parseNumberOrStringLong();
                } else if ("categories".equals(key)) {
                    app.category = mapCategory(parseStringArray());
                } else if ("localized".equals(key)) {
                    int rankStart = bestRank;
                    String[] fields = parseLocalized();
                    // parseLocalized updates the holders below via thread-local fields.
                    if (localizedRank < rankStart) {
                        bestRank = localizedRank;
                        app.name = localizedName;
                        app.summary = localizedSummary;
                    }
                } else {
                    skipValue();
                }
                skipWs();
                int c = next();
                if (c == '}') {
                    break;
                }
                if (c != ',') {
                    throw new Exception("Bad app separator");
                }
            }
            if (app.summary != null && app.summary.length() > 400) {
                app.summary = app.summary.substring(0, 400);
            }
            return app;
        }

        private int localizedRank = Integer.MAX_VALUE;
        private String localizedName;
        private String localizedSummary;

        private String[] parseLocalized() throws Exception {
            localizedRank = Integer.MAX_VALUE;
            localizedName = null;
            localizedSummary = null;
            expect('{');
            skipWs();
            if (peek() == '}') {
                next();
                return new String[0];
            }
            while (true) {
                String locale = parseString();
                expect(':');
                int rank = localeRank(locale);
                expect('{');
                skipWs();
                if (peek() == '}') {
                    next();
                } else {
                    while (true) {
                        String field = parseString();
                        expect(':');
                        if ("name".equals(field)) {
                            String value = parseStringValue();
                            if (rank <= localizedRank) {
                                localizedRank = rank;
                                localizedName = value;
                            }
                        } else if ("summary".equals(field)) {
                            String value = parseStringValue();
                            if (rank <= localizedRank) {
                                localizedSummary = value;
                            }
                        } else if ("description".equals(field)) {
                            String value = parseStringValue();
                            if (rank <= localizedRank && localizedSummary == null) {
                                localizedSummary = value;
                            }
                        } else {
                            skipValue();
                        }
                        skipWs();
                        int c = next();
                        if (c == '}') {
                            break;
                        }
                        if (c != ',') {
                            throw new Exception("Bad localized separator");
                        }
                    }
                }
                skipWs();
                int c = next();
                if (c == '}') {
                    break;
                }
                if (c != ',') {
                    throw new Exception("Bad localized map separator");
                }
            }
            return new String[]{localizedName, localizedSummary};
        }

        private int localeRank(String locale) {
            if ("ru".equals(locale)) {
                return 0;
            }
            if ("en-US".equals(locale)) {
                return 1;
            }
            if ("en-GB".equals(locale)) {
                return 2;
            }
            if ("en".equals(locale)) {
                return 3;
            }
            return 10;
        }

        private void parsePackages() throws Exception {
            expect('{');
            skipWs();
            if (peek() == '}') {
                next();
                return;
            }
            while (true) {
                String pkg = parseString();
                expect(':');
                List<VersionMeta> list = parsePackageList(pkg);
                if (!list.isEmpty()) {
                    packagesByName.put(pkg, list);
                }
                skipWs();
                int c = next();
                if (c == '}') {
                    break;
                }
                if (c != ',') {
                    throw new Exception("Bad packages separator");
                }
            }
        }

        private List<VersionMeta> parsePackageList(String pkg) throws Exception {
            List<VersionMeta> out = new ArrayList<VersionMeta>();
            expect('[');
            skipWs();
            if (peek() == ']') {
                next();
                return out;
            }
            while (true) {
                VersionMeta vm = parseVersion(pkg);
                if (vm != null && vm.apkName != null && vm.apkName.endsWith(".apk")) {
                    out.add(vm);
                }
                skipWs();
                int c = next();
                if (c == ']') {
                    break;
                }
                if (c != ',') {
                    throw new Exception("Bad package list separator");
                }
            }
            // Keep only the newest 12 versionCodes (best ABI per code) before
            // the list is retained for the whole index. The catalog never
            // shows more than 12 versions per app, and retaining every
            // historical build of every app OOMs on 64 MB-heap devices.
            pickVariants(out);
            Collections.sort(out, new java.util.Comparator<VersionMeta>() {
                public int compare(VersionMeta a, VersionMeta b) {
                    return b.versionCode - a.versionCode;
                }
            });
            if (out.size() > 12) {
                out = new ArrayList<VersionMeta>(out.subList(0, 12));
            }
            return out;
        }

        private VersionMeta parseVersion(String pkg) throws Exception {
            VersionMeta vm = new VersionMeta();
            vm.base = base;
            expect('{');
            skipWs();
            if (peek() == '}') {
                next();
                return vm;
            }
            while (true) {
                String key = parseString();
                expect(':');
                if ("versionCode".equals(key)) {
                    vm.versionCode = (int) parseNumberLong();
                } else if ("versionName".equals(key)) {
                    vm.versionName = parseStringValue();
                } else if ("apkName".equals(key)) {
                    vm.apkName = parseStringValue();
                } else if ("hash".equals(key)) {
                    vm.hash = parseStringValue();
                } else if ("signer".equals(key)) {
                    String signer = parseStringValue();
                    if (signer != null) {
                        String shared = signerIntern.get(signer);
                        if (shared == null) {
                            signerIntern.put(signer, signer);
                        } else {
                            signer = shared;
                        }
                    }
                    vm.signer = signer;
                } else if ("size".equals(key)) {
                    vm.size = parseNumberLong();
                } else if ("minSdkVersion".equals(key)) {
                    vm.minSdk = (int) parseNumberLong();
                } else if ("targetSdkVersion".equals(key)) {
                    vm.targetSdk = (int) parseNumberLong();
                } else if ("added".equals(key)) {
                    vm.added = parseNumberLong();
                } else if ("nativecode".equals(key)) {
                    vm.nativecode = parseStringArray();
                } else {
                    skipValue();
                }
                skipWs();
                int c = next();
                if (c == '}') {
                    break;
                }
                if (c != ',') {
                    throw new Exception("Bad version separator");
                }
            }
            if (vm.versionCode == 0 && pkg != null) {
                // Keep; builder accepts 0.
            }
            return vm;
        }

        private List<String> parseStringArray() throws Exception {
            List<String> out = new ArrayList<String>();
            expect('[');
            skipWs();
            if (peek() == ']') {
                next();
                return out;
            }
            while (true) {
                skipWs();
                if (peek() == '"') {
                    out.add(parseString());
                } else {
                    skipValue();
                }
                skipWs();
                int c = next();
                if (c == ']') {
                    break;
                }
                if (c != ',') {
                    throw new Exception("Bad array separator");
                }
            }
            return out;
        }

        private String mapCategory(List<String> categories) {
            if (categories == null) {
                return "other";
            }
            for (String category : categories) {
                String lower = category.toLowerCase(java.util.Locale.US);
                if (lower.indexOf("multimedia") >= 0 || lower.indexOf("media") >= 0
                        || lower.indexOf("audio") >= 0 || lower.indexOf("video")
                        >= 0 || lower.indexOf("photo") >= 0 || lower.indexOf("camera") >= 0) {
                    return "media";
                }
                if (lower.indexOf("game") >= 0) {
                    return "games";
                }
                if (lower.indexOf("internet") >= 0 || lower.indexOf("communication") >= 0
                        || lower.indexOf("network") >= 0) {
                    return "internet";
                }
                if (lower.indexOf("system") >= 0) {
                    return "system";
                }
                if (lower.indexOf("util") >= 0 || lower.indexOf("develop") >= 0
                        || lower.indexOf("security") >= 0 || lower.indexOf("reading")
                        >= 0 || lower.indexOf("writing") >= 0 || lower.indexOf("office") >= 0) {
                    return "tools";
                }
            }
            return "other";
        }

        // ------------------------------------------------------- tokenizer

        private int next() throws Exception {
            if (peek != -2) {
                int value = peek;
                peek = -2;
                return value;
            }
            return reader.read();
        }

        private int peek() throws Exception {
            if (peek == -2) {
                peek = reader.read();
            }
            return peek;
        }

        private void skipWs() throws Exception {
            int c = peek();
            while (c == ' ' || c == '\n' || c == '\r' || c == '\t') {
                next();
                c = peek();
            }
        }

        private void expect(char expected) throws Exception {
            skipWs();
            int c = next();
            if (c != expected) {
                throw new Exception("Expected '" + expected + "' got " + c);
            }
        }

        private String parseStringValue() throws Exception {
            skipWs();
            if (peek() == '"') {
                return parseString();
            }
            String token = parseToken();
            if ("null".equals(token)) {
                return null;
            }
            return token;
        }

        private long parseNumberOrStringLong() throws Exception {
            skipWs();
            if (peek() == '"') {
                String value = parseString();
                try {
                    return Long.parseLong(value);
                } catch (Exception ignored) {
                    return -1;
                }
            }
            return parseNumberLong();
        }

        private long parseNumberLong() throws Exception {
            String token = parseToken();
            try {
                return Long.parseLong(token);
            } catch (Exception ignored) {
                try {
                    return (long) Double.parseDouble(token);
                } catch (Exception ignored2) {
                    return 0;
                }
            }
        }

        private String parseToken() throws Exception {
            skipWs();
            StringBuilder sb = new StringBuilder();
            int c = peek();
            while (c != -1 && c != ',' && c != '}' && c != ']' && c != ' '
                    && c != '\n' && c != '\r' && c != '\t') {
                sb.append((char) next());
                c = peek();
            }
            return sb.toString();
        }

        private String parseString() throws Exception {
            skipWs();
            int first = next();
            if (first != '"') {
                throw new Exception("Expected string");
            }
            StringBuilder sb = new StringBuilder();
            while (true) {
                int c = next();
                if (c == -1) {
                    throw new Exception("Unterminated string");
                }
                if (c == '"') {
                    break;
                }
                if (c == '\\') {
                    int esc = next();
                    switch (esc) {
                        case '"':
                            sb.append('"');
                            break;
                        case '\\':
                            sb.append('\\');
                            break;
                        case '/':
                            sb.append('/');
                            break;
                        case 'b':
                            sb.append('\b');
                            break;
                        case 'f':
                            sb.append('\f');
                            break;
                        case 'n':
                            sb.append('\n');
                            break;
                        case 'r':
                            sb.append('\r');
                            break;
                        case 't':
                            sb.append('\t');
                            break;
                        case 'u':
                            int value = 0;
                            for (int i = 0; i < 4; i++) {
                                int digit = Character.digit(next(), 16);
                                if (digit < 0) {
                                    digit = 0;
                                }
                                value = value * 16 + digit;
                            }
                            sb.append((char) value);
                            break;
                        default:
                            sb.append((char) esc);
                            break;
                    }
                } else {
                    sb.append((char) c);
                }
            }
            return sb.toString();
        }

        private void skipValue() throws Exception {
            skipWs();
            int c = peek();
            if (c == '"') {
                parseString();
                return;
            }
            if (c == '{') {
                next();
                skipWs();
                if (peek() == '}') {
                    next();
                    return;
                }
                while (true) {
                    parseString();
                    expect(':');
                    skipValue();
                    skipWs();
                    int sep = next();
                    if (sep == '}') {
                        return;
                    }
                    if (sep != ',') {
                        throw new Exception("Bad object separator");
                    }
                }
            }
            if (c == '[') {
                next();
                skipWs();
                if (peek() == ']') {
                    next();
                    return;
                }
                while (true) {
                    skipValue();
                    skipWs();
                    int sep = next();
                    if (sep == ']') {
                        return;
                    }
                    if (sep != ',') {
                        throw new Exception("Bad array separator");
                    }
                }
            }
            parseToken();
        }
    }
}
