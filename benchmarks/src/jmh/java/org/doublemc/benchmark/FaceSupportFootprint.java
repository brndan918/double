package org.doublemc.benchmark;

import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMaps;
import java.util.Optional;
import org.openjdk.jol.info.ClassLayout;
import org.openjdk.jol.info.GraphLayout;

public final class FaceSupportFootprint {
    private FaceSupportFootprint() {
    }

    public static void main(final String[] args) {
        FaceSupportLookupBenchmark.BooleanArrayCache arrayCache =
            new FaceSupportLookupBenchmark.BooleanArrayCache(new boolean[18]);
        FaceSupportLookupBenchmark.PackedLongCache packedCache =
            new FaceSupportLookupBenchmark.PackedLongCache(0L);

        print("boolean[] cache object", arrayCache);
        print("packed long cache object", packedCache);

        Object key = new Object();
        Reference2ObjectArrayMap<Object, Optional<Object>> retainedMap = new Reference2ObjectArrayMap<>();
        retainedMap.put(key, Optional.of(key));
        retainedMap.remove(key);
        Reference2ObjectMap<Object, Optional<Object>> sharedEmptyMap =
            Reference2ObjectMaps.emptyMap();
        print("retained empty component patch", retainedMap);
        print("shared empty component patch", sharedEmptyMap);
    }

    private static void print(final String label, final Object instance) {
        System.out.println(label);
        System.out.println(ClassLayout.parseInstance(instance).toPrintable());
        System.out.println("deep bytes = " + GraphLayout.parseInstance(instance).totalSize());
    }
}
