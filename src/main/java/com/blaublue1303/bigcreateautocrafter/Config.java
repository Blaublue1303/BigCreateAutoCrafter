package com.blaublue1303.bigcreateautocrafter;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config (per world, synced to clients): limits for regions and profiles, enforced by {@code ProfileService}. */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue MAX_REGION_WIDTH = BUILDER
            .comment("Maximum width (in crafters) of a single region.")
            .defineInRange("maxRegionWidth", 9, 1, 64);

    public static final ModConfigSpec.IntValue MAX_REGION_HEIGHT = BUILDER
            .comment("Maximum height (in crafters) of a single region.")
            .defineInRange("maxRegionHeight", 9, 1, 64);

    public static final ModConfigSpec.IntValue MAX_REGIONS_PER_PROFILE = BUILDER
            .comment("Maximum number of regions (crafter groups) per profile.")
            .defineInRange("maxRegionsPerProfile", 8, 1, 64);

    public static final ModConfigSpec.IntValue MAX_PROFILES_PER_PLAYER = BUILDER
            .comment("Maximum number of profiles a single player may own.")
            .defineInRange("maxProfilesPerPlayer", 16, 1, 256);

    public static final ModConfigSpec.IntValue SPLIT_ORDER_WAIT_SECONDS = BUILDER
            .comment("How long (seconds) a package without recipe waits in the packager of a registered region for the package",
                    "of the same order that carries the recipe (orders whose ingredients come from several packagers).",
                    "While it waits, that packager unpacks nothing else. 0 = do not wait (Create's behaviour: items are filled in",
                    "one after another, which can put them into the wrong crafters).")
            .defineInRange("splitOrderWaitSeconds", 300, 0, 3600);

    static final ModConfigSpec SPEC = BUILDER.build();

    /** {@link #SPLIT_ORDER_WAIT_SECONDS} in ticks; the default when the config is not loaded (yet). */
    public static long splitOrderWaitTicks() {
        int seconds = SPEC.isLoaded() ? SPLIT_ORDER_WAIT_SECONDS.get() : SPLIT_ORDER_WAIT_SECONDS.getDefault();
        return seconds * 20L;
    }

    /** Largest pattern (slot count) the server accepts from a client: the biggest region the config allows. */
    public static int maxPatternSlots() {
        if (!SPEC.isLoaded()) {
            return MAX_REGION_WIDTH.getDefault() * MAX_REGION_HEIGHT.getDefault();
        }
        return MAX_REGION_WIDTH.get() * MAX_REGION_HEIGHT.get();
    }

    private Config() {
    }
}
