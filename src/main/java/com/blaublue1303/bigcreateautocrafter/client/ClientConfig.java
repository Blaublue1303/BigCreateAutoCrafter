package com.blaublue1303.bigcreateautocrafter.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config ({@code config/bigcreateautocrafter-client.toml}, also in the mod list's config screen). */
public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue TAG_OFFSET_Y = BUILDER
            .comment("Moves the profile tag on the Stock Keeper window down by this many GUI pixels",
                    "(0 = next to the search row). Useful when another mod draws something at the same place.")
            .defineInRange("tagOffsetY", 0, 0, 400);

    static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {
    }

    static int tagOffsetY() {
        return SPEC.isLoaded() ? TAG_OFFSET_Y.get() : 0;
    }
}
