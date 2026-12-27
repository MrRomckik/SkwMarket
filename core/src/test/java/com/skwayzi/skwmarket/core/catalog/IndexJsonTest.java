package com.skwayzi.skwmarket.core.catalog;

import com.skwayzi.skwmarket.core.TestFixtures;
import com.skwayzi.skwmarket.core.json.JsonException;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class IndexJsonTest {

    private static CatalogIndex sampleIndex() {
        AppVersion full = TestFixtures.version(12, 4)
                .versionName("1.2")
                .maxSdk(Integer.valueOf(19))
                .nativeCode(true)
                .abis(Arrays.asList("armeabi", "armeabi-v7a"))
                .densities(Arrays.asList(Integer.valueOf(160), Integer.valueOf(240)))
                .minRamMb(Integer.valueOf(256))
                .minGlEs(Integer.valueOf(0x00010000))
                .size(1234567L)
                .apk("org.example.app_12.apk")
                .permissions(Arrays.asList("INTERNET", "WRITE_EXTERNAL_STORAGE"))
                .addedAt(1790000001L)
                .build();
        AppVersion minimal = TestFixtures.version(5, 3)
                .versionName("0.5")
                .size(1000L)
                .addedAt(0L)
                .build();
        AppEntry appA = AppEntry.builder()
                .packageName("org.example.app")
                .name("Example")
                .summary("Example app")
                .category("tools")
                .license("GPL-3.0")
                .version(full)
                .version(minimal)
                .build();
        AppEntry appB = TestFixtures.app("com.other.game", TestFixtures.version(1, 8).build());
        return CatalogIndex.builder()
                .repoId("main")
                .repoName("SkwMarket")
                .generatedAt(1790000000L)
                .app(appA)
                .app(appB)
                .build();
    }

    @Test
    public void roundTripsThroughJson() {
        CatalogIndex original = sampleIndex();
        String json = IndexJson.toJson(original);
        CatalogIndex parsed = IndexJson.parse(json);
        assertEquals(original, parsed);
        assertEquals(2, parsed.getApps().size());
        AppEntry app = parsed.findApp("org.example.app");
        assertNotNull(app);
        assertEquals("Example", app.getName());
        assertEquals(2, app.getVersions().size());
        AppVersion full = app.findVersion(12);
        assertNotNull(full);
        assertEquals("1.2", full.getVersionName());
        assertEquals(Integer.valueOf(19), full.getMaxSdk());
        assertTrue(full.isNativeCode());
        assertEquals(Arrays.asList("armeabi", "armeabi-v7a"), full.getAbis());
        assertEquals(Arrays.asList(Integer.valueOf(160), Integer.valueOf(240)), full.getDensities());
        assertEquals(Integer.valueOf(256), full.getMinRamMb());
        assertEquals(Integer.valueOf(0x00010000), full.getMinGlEs());
        assertEquals(1234567L, full.getSize());
        assertEquals(Arrays.asList("INTERNET", "WRITE_EXTERNAL_STORAGE"), full.getPermissions());
        assertNull(parsed.findApp("missing"));
    }

    @Test
    public void omitsOptionalFieldsWhenAbsent() {
        CatalogIndex index = CatalogIndex.builder()
                .repoId("main").repoName("SkwMarket").generatedAt(1L)
                .app(TestFixtures.app("a.b", TestFixtures.version(1, 4).build()))
                .build();
        String json = IndexJson.toJson(index);
        assertFalse(json.contains("maxSdk"));
        assertFalse(json.contains("densities"));
        assertFalse(json.contains("minRamMb"));
        assertFalse(json.contains("minGlEs"));
        assertFalse(json.contains("abis"));
        assertFalse(json.contains("permissions"));
        assertTrue(json.contains("\"nativeCode\":false"));
    }

    @Test
    public void canonicalJsonIsIndependentOfInputKeyOrder() {
        CatalogIndex index = sampleIndex();
        String canonical = IndexJson.toCanonicalJson(index);
        // Same data with different key order and whitespace.
        String shuffled = "{ \"apps\": [ { \"versions\": [ { \"sha256\": \"" + TestFixtures.SHA_A
                + "\", \"signerSha256\": \"" + TestFixtures.SHA_B + "\", \"apk\": \"a.apk\", "
                + "\"size\": 1, \"minSdk\": 4, \"versionName\": \"1\", \"versionCode\": 1 } ], "
                + "\"name\": \"a\", \"package\": \"a.b\" } ], \"repo\": { \"name\": \"SkwMarket\", "
                + "\"id\": \"main\", \"generatedAt\": 1 }, \"schema\": 1 }";
        CatalogIndex parsed = IndexJson.parse(shuffled);
        assertEquals(IndexJson.toCanonicalJson(parsed), IndexJson.toCanonicalJson(IndexJson.parse(
                IndexJson.toJson(parsed))));
        assertTrue(canonical.startsWith("{\"apps\":[{\"category\":\"tools\""));
    }

    @Test
    public void rejectsUnsupportedSchemaAndBadStructure() {
        assertParseFails("{\"schema\":2,\"repo\":{\"id\":\"m\",\"name\":\"n\",\"generatedAt\":1},\"apps\":[]}");
        assertParseFails("{\"schema\":1,\"repo\":{\"id\":\"m\",\"name\":\"n\",\"generatedAt\":1}}");
        assertParseFails("not json");
        assertParseFails("[]");
    }

    @Test
    public void rejectsInvalidEntries() {
        // duplicate versionCode
        String dup = "{\"schema\":1,\"repo\":{\"id\":\"m\",\"name\":\"n\",\"generatedAt\":1},\"apps\":[{\"package\":\"a.b\","
                + "\"name\":\"A\",\"versions\":["
                + versionJson(1) + "," + versionJson(1) + "]}]}";
        assertParseFails(dup);
        // missing sha256
        String noSha = "{\"schema\":1,\"repo\":{\"id\":\"m\",\"name\":\"n\",\"generatedAt\":1},\"apps\":[{\"package\":\"a.b\","
                + "\"name\":\"A\",\"versions\":[{\"versionCode\":1,\"versionName\":\"1\",\"minSdk\":4,"
                + "\"size\":1,\"apk\":\"a.apk\",\"signerSha256\":\"bb\"}]}]}";
        assertParseFails(noSha);
        // duplicate packages
        String dupPkg = "{\"schema\":1,\"repo\":{\"id\":\"m\",\"name\":\"n\",\"generatedAt\":1},\"apps\":["
                + appJson("a.b", versionJson(1)) + "," + appJson("a.b", versionJson(2)) + "]}";
        assertParseFails(dupPkg);
    }

    @Test
    public void buildersValidate() {
        try {
            AppEntry.builder().packageName("a").name("A").build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            TestFixtures.version(1, 0).build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            TestFixtures.version(1, 5).maxSdk(Integer.valueOf(4)).build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    private static String versionJson(int code) {
        return "{\"versionCode\":" + code + ",\"versionName\":\"1\",\"minSdk\":4,\"size\":1,"
                + "\"apk\":\"a.apk\",\"sha256\":\"" + TestFixtures.SHA_A + "\",\"signerSha256\":\""
                + TestFixtures.SHA_B + "\"}";
    }

    private static String appJson(String pkg, String version) {
        return "{\"package\":\"" + pkg + "\",\"name\":\"A\",\"versions\":[" + version + "]}";
    }

    private static void assertParseFails(String json) {
        try {
            IndexJson.parse(json);
            fail("Expected JsonException for: " + json);
        } catch (JsonException expected) {
            // ok
        }
    }
}
