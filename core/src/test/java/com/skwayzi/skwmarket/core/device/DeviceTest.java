package com.skwayzi.skwmarket.core.device;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class DeviceTest {

    @Test
    public void legacyDeviceInfoFormattingIsPreserved() {
        DeviceInfo info = new DeviceInfo("HTC", "Desire", "2.3.3", "armeabi-v7a");
        assertEquals("SkwMarket Legacy\nHTC Desire\nAndroid 2.3.3\nArch: armeabi-v7a",
                info.toDisplayString());
        assertEquals("HTC", info.getManufacturer());
        assertEquals("Desire", info.getModel());
        assertEquals("2.3.3", info.getAndroidVersion());
        assertEquals("armeabi-v7a", info.getArchitecture());
    }

    @Test
    public void profileProjectsToLegacyDeviceInfo() {
        DeviceProfile profile = DeviceProfile.builder()
                .manufacturer("Samsung").model("GT-I9000").androidRelease("2.2")
                .sdkInt(8).abis("armeabi-v7a", "armeabi").build();
        DeviceInfo info = profile.toDeviceInfo();
        assertEquals("Samsung", info.getManufacturer());
        assertEquals("GT-I9000", info.getModel());
        assertEquals("2.2", info.getAndroidVersion());
        assertEquals("armeabi-v7a", info.getArchitecture());
    }

    @Test
    public void profileNormalizesAbisAndIsImmutable() {
        List<String> input = new ArrayList<String>(Arrays.asList(" ARMEABI-V7A ", "x86", ""));
        DeviceProfile profile = DeviceProfile.builder()
                .sdkInt(8).abis(input).ramMb(512).freeStorageMb(100).densityDpi(160).build();
        input.add("mips");
        assertEquals(Arrays.asList("armeabi-v7a", "x86"), profile.getAbis());
        try {
            profile.getAbis().add("mips");
            fail("Expected UnsupportedOperationException");
        } catch (UnsupportedOperationException expected) {
            // ok
        }
    }

    @Test
    public void profileDefaultsMarkUnknownValues() {
        DeviceProfile profile = DeviceProfile.builder().sdkInt(4).build();
        assertEquals(-1, profile.getRamMb());
        assertEquals(-1, profile.getFreeStorageMb());
        assertEquals(0, profile.getDensityDpi());
        assertEquals(0, profile.getGlEsVersion());
        assertTrue(profile.getAbis().isEmpty());
        assertEquals("", profile.toDeviceInfo().getArchitecture());
    }

    @Test
    public void invalidProfileIsRejected() {
        try {
            DeviceProfile.builder().sdkInt(0).build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            DeviceProfile.builder().sdkInt(8).densityDpi(-1).build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    @Test
    public void abiHelpers() {
        assertTrue(Abi.isKnown("armeabi-v7a"));
        assertTrue(Abi.isKnown("X86_64"));
        assertFalse(Abi.isKnown("riscv"));
        assertTrue(Abi.intersects(Arrays.asList("ARM64-V8A", "armeabi"), Arrays.asList("arm64-v8a")));
        assertFalse(Abi.intersects(Arrays.asList("armeabi"), Arrays.asList("x86")));
        assertFalse(Abi.intersects(null, Arrays.asList("x86")));
        assertEquals("x86", Abi.normalize("  X86 "));
    }

    @Test
    public void profileEquality() {
        DeviceProfile a = DeviceProfile.builder().sdkInt(8).model("A").abis("armeabi").build();
        DeviceProfile b = DeviceProfile.builder().sdkInt(8).model("A").abis("armeabi").build();
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertFalse(a.equals(DeviceProfile.builder().sdkInt(9).model("A").abis("armeabi").build()));
    }
}
