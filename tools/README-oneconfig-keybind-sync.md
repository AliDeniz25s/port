# OneConfig NeoForge 1.21.1 keybind synchronization patch

This is a replacement build of the existing OneConfig NeoForge 1.21.1 JAR, not
an additional OneConfig mod.

## What it fixes

- Uses NeoForge 1.21.1's KeyMappingLookup.remove(KeyMapping) API when OneConfig
  creates a mirror for Minecraft's Controls screen. It no longer casts
  KeyMapping.MAP to java.util.Map.
- Restores any pre-existing vanilla mapping with the same internal name after
  constructing the OneConfig mirror.
- Keeps the existing OneConfig keybind manager and Controls-screen bridge, so
  rebinding in Minecraft's Controls screen continues to update the OneConfig
  property and OneConfig changes continue to update the mirrored Controls row.
- Retains OneConfig's existing option-save filter for mirror mappings.

## Install

1. Close Minecraft and Prism Launcher.
2. In the OneClient-NeoForge instance's mods folder, remove or move aside the
   old oneconfig-neoforge-1.13.0+neoforge.1.21.1.jar.
3. Put the patched oneconfig-neoforge-1.13.0+neoforge.1.21.1-keybind-sync.jar
   in its place. Do not keep both OneConfig JARs in mods.
4. Keep oneconfigv1-bridge-neoforge-1.21.1-1.13.0.jar installed.
5. Run oneconfig-keybind-migrate.py once. It removes only duplicate
   key_... rows from this instance's options.txt, keeping the last value
   for each repeated key ID. It creates a timestamped backup first.

The migration does not reset Minecraft settings, delete OneConfig config files,
or change resource packs, video settings, controls unrelated to duplicate
entries, or other mod configuration. Pass --dry-run first to preview changes.
Use --options /full/path/to/options.txt when the instance is in another path.

## Validation scope

The build verifies the patched method bytecode, checks that the keybind UI
mixins are present in the OneConfig JAR, and runs a JVM test of the NeoForge
registry-detach behavior against a KeyMappingLookup test double. This is a
build-time compatibility test, not a claim that the user's full modpack has
been launched in-game.
