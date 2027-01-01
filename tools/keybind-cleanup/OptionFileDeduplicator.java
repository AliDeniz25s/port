package org.polyfrost.oneconfigkeybindcleanup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Removes duplicate key:value rows from options.txt, retaining the final
 * occurrence of each property. This mirrors NeoForge 1.21.1's early-display
 * parser, which requires option IDs to be unique.
 */
public final class OptionFileDeduplicator {
    private static final Logger LOGGER = Logger.getLogger("OneConfigKeybindCleanup");

    private OptionFileDeduplicator() {}

    /**
     * @return the number of older duplicate rows removed
     */
    public static int deduplicate(Path optionsFile) {
        if (optionsFile == null || !Files.isRegularFile(optionsFile)) return 0;

        try {
            byte[] originalBytes = Files.readAllBytes(optionsFile);
            String original = new String(originalBytes, StandardCharsets.UTF_8);
            String newline = original.contains("\r\n") ? "\r\n" : "\n";
            boolean trailingNewline = original.endsWith("\n") || original.endsWith("\r");
            String[] split = original.split("\\r?\\n", -1);
            int lineCount = split.length;
            if (trailingNewline && lineCount > 0) lineCount--;

            Map<String, Integer> lastIndex = new HashMap<>();
            Map<String, Integer> counts = new HashMap<>();
            for (int i = 0; i < lineCount; i++) {
                String key = propertyKey(split[i]);
                if (key == null) continue;
                lastIndex.put(key, i);
                counts.merge(key, 1, Integer::sum);
            }

            Map<String, Integer> duplicates = new HashMap<>();
            int removed = 0;
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                if (entry.getValue() > 1) {
                    duplicates.put(entry.getKey(), entry.getValue());
                    removed += entry.getValue() - 1;
                }
            }
            if (removed == 0) return 0;

            List<String> kept = new ArrayList<>(lineCount);
            for (int i = 0; i < lineCount; i++) {
                String key = propertyKey(split[i]);
                if (key != null && duplicates.containsKey(key) && lastIndex.get(key) != i) {
                    continue;
                }
                kept.add(split[i]);
            }

            Path backup = optionsFile.resolveSibling(optionsFile.getFileName() + ".before-oneconfig-cleanup.bak");
            if (!Files.exists(backup)) {
                Files.copy(optionsFile, backup);
            }

            String cleaned = String.join(newline, kept) + (trailingNewline ? newline : "");
            Path temp = optionsFile.resolveSibling(optionsFile.getFileName() + ".oneconfig-cleanup.tmp");
            Files.writeString(temp, cleaned, StandardCharsets.UTF_8);
            try {
                Files.move(temp, optionsFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, optionsFile, StandardCopyOption.REPLACE_EXISTING);
            }

            LOGGER.info(() -> "Removed " + removed + " duplicate options.txt row(s); kept the last saved value for each property. Backup: " + backup);
            return removed;
        } catch (IOException | RuntimeException exception) {
            LOGGER.log(Level.WARNING, "Could not clean duplicate options.txt rows; leaving the file untouched where possible.", exception);
            return 0;
        }
    }

    private static String propertyKey(String line) {
        int colon = line.indexOf(':');
        if (colon <= 0 || colon != line.lastIndexOf(':')) return null;
        return line.substring(0, colon);
    }
}
