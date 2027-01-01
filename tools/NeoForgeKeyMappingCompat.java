package org.polyfrost.oneconfig.api.ui.v1.keybind.internal;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Map;

/**
 * NeoForge 1.21.1 replaces KeyMapping.MAP (a Map) with KeyMappingLookup.
 * This keeps OneConfig's Controls-menu mirror while removing it from the
 * global input registry, which is exactly what the original bridge intended.
 */
public final class NeoForgeKeyMappingCompat {
    private NeoForgeKeyMappingCompat() {}

    public static Object detached(String name, Object defaultKey, Object constructor) {
        if (name == null || constructor == null) {
            throw new IllegalArgumentException("OneConfig mirror name/constructor cannot be null.");
        }
        try {
            ClassLoader loader = constructor.getClass().getClassLoader();
            Class<?> mappingType = Class.forName("net.minecraft.client.KeyMapping", true, loader);

            Field allField = mappingType.getDeclaredField("ALL");
            Field mapField = mappingType.getDeclaredField("MAP");
            allField.setAccessible(true);
            mapField.setAccessible(true);

            Object allObject = allField.get(null);
            Object lookup = mapField.get(null);
            if (!(allObject instanceof Map<?, ?>)) {
                throw new IllegalStateException("KeyMapping.ALL is not a Map in this runtime.");
            }
            if (lookup == null) {
                throw new IllegalStateException("KeyMapping.MAP is null in this runtime.");
            }

            @SuppressWarnings("unchecked")
            Map<Object, Object> all = (Map<Object, Object>) allObject;
            Object previouslyRegistered = all.get(name);

            Object mapping = invokeFactory(constructor);
            if (!mappingType.isInstance(mapping)) {
                throw new IllegalStateException("OneConfig mirror factory did not return a KeyMapping.");
            }

            Throwable detachFailure = null;
            try {
                // A same-name vanilla mapping may have been overwritten by the constructor.
                if (all.get(name) == mapping) {
                    if (previouslyRegistered == null) all.remove(name);
                    else all.put(name, previouslyRegistered);
                }
                removeFromNeoForgeLookup(lookup, mappingType, mapping);
            } catch (Throwable failure) {
                detachFailure = failure;
            }

            if (detachFailure != null) {
                throw new IllegalStateException(
                    "Could not detach the OneConfig mirror from NeoForge's key registry. "
                        + "The mirror was not safely registered.",
                    detachFailure
                );
            }
            return mapping;
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause() == null ? exception : exception.getCause();
            throw new IllegalStateException("OneConfig failed to construct its keybind mirror.", cause);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                "OneConfig could not access NeoForge 1.21.1's KeyMapping registries. "
                    + "This patched build requires the NeoForge KeyMappingLookup API.",
                exception
            );
        }
    }

    private static Object invokeFactory(Object factory)
        throws ReflectiveOperationException {
        Method invoke = factory.getClass().getMethod("invoke");
        if (!invoke.canAccess(factory)) invoke.setAccessible(true);
        return invoke.invoke(factory);
    }

    private static void removeFromNeoForgeLookup(Object lookup, Class<?> mappingType, Object mapping)
        throws ReflectiveOperationException {
        try {
            // NeoForge 1.21.1: KeyMappingLookup.remove(KeyMapping)
            Method remove = lookup.getClass().getMethod("remove", mappingType);
            remove.invoke(lookup, mapping);
            return;
        } catch (NoSuchMethodException ignored) {
            // Fallback for older vanilla/Forge Map-backed key registries.
        }

        if (lookup instanceof Map<?, ?> map) {
            for (Object value : map.values()) {
                if (value instanceof Collection<?> collection) {
                    collection.remove(mapping);
                } else if (value == mapping) {
                    map.values().remove(value);
                }
            }
            return;
        }

        throw new NoSuchMethodException(
            lookup.getClass().getName() + " has no public remove(KeyMapping) method"
        );
    }
}
