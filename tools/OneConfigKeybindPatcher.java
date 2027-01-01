import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

public final class OneConfigKeybindPatcher {
    private static final String TARGET_SUFFIX =
        "org/polyfrost/oneconfig/api/ui/v1/keybind/internal/MinecraftKeybindBridgeImpl$Companion.class";
    private static final String HELPER_ENTRY =
        "org/polyfrost/oneconfig/api/ui/v1/keybind/internal/NeoForgeKeyMappingCompat.class";
    private static final String HELPER_OWNER =
        "org/polyfrost/oneconfig/api/ui/v1/keybind/internal/NeoForgeKeyMappingCompat";
    private static final String MAPPING =
        "net/minecraft/client/KeyMapping";

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            throw new IllegalArgumentException(
                "Usage: OneConfigKeybindPatcher <input.jar> <output.jar> <helper.class>"
            );
        }
        Path input = Path.of(args[0]);
        Path output = Path.of(args[1]);
        Path helper = Path.of(args[2]);
        if (!Files.isRegularFile(input) || !Files.isRegularFile(helper)) {
            throw new IllegalArgumentException("Input OneConfig JAR or compiled helper class is missing.");
        }

        boolean[] patched = { false };
        try (JarFile source = new JarFile(input.toFile());
             JarOutputStream target = new JarOutputStream(Files.newOutputStream(output))) {
            Enumeration<JarEntry> entries = source.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.equals(HELPER_ENTRY) || isSignature(name)) continue;

                JarEntry copy = new JarEntry(name);
                if (entry.getTime() >= 0) copy.setTime(entry.getTime());
                target.putNextEntry(copy);
                byte[] bytes;
                try (var stream = source.getInputStream(entry)) {
                    bytes = stream.readAllBytes();
                }

                if (name.equals(TARGET_SUFFIX)) {
                    bytes = patchBridge(bytes);
                    patched[0] = true;
                }
                target.write(bytes);
                target.closeEntry();
            }

            if (!patched[0]) {
                throw new IllegalStateException("Could not find OneConfig MinecraftKeybindBridgeImpl$Companion.class or its detached method.");
            }

            target.putNextEntry(new JarEntry(HELPER_ENTRY));
            target.write(Files.readAllBytes(helper));
            target.closeEntry();
        }

        System.out.println("Patched NeoForge KeyMappingLookup detachment in " + output);
        System.out.println("Embedded " + HELPER_ENTRY);
    }

    private static boolean isSignature(String name) {
        String upper = name.toUpperCase(java.util.Locale.ROOT);
        return upper.startsWith("META-INF/")
            && (upper.endsWith(".SF") || upper.endsWith(".RSA") || upper.endsWith(".DSA"));
    }

    private static byte[] patchBridge(byte[] original) {
        ClassReader reader = new ClassReader(original);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] found = { false };

        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                int access,
                String name,
                String descriptor,
                String signature,
                String[] exceptions
            ) {
                if (!name.equals("detached")) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }

                Type[] args = Type.getArgumentTypes(descriptor);
                Type result = Type.getReturnType(descriptor);
                if (args.length != 3
                    || !args[0].equals(Type.getType(String.class))
                    || !args[2].getClassName().equals("kotlin.jvm.functions.Function0")
                    || !result.getClassName().equals(MAPPING.replace('/', '.'))) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }
                if (found[0]) throw new IllegalStateException("Found multiple detached methods.");
                found[0] = true;

                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                method.visitCode();
                boolean isStatic = (access & Opcodes.ACC_STATIC) != 0;
                int nameSlot = isStatic ? 0 : 1;
                int keySlot = isStatic ? 1 : 2;
                int factorySlot = isStatic ? 2 : 3;
                method.visitVarInsn(Opcodes.ALOAD, nameSlot);
                method.visitVarInsn(Opcodes.ALOAD, keySlot);
                method.visitVarInsn(Opcodes.ALOAD, factorySlot);
                method.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    HELPER_OWNER,
                    "detached",
                    "(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                    false
                );
                method.visitTypeInsn(Opcodes.CHECKCAST, MAPPING);
                method.visitInsn(Opcodes.ARETURN);
                method.visitMaxs(3, isStatic ? 3 : 4);
                method.visitEnd();
                return null;
            }
        };

        reader.accept(visitor, 0);
        if (!found[0]) {
            throw new IllegalStateException("The detached(String, InputConstants.Key, Function0): KeyMapping method signature did not match.");
        }
        return writer.toByteArray();
    }
}
