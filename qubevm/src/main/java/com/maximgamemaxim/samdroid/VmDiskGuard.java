package com.maximgamemaxim.samdroid;

import com.max2idea.android.qube.machine.Machine.FileType;
import com.max2idea.android.qube.machine.StorageDeviceConfig;

/** Applies the filename guard at every VM-disk selection boundary. */
public final class VmDiskGuard {
    private VmDiskGuard() {
    }

    public static boolean isVmDisk(FileType type) {
        return type == FileType.HDA || type == FileType.HDB
                || type == FileType.HDC || type == FileType.HDD
                || type == FileType.CDROM || type == FileType.USB
                || type == FileType.FDA || type == FileType.FDB;
    }

    public static boolean isBlocked(FileType type, String path) {
        return isVmDisk(type) && SamsungFirmwareGuard.isBlockedForVmDisk(
                SamsungFirmwareGuard.assess(path));
    }

    public static boolean isBlocked(StorageDeviceConfig device, String path) {
        if (device == null) {
            return false;
        }
        String deviceType = device.getDeviceType();
        FileType type = null;
        if (StorageDeviceConfig.TYPE_DISK.equals(deviceType)) {
            type = FileType.HDA;
        } else if (StorageDeviceConfig.TYPE_CDROM.equals(deviceType)) {
            type = FileType.CDROM;
        } else if (StorageDeviceConfig.TYPE_USB.equals(deviceType)) {
            type = FileType.USB;
        } else if (StorageDeviceConfig.TYPE_FLOPPY.equals(deviceType)) {
            type = FileType.FDA;
        }
        return isBlocked(type, path);
    }
}
