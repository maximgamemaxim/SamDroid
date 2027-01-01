package com.maximgamemaxim.samdroid;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

public class SamsungFirmwareGuardTest {
    @Test
    public void odinPackagesAreBlocked() {
        SamsungFirmwareGuard.Assessment assessment = SamsungFirmwareGuard.assess(
                "/sdcard/Download/G930FXXU5AQK1.tar.md5");
        assertEquals(SamsungFirmwareGuard.Kind.SAMSUNG_ODIN_PACKAGE, assessment.getKind());
        assertTrue(assessment.isBlockedForVmDisk());
    }

    @Test
    public void twrpImageIsBlocked() {
        SamsungFirmwareGuard.Assessment assessment = SamsungFirmwareGuard.assess(
                "twrp-3.7.0-herolte.img");
        assertEquals(SamsungFirmwareGuard.Kind.TWRP_RECOVERY, assessment.getKind());
        assertTrue(assessment.isBlockedForVmDisk());
    }

    @Test
    public void installerArchivesAreNotVmDisks() {
        SamsungFirmwareGuard.Assessment assessment = SamsungFirmwareGuard.assess(
                "custom-rom.zip");
        assertEquals(SamsungFirmwareGuard.Kind.DEVICE_SPECIFIC_PACKAGE, assessment.getKind());
        assertTrue(assessment.isBlockedForVmDisk());
    }

    @Test
    public void genericDiskImagesAreNotBlockedByName() {
        assertFalse(SamsungFirmwareGuard.assess("linux-arm64.qcow2").isBlockedForVmDisk());
        assertFalse(SamsungFirmwareGuard.assess("installer.raw").isBlockedForVmDisk());
        assertFalse(SamsungFirmwareGuard.assess("os.iso").isBlockedForVmDisk());
    }

    @Test
    public void unknownImageRequiresSeparateVerification() {
        SamsungFirmwareGuard.Assessment assessment = SamsungFirmwareGuard.assess("boot.img");
        assertEquals(SamsungFirmwareGuard.Kind.UNKNOWN, assessment.getKind());
        assertFalse(assessment.isBlockedForVmDisk());
    }

    @Test
    public void nullAndEmptyNamesAreUnknown() {
        assertEquals(SamsungFirmwareGuard.Kind.UNKNOWN,
                SamsungFirmwareGuard.assess(null).getKind());
        assertEquals(SamsungFirmwareGuard.Kind.UNKNOWN,
                SamsungFirmwareGuard.assess("  ").getKind());
    }
}
