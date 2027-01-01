package org.polyfrost.oneconfigkeybindcleanup;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class OptionFileDeduplicatorTest {
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("oneconfig-keybind-cleanup-test");
        Path options = dir.resolve("options.txt");
        String source = String.join("\n",
            "music:1.0",
            "key_Play / Pause Key:key.keyboard.unknown",
            "darkMojangStudiosBackground:false",
            "key_Play / Pause Key:key.keyboard.space",
            "key_Toggle key:key.keyboard.f10",
            "key_Toggle key:key.keyboard.f9",
            "sound:0.5",
            ""
        );
        Files.writeString(options, source, StandardCharsets.UTF_8);

        int removed = OptionFileDeduplicator.deduplicate(options);
        String result = Files.readString(options, StandardCharsets.UTF_8);
        if (removed != 2) throw new AssertionError("Expected 2 removed rows, got " + removed);
        if (result.contains("key_Play / Pause Key:key.keyboard.unknown")) throw new AssertionError("Older Play/Pause value remained");
        if (!result.contains("key_Play / Pause Key:key.keyboard.space")) throw new AssertionError("Latest Play/Pause value was lost");
        if (result.contains("key_Toggle key:key.keyboard.f10")) throw new AssertionError("Older Toggle value remained");
        if (!result.contains("key_Toggle key:key.keyboard.f9")) throw new AssertionError("Latest Toggle value was lost");
        if (!result.contains("music:1.0") || !result.contains("sound:0.5")) throw new AssertionError("Unrelated settings changed");
        if (!Files.isRegularFile(dir.resolve("options.txt.before-oneconfig-cleanup.bak"))) throw new AssertionError("Backup was not created");

        if (OptionFileDeduplicator.deduplicate(options) != 0) throw new AssertionError("Second pass should be a no-op");
        System.out.println("PASS: duplicate properties removed, latest values preserved, backup created, second pass idempotent.");
    }
}
