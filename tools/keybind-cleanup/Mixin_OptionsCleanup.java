package org.polyfrost.oneconfigkeybindcleanup.mixin;

import java.io.File;
import net.minecraft.client.Options;
import org.polyfrost.oneconfigkeybindcleanup.OptionFileDeduplicator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EarlyDisplay reads options.txt before any ordinary mod is loaded. The file
 * is therefore cleaned after Minecraft has loaded it, and again every time
 * Minecraft saves it, so a bad duplicate cannot survive into the next launch.
 */
@Mixin(Options.class)
public abstract class Mixin_OptionsCleanup {
    @Shadow
    @Final
    private File optionsFile;

    @Inject(method = "load", at = @At("RETURN"))
    private void oneconfigkeybindcleanup$afterLoad(CallbackInfo ci) {
        oneconfigkeybindcleanup$clean("load");
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void oneconfigkeybindcleanup$afterSave(CallbackInfo ci) {
        oneconfigkeybindcleanup$clean("save");
    }

    private void oneconfigkeybindcleanup$clean(String trigger) {
        if (optionsFile == null) return;
        int removed = OptionFileDeduplicator.deduplicate(optionsFile.toPath());
        if (removed > 0) {
            System.out.println("[OneConfig Keybind Cleanup] Cleaned " + removed
                + " duplicate option row(s) after Options." + trigger + "().");
        }
    }
}
