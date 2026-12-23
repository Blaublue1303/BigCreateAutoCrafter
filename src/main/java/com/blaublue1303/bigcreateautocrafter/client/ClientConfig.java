package com.blaublue1303.bigcreateautocrafter.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config ({@code config/bigcreateautocrafter-client.toml}, also in the mod list's config screen). */
public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue TAG_OFFSET_Y = BUILDER
            .comment("Moves the profile tag on the Stock Keeper window down by this many GUI pixels",
                    "(0 = next to the search row). Useful when another mod draws something at the same place.")
            .defineInRange("tagOffsetY", 0, 0, 400);

    public static final ModConfigSpec.BooleanValue SCROLL_TO_SWITCH = BUILDER
            .comment("Switch the selected profile or region by scrolling the mouse wheel over the profile tag.")
            .define("scrollToSwitch", true);

    public static final ModConfigSpec.BooleanValue HIGHLIGHT_REGIONS = BUILDER
            .comment("While the profile key (default Left Ctrl) is held, outline the crafter group you look at and show its",
                    "profile, region and address.")
            .define("highlightRegions", true);

    public static final ModConfigSpec.BooleanValue ALTERNATE_REGIONS = BUILDER
            .comment("With an automatic choice, equally big regions that have a package address take turns, order by order.",
                    "false = always the first one.")
            .define("alternateRegions", true);

    static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {
    }

    static boolean scrollToSwitch() {
        return !SPEC.isLoaded() || SCROLL_TO_SWITCH.get();
    }

    static boolean highlightRegions() {
        return !SPEC.isLoaded() || HIGHLIGHT_REGIONS.get();
    }

    static boolean alternateRegions() {
        return !SPEC.isLoaded() || ALTERNATE_REGIONS.get();
    }

    static int tagOffsetY() {
        return SPEC.isLoaded() ? TAG_OFFSET_Y.get() : 0;
    }
}
