package org.polyfrost.oneconfigkeybindcleanup;

import net.neoforged.fml.common.Mod;

/** Client-side options.txt duplicate guard for NeoForge 1.21.1. */
@Mod("oneconfig_keybind_cleanup")
public final class OneConfigKeybindCleanupMod {
    public OneConfigKeybindCleanupMod() {
        System.out.println("[OneConfig Keybind Cleanup] Installed options.txt duplicate guard.");
    }
}
