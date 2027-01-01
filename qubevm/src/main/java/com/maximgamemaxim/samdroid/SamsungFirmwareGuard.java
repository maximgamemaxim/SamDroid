package com.maximgamemaxim.samdroid;

import java.util.Locale;

/**
 * Conservative filename-based guard for images attached to a generic QEMU VM.
 *
 * <p>This is deliberately not a firmware parser. A filename cannot prove that an image is
 * compatible with a QEMU machine. Samsung Odin packages and TWRP images are rejected when
 * selected as VM disks because they need the physical Samsung bootloader and device drivers.
 * Other images still need to be checked against the selected guest architecture and machine.
 */
public final class SamsungFirmwareGuard {
    public enum Kind {
        GENERIC_VM_DISK,
        SAMSUNG_ODIN_PACKAGE,
        DEVICE_SPECIFIC_PACKAGE,
        TWRP_RECOVERY,
        UNKNOWN
    }

    public static final class Assessment {
        private final Kind kind;
        private final String fileName;

        private Assessment(Kind kind, String fileName) {
            this.kind = kind;
            this.fileName = fileName;
        }

        public Kind getKind() {
            return kind;
        }

        public String getFileName() {
            return fileName;
        }

        public boolean isBlockedForVmDisk() {
            return kind == Kind.SAMSUNG_ODIN_PACKAGE
                    || kind == Kind.DEVICE_SPECIFIC_PACKAGE || kind == Kind.TWRP_RECOVERY;
        }
    }

    private SamsungFirmwareGuard() {
    }

    public static Assessment assess(String pathOrFileName) {
        String fileName = baseName(pathOrFileName);
        String lower = fileName.toLowerCase(Locale.ROOT);

        if (lower.contains("twrp")
                && (lower.endsWith(".img") || lower.endsWith(".zip")
                || lower.endsWith(".tar") || lower.endsWith(".tar.md5"))) {
            return new Assessment(Kind.TWRP_RECOVERY, fileName);
        }
        if (lower.endsWith(".tar.md5") || lower.endsWith(".tar")) {
            return new Assessment(Kind.SAMSUNG_ODIN_PACKAGE, fileName);
        }
        // A ZIP is an installer package, not a raw VM disk, even when its name
        // does not contain a Samsung model.
        if (lower.endsWith(".zip")) {
            return new Assessment(Kind.DEVICE_SPECIFIC_PACKAGE, fileName);
        }
        if (lower.endsWith(".qcow2") || lower.endsWith(".raw") || lower.endsWith(".iso")) {
            return new Assessment(Kind.GENERIC_VM_DISK, fileName);
        }
        return new Assessment(Kind.UNKNOWN, fileName);
    }

    public static boolean isBlockedForVmDisk(Assessment assessment) {
        return assessment != null && assessment.isBlockedForVmDisk();
    }

    private static String baseName(String pathOrFileName) {
        if (pathOrFileName == null) {
            return "";
        }
        String value = pathOrFileName.trim();
        int slash = Math.max(value.lastIndexOf('/'), value.lastIndexOf('\\'));
        return slash >= 0 ? value.substring(slash + 1) : value;
    }
}
