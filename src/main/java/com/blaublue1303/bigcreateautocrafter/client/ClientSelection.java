package com.blaublue1303.bigcreateautocrafter.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.blaublue1303.bigcreateautocrafter.BigCreateAutoCrafter;
import com.blaublue1303.bigcreateautocrafter.profile.CrafterProfile;
import com.blaublue1303.bigcreateautocrafter.profile.CrafterRegion;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Which crafter setup the JEI "+" in the Stock Keeper uses: Create's standard behaviour, all profiles or one profile with
 * automatic region choice, or one specific region. Remembered per world or server ({@link SelectionStore}).
 */
public final class ClientSelection {
    static final String KEY = BigCreateAutoCrafter.MODID + ".selector.";

    @Nullable
    private static UUID selectedProfile;
    private static int selectedRegion = -1;
    private static boolean selectedAll;

    /** Order number of the last "+" per package address, so that equal setups take turns. */
    private static final Map<String, Long> LAST_USED = new HashMap<>();
    private static long uses;

    private ClientSelection() {
    }

    /**
     * @param profile     null = Create standard (3×3, unchanged behaviour) or, with {@code all}, every profile
     * @param regionIndex -1 = automatic (smallest fitting region)
     * @param all         choose automatically among the regions of all profiles
     */
    public record Option(@Nullable CrafterProfile profile, int regionIndex, boolean all) {
        public static final Option STANDARD = new Option(null, -1, false);
        public static final Option ALL = new Option(null, -1, true);

        public Option(CrafterProfile profile, int regionIndex) {
            this(profile, regionIndex, false);
        }

        public boolean isStandard() {
            return profile == null && !all;
        }

        /** The regions this option may craft on in {@code dimension}. */
        public List<CrafterRegion> regions(ResourceKey<Level> dimension) {
            if (all) {
                return inDimension(dimension).stream().flatMap(p -> p.regions().stream()).toList();
            }
            if (profile == null) {
                return List.of();
            }
            return regionIndex < 0 ? profile.regions() : List.of(profile.regions().get(regionIndex));
        }

        public Component label() {
            if (all) {
                return Component.translatable(KEY + "all");
            }
            if (profile == null) {
                return Component.translatable(KEY + "standard");
            }
            if (regionIndex < 0) {
                return Component.translatable(KEY + "auto", profile.name());
            }
            return Component.translatable(KEY + "region", profile.name(), profile.regions().get(regionIndex).name());
        }
    }

    private static List<CrafterProfile> inDimension(ResourceKey<Level> dimension) {
        return ClientProfileCache.all().stream().filter(p -> p.dimension().equals(dimension)).toList();
    }

    /** Standard, all profiles (if there are several), then per profile of this dimension: Auto and (if it has several regions) each region. */
    public static List<Option> options(ResourceKey<Level> dimension) {
        List<CrafterProfile> profiles = inDimension(dimension);
        List<Option> options = new ArrayList<>();
        options.add(Option.STANDARD);
        if (profiles.size() > 1) {
            options.add(Option.ALL);
        }
        for (CrafterProfile profile : profiles) {
            options.add(new Option(profile, -1));
            if (profile.regions().size() > 1) {
                for (int i = 0; i < profile.regions().size(); i++) {
                    options.add(new Option(profile, i));
                }
            }
        }
        return options;
    }

    /** The selected option, or Standard if the selected profile/region no longer exists in this dimension. */
    public static Option current(ResourceKey<Level> dimension) {
        if (selectedAll) {
            List<CrafterProfile> profiles = inDimension(dimension);
            return switch (profiles.size()) {
                case 0 -> Option.STANDARD;
                case 1 -> new Option(profiles.get(0), -1);
                default -> Option.ALL;
            };
        }
        if (selectedProfile == null) {
            return Option.STANDARD;
        }
        for (CrafterProfile profile : inDimension(dimension)) {
            if (profile.id().equals(selectedProfile)) {
                if (selectedRegion < 0) {
                    return new Option(profile, -1);
                }
                boolean listed = profile.regions().size() > 1 && selectedRegion < profile.regions().size();
                return listed ? new Option(profile, selectedRegion) : Option.STANDARD;
            }
        }
        return Option.STANDARD;
    }

    /** The player's choice; remembered for the next time in this world. */
    public static void select(Option option) {
        selectedAll = option.all();
        selectedProfile = option.profile() == null ? null : option.profile().id();
        selectedRegion = option.regionIndex();
        SelectionStore.save(serialize());
    }

    /** Takes over the choice remembered for the world or server just joined. */
    static void restore() {
        reset();
        String[] parts = SelectionStore.load().split(";");
        if (parts[0].equals("all")) {
            selectedAll = true;
        } else if (parts.length == 2) {
            try {
                UUID profile = UUID.fromString(parts[0]);
                selectedRegion = Integer.parseInt(parts[1]);
                selectedProfile = profile;
            } catch (IllegalArgumentException e) {
                reset();
            }
        }
    }

    static void reset() {
        selectedAll = false;
        selectedProfile = null;
        selectedRegion = -1;
        LAST_USED.clear();
    }

    private static String serialize() {
        if (selectedAll) {
            return "all";
        }
        return selectedProfile == null ? "" : selectedProfile + ";" + selectedRegion;
    }

    // ---- equal setups take turns ----

    public static long lastUsed(CrafterRegion region) {
        return ClientConfig.alternateRegions() ? LAST_USED.getOrDefault(region.address(), 0L) : 0;
    }

    public static void markUsed(CrafterRegion region) {
        LAST_USED.put(region.address(), ++uses);
    }
}
