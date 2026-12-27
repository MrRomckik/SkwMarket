package com.skwayzi.skwmarket.core.catalog;

import com.skwayzi.skwmarket.core.json.Json;
import com.skwayzi.skwmarket.core.json.JsonException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JSON codec for {@link CatalogIndex} (schema v1). */
public final class IndexJson {

    private IndexJson() {
    }

    /** Compact, human-friendly JSON in schema field order. */
    public static String toJson(CatalogIndex index) {
        return Json.stringify(toMap(index));
    }

    /** Deterministic compact JSON (sorted keys) used for signing. */
    public static String toCanonicalJson(CatalogIndex index) {
        return Json.stringifyCanonical(toMap(index));
    }

    public static CatalogIndex parse(String json) {
        Map<String, Object> root = Json.parseObject(json);
        try {
            int schema = Json.getInt(root, "schema");
            if (schema != CatalogIndex.SCHEMA) {
                throw new JsonException("Unsupported schema: " + schema);
            }
            Map<String, Object> repo = Json.getObject(root, "repo");
            CatalogIndex.Builder builder = CatalogIndex.builder()
                    .schema(schema)
                    .repoId(Json.getString(repo, "id"))
                    .repoName(Json.getString(repo, "name"))
                    .generatedAt(Json.getLong(repo, "generatedAt"));
            List<Object> apps = Json.getList(root, "apps");
            for (Object appObj : apps) {
                builder.app(parseApp(asObject(appObj, "app")));
            }
            return builder.build();
        } catch (IllegalArgumentException ex) {
            throw new JsonException("Invalid catalog index: " + ex.getMessage(), ex);
        }
    }

    private static AppEntry parseApp(Map<String, Object> obj) {
        AppEntry.Builder builder = AppEntry.builder()
                .packageName(Json.getString(obj, "package"))
                .name(Json.getString(obj, "name"))
                .summary(Json.optString(obj, "summary", ""))
                .category(Json.optString(obj, "category", ""))
                .license(Json.optString(obj, "license", ""));
        List<Object> versions = Json.getList(obj, "versions");
        for (Object versionObj : versions) {
            builder.version(parseVersion(asObject(versionObj, "version")));
        }
        return builder.build();
    }

    private static AppVersion parseVersion(Map<String, Object> obj) {
        AppVersion.Builder builder = AppVersion.builder()
                .versionCode(Json.getInt(obj, "versionCode"))
                .versionName(Json.getString(obj, "versionName"))
                .minSdk(Json.getInt(obj, "minSdk"))
                .maxSdk(Json.optInt(obj, "maxSdk", null))
                .nativeCode(Json.optBoolean(obj, "nativeCode", false))
                .abis(stringList(Json.optList(obj, "abis")))
                .densities(intList(Json.optList(obj, "densities")))
                .minRamMb(Json.optInt(obj, "minRamMb", null))
                .minGlEs(Json.optInt(obj, "minGlEs", null))
                .size(Json.getLong(obj, "size"))
                .apk(Json.getString(obj, "apk"))
                .sha256(Json.getString(obj, "sha256"))
                .signerSha256(Json.getString(obj, "signerSha256"))
                .permissions(stringList(Json.optList(obj, "permissions")))
                .addedAt(Json.optLong(obj, "addedAt", Long.valueOf(0L)).longValue());
        return builder.build();
    }

    private static Map<String, Object> toMap(CatalogIndex index) {
        Map<String, Object> root = new LinkedHashMap<String, Object>();
        root.put("schema", Integer.valueOf(index.getSchema()));
        Map<String, Object> repo = new LinkedHashMap<String, Object>();
        repo.put("id", index.getRepoId());
        repo.put("name", index.getRepoName());
        repo.put("generatedAt", Long.valueOf(index.getGeneratedAt()));
        root.put("repo", repo);

        List<Object> apps = new ArrayList<Object>();
        for (AppEntry app : index.getApps()) {
            apps.add(appToMap(app));
        }
        root.put("apps", apps);
        return root;
    }

    private static Map<String, Object> appToMap(AppEntry app) {
        Map<String, Object> obj = new LinkedHashMap<String, Object>();
        obj.put("package", app.getPackageName());
        obj.put("name", app.getName());
        obj.put("summary", app.getSummary());
        obj.put("category", app.getCategory());
        obj.put("license", app.getLicense());
        List<Object> versions = new ArrayList<Object>();
        for (AppVersion v : app.getVersions()) {
            versions.add(versionToMap(v));
        }
        obj.put("versions", versions);
        return obj;
    }

    private static Map<String, Object> versionToMap(AppVersion v) {
        Map<String, Object> obj = new LinkedHashMap<String, Object>();
        obj.put("versionCode", Integer.valueOf(v.getVersionCode()));
        obj.put("versionName", v.getVersionName());
        obj.put("minSdk", Integer.valueOf(v.getMinSdk()));
        if (v.getMaxSdk() != null) {
            obj.put("maxSdk", v.getMaxSdk());
        }
        obj.put("nativeCode", Boolean.valueOf(v.isNativeCode()));
        if (!v.getAbis().isEmpty()) {
            obj.put("abis", new ArrayList<Object>(v.getAbis()));
        }
        if (!v.getDensities().isEmpty()) {
            List<Object> densities = new ArrayList<Object>();
            for (Integer d : v.getDensities()) {
                densities.add(d);
            }
            obj.put("densities", densities);
        }
        if (v.getMinRamMb() != null) {
            obj.put("minRamMb", v.getMinRamMb());
        }
        if (v.getMinGlEs() != null) {
            obj.put("minGlEs", v.getMinGlEs());
        }
        obj.put("size", Long.valueOf(v.getSize()));
        obj.put("apk", v.getApk());
        obj.put("sha256", v.getSha256());
        obj.put("signerSha256", v.getSignerSha256());
        if (!v.getPermissions().isEmpty()) {
            obj.put("permissions", new ArrayList<Object>(v.getPermissions()));
        }
        obj.put("addedAt", Long.valueOf(v.getAddedAt()));
        return obj;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asObject(Object value, String what) {
        if (!(value instanceof Map)) {
            throw new JsonException("Expected object for " + what);
        }
        return (Map<String, Object>) value;
    }

    private static List<String> stringList(List<Object> raw) {
        List<String> out = new ArrayList<String>();
        if (raw == null) {
            return out;
        }
        for (Object o : raw) {
            if (!(o instanceof String)) {
                throw new JsonException("Expected string in list");
            }
            out.add((String) o);
        }
        return out;
    }

    private static List<Integer> intList(List<Object> raw) {
        List<Integer> out = new ArrayList<Integer>();
        if (raw == null) {
            return out;
        }
        for (Object o : raw) {
            if (!(o instanceof Number)) {
                throw new JsonException("Expected number in list");
            }
            out.add(Integer.valueOf(((Number) o).intValue()));
        }
        return out;
    }
}
