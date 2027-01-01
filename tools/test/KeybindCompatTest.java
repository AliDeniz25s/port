import net.minecraft.client.KeyMapping;
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.NeoForgeKeyMappingCompat;

public final class KeybindCompatTest {
    public static final class Factory {
        private final String name;
        public Factory(String name) { this.name = name; }
        public Object invoke() { return new KeyMapping(name); }
    }

    public static void main(String[] args) {
        KeyMapping vanilla = new KeyMapping("key_Play / Pause Key");
        KeyMapping other = new KeyMapping("key_other");
        Object mirrorObject = NeoForgeKeyMappingCompat.detached(
            "key_Play / Pause Key", new Object(), new Factory("key_Play / Pause Key")
        );
        if (!(mirrorObject instanceof KeyMapping mirror)) throw new AssertionError("mirror missing");
        if (KeyMapping.byName("key_Play / Pause Key") != vanilla) {
            throw new AssertionError("detachment did not restore the prior vanilla mapping");
        }
        if (KeyMapping.isInLookup(mirror)) throw new AssertionError("mirror remained in NeoForge input lookup");
        if (!KeyMapping.isInLookup(vanilla)) throw new AssertionError("vanilla mapping was removed");
        if (!KeyMapping.isInLookup(other)) throw new AssertionError("unrelated mapping was removed");

        Object second = NeoForgeKeyMappingCompat.detached(
            "key_new_oneconfig_bind", new Object(), new Factory("key_new_oneconfig_bind")
        );
        if (!(second instanceof KeyMapping newMirror)) throw new AssertionError("new mirror missing");
        if (KeyMapping.byName("key_new_oneconfig_bind") != null) {
            throw new AssertionError("detached mirror remained in KeyMapping.ALL");
        }
        if (KeyMapping.isInLookup(newMirror)) throw new AssertionError("new mirror remained in NeoForge lookup");
        System.out.println("PASS: prior names restored; only OneConfig mirror mappings detached.");
    }
}
