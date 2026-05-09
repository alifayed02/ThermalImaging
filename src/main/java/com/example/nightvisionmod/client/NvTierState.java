package com.example.nightvisionmod.client;

/**
 * Per-thread tier slot bridging the Python heat-tier compute path with
 * the Java per-quad write mixin. Python's {@code block_quad_tint.py}
 * computes a tier (1..10) at the HEAD of {@code tesselateBlock} and
 * stores it here; the Java mixin on Indigo's {@code transform(quad)}
 * reads it per-quad and ORs the alpha bits into the vertex colors,
 * with zero polyglot crossings on the per-quad path.
 *
 * Indigo's chunk-build workers call tesselateBlock on background
 * threads; ThreadLocal gives us per-worker isolation without the
 * ConcurrentHashMap dance the Python side used (GraalPy can't
 * instantiate raw ThreadLocal — but Java can call methods that use
 * one internally just fine).
 */
public final class NvTierState {
    private static final ThreadLocal<Integer> SLOT = new ThreadLocal<>();

    private NvTierState() {}

    public static void set(int tier) {
        SLOT.set(tier);
    }

    public static void clear() {
        SLOT.remove();
    }

    public static Integer get() {
        return SLOT.get();
    }
}
