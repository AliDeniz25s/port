package net.minecraft.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.neoforge.client.settings.KeyMappingLookup;

public final class KeyMapping {
    private static final Map<String, KeyMapping> ALL = new ConcurrentHashMap<>();
    private static final KeyMappingLookup MAP = new KeyMappingLookup();
    private final String name;

    public KeyMapping(String name) {
        this.name = name;
        ALL.put(name, this);
        MAP.put(this);
    }

    public String name() { return name; }
    public static KeyMapping byName(String name) { return ALL.get(name); }
    public static boolean isInLookup(KeyMapping mapping) { return MAP.contains(mapping); }
}
