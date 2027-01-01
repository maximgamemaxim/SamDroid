package com.max2idea.android.qube.machine;

import com.max2idea.android.qube.main.Config;

/** Conservative defaults for a newly created generic ARM64 SamDroid VM. */
public final class SamDroidMachineProfile {
    private SamDroidMachineProfile() {
    }

    public static void apply(Machine machine) {
        if (machine == null || !Config.Arch.aarch64.name().equals(machine.getArch())) {
            return;
        }
        // Keep the first boot conservative on a phone. These are virtual devices,
        // not a claim of Samsung S7 or physical Infinix hardware emulation.
        machine.setMemory(1024);
        machine.setCpuNum(1);
        machine.setMouse("usb-tablet");
        machine.setNetwork(Config.USER);
        machine.setSoundCard("intel-hda");
    }
}
