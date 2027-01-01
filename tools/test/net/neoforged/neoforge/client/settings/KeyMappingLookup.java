package net.neoforged.neoforge.client.settings;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;

public final class KeyMappingLookup {
    private final List<KeyMapping> mappings = new ArrayList<>();
    public void put(KeyMapping mapping) { mappings.add(mapping); }
    public void remove(KeyMapping mapping) { mappings.remove(mapping); }
    public boolean contains(KeyMapping mapping) { return mappings.contains(mapping); }
}
