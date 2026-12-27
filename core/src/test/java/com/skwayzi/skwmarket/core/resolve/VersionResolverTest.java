package com.skwayzi.skwmarket.core.resolve;

import com.skwayzi.skwmarket.core.TestFixtures;
import com.skwayzi.skwmarket.core.catalog.AppEntry;
import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.catalog.CatalogIndex;
import com.skwayzi.skwmarket.core.compat.CompatHints;
import com.skwayzi.skwmarket.core.compat.ReasonCode;
import com.skwayzi.skwmarket.core.compat.Verdict;
import com.skwayzi.skwmarket.core.device.DeviceProfile;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class VersionResolverTest {

    private final VersionResolver resolver = new VersionResolver();

    @Test
    public void selectsLatestCompatibleVersion() {
        AppVersion v1 = TestFixtures.version(1, 4).build();
        AppVersion v2 = TestFixtures.version(2, 10).build(); // too new for API 8
        AppVersion v3 = TestFixtures.version(3, 14).build(); // too new for API 8
        AppEntry app = TestFixtures.app("a.b", v1, v2, v3);
        Selection selection = resolver.resolve(TestFixtures.device(8).build(), app);
        assertTrue(selection.hasVersion());
        assertEquals(1, selection.getVersion().getVersionCode());
        assertEquals(Verdict.COMPATIBLE, selection.getResult().getVerdict());
    }

    @Test
    public void compatibleWinsOverHigherVersionWithWarnings() {
        AppVersion clean = TestFixtures.version(1, 4).build();
        AppVersion warning = TestFixtures.version(2, 4).minRamMb(Integer.valueOf(1024)).build();
        AppEntry app = TestFixtures.app("a.b", clean, warning);
        Selection selection = resolver.resolve(TestFixtures.device(8).build(), app);
        assertEquals(1, selection.getVersion().getVersionCode());
        assertEquals(Verdict.COMPATIBLE, selection.getResult().getVerdict());

        // On a stronger device the higher version is clean and gets selected.
        DeviceProfile strong = TestFixtures.device(8).ramMb(2048).build();
        assertEquals(2, resolver.resolve(strong, app).getVersion().getVersionCode());
    }

    @Test
    public void picksHighestVersionCodeWithinSameVerdict() {
        AppVersion v5 = TestFixtures.version(5, 4).build();
        AppVersion v9 = TestFixtures.version(9, 4).build();
        AppVersion v7 = TestFixtures.version(7, 4).build();
        AppEntry app = TestFixtures.app("a.b", v5, v9, v7);
        assertEquals(9, resolver.resolve(TestFixtures.device(8).build(), app)
                .getVersion().getVersionCode());

        AppVersion w1 = TestFixtures.version(3, 4).minRamMb(Integer.valueOf(1024)).build();
        AppVersion w2 = TestFixtures.version(4, 4).minRamMb(Integer.valueOf(1024)).build();
        AppEntry warned = TestFixtures.app("c.d", w1, w2);
        Selection s = resolver.resolve(TestFixtures.device(8).build(), warned);
        assertEquals(4, s.getVersion().getVersionCode());
        assertEquals(Verdict.WARNINGS, s.getResult().getVerdict());
    }

    @Test
    public void explainsWhyNoVersionFits() {
        AppVersion old = TestFixtures.version(1, 14).build();
        AppVersion newer = TestFixtures.version(2, 16).build();
        AppEntry app = TestFixtures.app("a.b", old, newer);
        Selection selection = resolver.resolve(TestFixtures.device(8).build(), app);
        assertFalse(selection.hasVersion());
        assertNull(selection.getVersion());
        assertNotNull(selection.getResult());
        assertEquals(Verdict.INCOMPATIBLE, selection.getResult().getVerdict());
        boolean minSdk = false;
        for (int i = 0; i < selection.getResult().getReasons().size(); i++) {
            if (selection.getResult().getReasons().get(i).getCode() == ReasonCode.MIN_SDK_TOO_HIGH) {
                minSdk = true;
            }
        }
        assertTrue(minSdk);
    }

    @Test
    public void hintsCanDowngradeToWarnings() {
        AppEntry app = TestFixtures.app("a.b", TestFixtures.version(1, 4).build());
        Selection selection = resolver.resolve(TestFixtures.device(8).build(), app,
                new CompatHints(true));
        assertTrue(selection.hasVersion());
        assertEquals(Verdict.WARNINGS, selection.getResult().getVerdict());
    }

    @Test
    public void planUpdatesOnlyForInstalledAppsWithNewerTarget() {
        AppVersion a1 = TestFixtures.version(1, 4).build();
        AppVersion a2 = TestFixtures.version(3, 4).build();
        AppVersion a3 = TestFixtures.version(4, 14).build(); // too new
        AppEntry appUpdatable = TestFixtures.app("app.updatable", a1, a2, a3);

        AppVersion b1 = TestFixtures.version(1, 4).build();
        AppVersion b2 = TestFixtures.version(2, 4).build();
        AppEntry appCurrent = TestFixtures.app("app.current", b1, b2);

        AppEntry appNotInstalled = TestFixtures.app("app.not.installed", TestFixtures.version(5, 4).build());

        AppVersion c1 = TestFixtures.version(1, 4).build();
        AppVersion c2 = TestFixtures.version(2, 14).build(); // only newer is incompatible
        AppEntry appBlocked = TestFixtures.app("app.blocked", c1, c2);

        CatalogIndex index = CatalogIndex.builder()
                .repoId("main").repoName("SkwMarket").generatedAt(1L)
                .app(appUpdatable).app(appCurrent).app(appNotInstalled).app(appBlocked)
                .build();

        Map<String, Integer> installed = new HashMap<String, Integer>();
        installed.put("app.updatable", Integer.valueOf(1));
        installed.put("app.current", Integer.valueOf(2));
        installed.put("app.blocked", Integer.valueOf(1));
        installed.put("not.in.catalog", Integer.valueOf(7));

        UpdatePlan plan = resolver.planUpdates(TestFixtures.device(8).build(), index, installed);
        assertEquals(1, plan.size());
        assertFalse(plan.isEmpty());
        UpdateItem item = plan.getUpdates().get(0);
        assertEquals("app.updatable", item.getPackageName());
        assertEquals(1, item.getInstalledVersionCode());
        assertEquals(3, item.getTarget().getVersionCode());
        assertEquals(Verdict.COMPATIBLE, item.getResult().getVerdict());
    }

    @Test
    public void emptyOrMissingInstalledMapGivesEmptyPlan() {
        CatalogIndex index = CatalogIndex.builder()
                .repoId("main").repoName("SkwMarket").generatedAt(1L).build();
        assertTrue(resolver.planUpdates(TestFixtures.device(8).build(), index,
                new HashMap<String, Integer>()).isEmpty());
        assertTrue(resolver.planUpdates(TestFixtures.device(8).build(), index, null).isEmpty());
    }
}
