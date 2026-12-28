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

    public static final ModConfigSpec.IntValue MAX_CRAFTS_WITHOUT_REPACKAGER = BUILDER
            .comment("An order for several crafts on a registered region is packed craft by craft when all its items come from one",
                    "packager, so it needs no Repackager. This is the largest number of crafts per order that is packed this way",
                    "(at least one package per craft). Bigger orders are sent like Create does and need a Repackager. 0 = never.")
            .defineInRange("maxCraftsWithoutRepackager", 64, 0, 1024);

    public static final ModConfigSpec.IntValue REGION_CHECK_SECONDS = BUILDER
            .comment("How often (seconds) a player's stored regions are compared with the real crafters.",
                    "Higher values save a little server time on servers with many players and regions.")
            .defineInRange("regionCheckSeconds", 5, 1, 120);

    public static final ModConfigSpec.IntValue WARNING_INTERVAL_SECONDS = BUILDER
            .comment("Minimum time (seconds) between two chat warnings about the same crafter group and problem.")
            .defineInRange("warningIntervalSeconds", 60, 5, 3600);

    public static final ModConfigSpec.BooleanValue CHAT_WARNINGS = BUILDER
            .comment("Tell the owner of a crafter group in chat when a delivery waits or cannot be used.",
                    "The server log always gets the warning.")
            .define("chatWarnings", true);

    public static final ModConfigSpec.BooleanValue ALLOW_SHARING = BUILDER
            .comment("Players may share a profile, so that everyone on the server can craft on its regions.",
                    "Only the owner can change a shared profile. false = everyone only sees their own profiles.")
            .define("allowSharing", true);

    static final ModConfigSpec SPEC = BUILDER.build();

    /** {@link #SPLIT_ORDER_WAIT_SECONDS} in ticks; the default when the config is not loaded (yet). */
    public static long splitOrderWaitTicks() {
        int seconds = SPEC.isLoaded() ? SPLIT_ORDER_WAIT_SECONDS.get() : SPLIT_ORDER_WAIT_SECONDS.getDefault();
        return seconds * 20L;
    }

    public static int maxCraftsWithoutRepackager() {
        return SPEC.isLoaded() ? MAX_CRAFTS_WITHOUT_REPACKAGER.get() : MAX_CRAFTS_WITHOUT_REPACKAGER.getDefault();
    }

    /** Largest pattern (slot count) the server accepts from a client: the biggest region the config allows. */
    public static int maxPatternSlots() {
        if (!SPEC.isLoaded()) {
            return MAX_REGION_WIDTH.getDefault() * MAX_REGION_HEIGHT.getDefault();
        }
        return MAX_REGION_WIDTH.get() * MAX_REGION_HEIGHT.get();
    }

    public static int regionCheckTicks() {
        return 20 * (SPEC.isLoaded() ? REGION_CHECK_SECONDS.get() : REGION_CHECK_SECONDS.getDefault());
    }

    public static long warningIntervalTicks() {
        return 20L * (SPEC.isLoaded() ? WARNING_INTERVAL_SECONDS.get() : WARNING_INTERVAL_SECONDS.getDefault());
    }

    public static boolean chatWarnings() {
        return SPEC.isLoaded() ? CHAT_WARNINGS.get() : CHAT_WARNINGS.getDefault();
    }

    public static boolean allowSharing() {
        return SPEC.isLoaded() ? ALLOW_SHARING.get() : ALLOW_SHARING.getDefault();
    }

    private Config() {
    }
}
