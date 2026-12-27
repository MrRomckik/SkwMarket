package com.skwayzi.skwmarket.core.compat;

import com.skwayzi.skwmarket.core.TestFixtures;
import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.device.DeviceProfile;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CompatibilityEngineTest {

    private final CompatibilityEngine engine = new CompatibilityEngine();

    private static boolean hasCode(CompatibilityResult result, ReasonCode code) {
        for (Reason r : result.getReasons()) {
            if (r.getCode() == code) {
                return true;
            }
        }
        return false;
    }

    @Test
    public void cleanDeviceIsCompatible() {
        DeviceProfile device = TestFixtures.device(10).build();
        AppVersion app = TestFixtures.version(1, 4).build();
        CompatibilityResult result = engine.check(device, app);
        assertEquals(Verdict.COMPATIBLE, result.getVerdict());
        assertTrue(result.isInstallable());
        assertFalse(result.hasWarnings());
        assertTrue(result.getReasons().isEmpty());
    }

    @Test
    public void minSdkTooHighBlocks() {
        DeviceProfile device = TestFixtures.device(4).build();
        AppVersion app = TestFixtures.version(1, 8).build();
        CompatibilityResult result = engine.check(device, app);
        assertEquals(Verdict.INCOMPATIBLE, result.getVerdict());
        assertFalse(result.isInstallable());
        assertTrue(hasCode(result, ReasonCode.MIN_SDK_TOO_HIGH));
    }

    @Test
    public void maxSdkTooLowBlocks() {
        DeviceProfile device = TestFixtures.device(22).build();
        AppVersion app = TestFixtures.version(1, 4).maxSdk(Integer.valueOf(19)).build();
        CompatibilityResult result = engine.check(device, app);
        assertEquals(Verdict.INCOMPATIBLE, result.getVerdict());
        assertTrue(hasCode(result, ReasonCode.MAX_SDK_TOO_LOW));
    }

    @Test
    public void abiMismatchBlocksOnlyForNativeApps() {
        DeviceProfile x86Device = TestFixtures.device(10).abis("x86").build();
        AppVersion nativeArm = TestFixtures.version(1, 4).nativeCode(true)
                .abis(Arrays.asList("armeabi", "armeabi-v7a")).build();
        CompatibilityResult blocked = engine.check(x86Device, nativeArm);
        assertEquals(Verdict.INCOMPATIBLE, blocked.getVerdict());
        assertTrue(hasCode(blocked, ReasonCode.NO_MATCHING_ABI));

        // Matching ABI, case-insensitive.
        DeviceProfile armDevice = TestFixtures.device(10).abis("ARM64-V8A", "armeabi-v7a").build();
        AppVersion armApp = TestFixtures.version(1, 4).nativeCode(true)
                .abis(Arrays.asList("ARM64-V8A")).build();
        assertEquals(Verdict.COMPATIBLE, engine.check(armDevice, armApp).getVerdict());

        // Pure Java app: ABI list is irrelevant.
        AppVersion javaApp = TestFixtures.version(1, 4).nativeCode(false)
                .abis(Arrays.asList("armeabi")).build();
        assertEquals(Verdict.COMPATIBLE, engine.check(x86Device, javaApp).getVerdict());

        // Native app without declared ABIs cannot be checked -> not blocked.
        AppVersion noAbi = TestFixtures.version(1, 4).nativeCode(true).build();
        assertEquals(Verdict.COMPATIBLE, engine.check(x86Device, noAbi).getVerdict());
    }

    @Test
    public void warningsDoNotBlock() {
        DeviceProfile weakDevice = TestFixtures.device(10)
                .ramMb(256).freeStorageMb(5).glEsVersion(0x00010000).densityDpi(320).build();
        AppVersion heavyApp = TestFixtures.version(1, 4)
                .size(20L * 1024L * 1024L)
                .minRamMb(Integer.valueOf(512))
                .minGlEs(Integer.valueOf(0x00020000))
                .densities(Arrays.asList(Integer.valueOf(160), Integer.valueOf(240)))
                .build();
        CompatibilityResult result = engine.check(weakDevice, heavyApp, new CompatHints(true));
        assertEquals(Verdict.WARNINGS, result.getVerdict());
        assertTrue(result.isInstallable());
        assertTrue(hasCode(result, ReasonCode.LOW_RAM));
        assertTrue(hasCode(result, ReasonCode.GLES_TOO_LOW));
        assertTrue(hasCode(result, ReasonCode.LOW_STORAGE));
        assertTrue(hasCode(result, ReasonCode.DENSITY_MISMATCH));
        assertTrue(hasCode(result, ReasonCode.CROWD_PROBLEMS));
    }

    @Test
    public void unknownDeviceValuesProduceNoWarnings() {
        DeviceProfile unknown = DeviceProfile.builder().sdkInt(10).build();
        AppVersion demanding = TestFixtures.version(1, 4)
                .minRamMb(Integer.valueOf(2048))
                .minGlEs(Integer.valueOf(0x00030000))
                .densities(Arrays.asList(Integer.valueOf(480)))
                .size(200L * 1024L * 1024L)
                .build();
        CompatibilityResult result = engine.check(unknown, demanding, new CompatHints(true));
        assertEquals(Verdict.WARNINGS, result.getVerdict());
        assertEquals(1, result.getReasons().size());
        assertTrue(hasCode(result, ReasonCode.CROWD_PROBLEMS));
    }

    @Test
    public void blockingReasonWinsOverWarnings() {
        DeviceProfile device = TestFixtures.device(4).ramMb(64).build();
        AppVersion app = TestFixtures.version(1, 8).minRamMb(Integer.valueOf(512)).build();
        CompatibilityResult result = engine.check(device, app);
        assertEquals(Verdict.INCOMPATIBLE, result.getVerdict());
        assertTrue(hasCode(result, ReasonCode.MIN_SDK_TOO_HIGH));
        assertTrue(hasCode(result, ReasonCode.LOW_RAM));
    }

    @Test
    public void minSdkIsInclusive() {
        DeviceProfile device = TestFixtures.device(8).build();
        assertEquals(Verdict.COMPATIBLE,
                engine.check(device, TestFixtures.version(1, 8).build()).getVerdict());
    }

    @Test
    public void storageRequirementFormula() {
        assertEquals(10L, CompatibilityEngine.requiredStorageMb(0L));
        assertEquals(11L, CompatibilityEngine.requiredStorageMb(1L));
        assertEquals(11L, CompatibilityEngine.requiredStorageMb(1024L * 1024L));
        assertEquals(12L, CompatibilityEngine.requiredStorageMb(1024L * 1024L + 1L));
    }

    @Test
    public void formatGlEs() {
        assertEquals("2.0", CompatibilityEngine.formatGlEs(0x00020000));
        assertEquals("3.1", CompatibilityEngine.formatGlEs(0x00030001));
    }
}
