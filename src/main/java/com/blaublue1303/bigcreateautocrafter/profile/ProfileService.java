package com.blaublue1303.bigcreateautocrafter.profile;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.blaublue1303.bigcreateautocrafter.BigCreateAutoCrafter;
import com.blaublue1303.bigcreateautocrafter.Config;
import com.blaublue1303.bigcreateautocrafter.compat.create.ConnectedCrafterGroup;
import com.blaublue1303.bigcreateautocrafter.compat.create.CreateCompat;
import com.blaublue1303.bigcreateautocrafter.net.EditProfilePayload;
import com.mojang.serialization.DataResult;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server-side profile editing: Ctrl + right-click on a crafter group, and the {@code /bcac} commands.
 *
 * <p>Ctrl + right-click: if the group is new, it is added as a region to the player's active profile (the one created
 * or edited last, same dimension); without an active profile a new profile is created. Ctrl + Shift + right-click
 * removes the group from its profile, or starts a new profile if the group is not registered yet.
 */
public final class ProfileService {
    static final String MSG = "message." + BigCreateAutoCrafter.MODID + ".";
    /** How long a profile click cancels the vanilla use of the clicked block (the use packet follows right after). */
    private static final int SUPPRESS_USE_TICKS = 20;

    private record SuppressedUse(BlockPos pos, long untilGameTime) {
    }

    /** Pending cancellation of Create's normal crafter interaction for the block a player just profile-clicked. */
    private static final Map<UUID, SuppressedUse> SUPPRESSED_USE = new ConcurrentHashMap<>();
    /** Profile each player edits with Ctrl + right-click. */
    private static final Map<UUID, UUID> ACTIVE_PROFILE = new ConcurrentHashMap<>();

    private ProfileService() {
    }

    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        SUPPRESSED_USE.remove(event.getEntity().getUUID());
        ACTIVE_PROFILE.remove(event.getEntity().getUUID());
    }

    /**
     * Server side: the client sends the profile click before the vanilla use packet for the same click, so that use
     * (Create inserting/taking items) is cancelled here.
     */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        SuppressedUse suppressed = player.level().isClientSide() ? null : SUPPRESSED_USE.get(player.getUUID());
        if (suppressed == null) {
            return;
        }
        boolean current = player.level().getGameTime() <= suppressed.untilGameTime();
        if (current && suppressed.pos().equals(event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
        if (!current || suppressed.pos().equals(event.getPos())) {
            SUPPRESSED_USE.remove(player.getUUID());
        }
    }

    public static void handleCrafterClick(ServerPlayer player, BlockPos pos, boolean secondary) {
        ServerLevel level = player.serverLevel();
        SUPPRESSED_USE.put(player.getUUID(), new SuppressedUse(pos.immutable(), level.getGameTime() + SUPPRESS_USE_TICKS));
        if (!level.isLoaded(pos) || !player.canInteractWithBlock(pos, 1.0)) {
            return;
        }
        Optional<ConnectedCrafterGroup> group = CreateCompat.findConnectedGroup(level, pos);
        if (group.isEmpty()) {
            tell(player, Component.translatable(MSG + "not_a_group").withStyle(ChatFormatting.RED));
            return;
        }
        BlockPos controller = group.get().controller();
        List<CrafterProfile> own = ProfileManager.get(player.server).byOwner(player.getUUID());

        for (CrafterProfile profile : own) {
            // a region counts as this group if its stored controller is any member (the controller may have moved)
            int index = profile.dimension().equals(level.dimension()) ? indexOfRegionIn(profile, group.get()) : -1;
            if (index < 0) {
                continue;
            }
            if (secondary) {
                tell(player, removeRegion(player, profile, index).message());
            } else {
                ACTIVE_PROFILE.put(player.getUUID(), profile.id());
                boolean updated = refresh(player, profile.id()) > 0;
                CrafterProfile current = ProfileManager.get(player.server).byId(profile.id()).orElse(profile);
                int now = Math.min(index, current.regions().size() - 1);
                tell(player, Component.translatable(MSG + (updated ? "region_updated" : "region_exists"), current.regions().get(now).name(), current.name())
                        .withStyle(updated ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
                RegionCheck.problems(level, current.regions().get(now)).forEach(problem -> tell(player, problem));
            }
            return;
        }

        DataResult<List<String>> scanned = RegionScanner.layoutOf(group.get(), Config.MAX_REGION_WIDTH.get(), Config.MAX_REGION_HEIGHT.get());
        if (scanned.error().isPresent()) {
            tell(player, Component.translatable(MSG + "region_invalid", scanned.error().get().message()).withStyle(ChatFormatting.RED));
            return;
        }
        List<String> layout = scanned.getOrThrow();
        // the address of a Frogport on the packager in front of the crafters, if there is one
        String address = CreateCompat.deliveryAddress(level, group.get())
                .filter(a -> a.length() <= CrafterRegion.MAX_ADDRESS_LENGTH).orElse("");
        CrafterRegion region = new CrafterRegion(CrafterRegion.sizeLabel(layout), controller, group.get().facing(), layout, address, CreateCompat.exitIndex(level, group.get()));

        Optional<CrafterProfile> active = secondary ? Optional.empty() : activeProfile(player);
        if (active.isPresent()) {
            CrafterProfile profile = active.get();
            if (profile.regions().size() >= Config.MAX_REGIONS_PER_PROFILE.get()) {
                tell(player, Component.translatable(MSG + "limit_regions", Config.MAX_REGIONS_PER_PROFILE.get()).withStyle(ChatFormatting.RED));
                return;
            }
            save(player, profile.withRegionAdded(region));
            tell(player, Component.translatable(MSG + "region_added", region.name(), profile.name()).withStyle(ChatFormatting.GREEN));
        } else {
            if (own.size() >= Config.MAX_PROFILES_PER_PLAYER.get()) {
                tell(player, Component.translatable(MSG + "limit_profiles", Config.MAX_PROFILES_PER_PLAYER.get()).withStyle(ChatFormatting.RED));
                return;
            }
            CrafterProfile profile = new CrafterProfile(UUID.randomUUID(), nextProfileName(player, own), level.dimension(), player.getUUID(), List.of(region));
            save(player, profile);
            select(player, profile);
            tell(player, Component.translatable(MSG + "profile_created", profile.name(), region.name()).withStyle(ChatFormatting.GREEN));
        }
        if (address.isEmpty()) {
            tell(player, Component.translatable(MSG + "address_hint").withStyle(ChatFormatting.GRAY));
        } else {
            tell(player, Component.translatable(MSG + "address_detected", address).withStyle(ChatFormatting.GRAY));
        }
    }

    private static int indexOfRegionIn(CrafterProfile profile, ConnectedCrafterGroup group) {
        for (int i = 0; i < profile.regions().size(); i++) {
            if (group.members().contains(profile.regions().get(i).controller())) {
                return i;
            }
        }
        return -1;
    }

    // ---- keeping the stored regions equal to the real crafters ----

    /** Every 5 seconds the owner's regions are compared with the real crafters (only where the chunks are loaded). */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % Config.regionCheckTicks() == 0) {
            if (refresh(player, null) > 0) {
                player.displayClientMessage(Component.translatable(MSG + "regions_updated").withStyle(ChatFormatting.GREEN), true);
            }
        }
    }

    /**
     * Rescans the regions of the profiles the player can use (or of one profile) and saves the corrected ones.
     *
     * @return number of regions that changed
     */
    public static int refresh(ServerPlayer player, UUID onlyProfile) {
        ProfileManager manager = ProfileManager.get(player.server);
        int changed = 0;
        for (CrafterProfile profile : manager.visibleTo(player.getUUID())) {
            boolean ownerChecks = !profile.owner().equals(player.getUUID()) && player.server.getPlayerList().getPlayer(profile.owner()) != null;
            if (ownerChecks) {
                continue; // a shared profile is looked after by its owner, by the others only while the owner is offline
            }
            ServerLevel level = player.server.getLevel(profile.dimension());
            if (level == null || onlyProfile != null && !onlyProfile.equals(profile.id())) {
                continue;
            }
            CrafterProfile current = profile;
            for (int i = 0; i < current.regions().size(); i++) {
                RegionRefresh.Result result = RegionRefresh.check(level, current.regions().get(i));
                if (result.state() == RegionRefresh.State.UPDATED) {
                    BigCreateAutoCrafter.LOGGER.info("Region '{}' of profile '{}' changed in the world, stored shape updated: {} -> {}",
                            current.regions().get(i).name(), current.name(), current.regions().get(i).layout(), result.region().layout());
                    current = current.withRegionReplaced(i, result.region());
                    changed++;
                }
            }
            if (current != profile) {
                save(player, current);
            }
        }
        return changed;
    }

    // ---- edits, shared by the profile menu (EditProfilePayload) and the /bcac commands ----

    public static void handleEdit(ServerPlayer player, EditProfilePayload edit) {
        Optional<CrafterProfile> profile = ProfileManager.get(player.server).byId(edit.profileId())
                .filter(p -> p.owner().equals(player.getUUID()));
        if (profile.isEmpty()) {
            return;
        }
        Feedback feedback = switch (edit.action()) {
            case RENAME -> rename(player, profile.get(), edit.text());
            case DELETE -> deleteProfile(player, profile.get());
            case SET_ADDRESS -> setAddress(player, profile.get(), edit.regionIndex(), edit.text());
            case REMOVE_REGION -> removeRegion(player, profile.get(), edit.regionIndex());
            case RENAME_REGION -> renameRegion(player, profile.get(), edit.regionIndex(), edit.text());
            case SET_SHARED -> setShared(player, profile.get(), Boolean.parseBoolean(edit.text()));
        };
        player.displayClientMessage(feedback.message(), true);
    }

    public static Feedback rename(ServerPlayer player, CrafterProfile profile, String name) {
        CrafterProfile renamed = profile.withName(name.trim());
        if (CrafterProfile.validate(renamed).error().isPresent()) {
            return Feedback.fail(Component.translatable(MSG + "bad_name", CrafterProfile.MAX_NAME_LENGTH));
        }
        save(player, renamed);
        return Feedback.ok(Component.translatable(MSG + "renamed", renamed.name()));
    }

    public static Feedback setAddress(ServerPlayer player, CrafterProfile profile, int regionIndex, String address) {
        if (regionIndex < 0 || regionIndex >= profile.regions().size()) {
            return Feedback.fail(Component.translatable(MSG + "no_such_region", regionIndex + 1));
        }
        CrafterRegion region = profile.regions().get(regionIndex).withAddress(address.trim());
        if (CrafterRegion.validate(region).error().isPresent()) {
            return Feedback.fail(Component.translatable(MSG + "bad_address", CrafterRegion.MAX_ADDRESS_LENGTH));
        }
        save(player, profile.withRegionReplaced(regionIndex, region));
        return Feedback.ok(Component.translatable(MSG + "address_set", region.name(), region.displayAddress()));
    }

    /** A blank name goes back to the automatic size label. */
    public static Feedback renameRegion(ServerPlayer player, CrafterProfile profile, int regionIndex, String name) {
        if (regionIndex < 0 || regionIndex >= profile.regions().size()) {
            return Feedback.fail(Component.translatable(MSG + "no_such_region", regionIndex + 1));
        }
        CrafterRegion region = profile.regions().get(regionIndex).withName(name);
        if (CrafterRegion.validate(region).error().isPresent()) {
            return Feedback.fail(Component.translatable(MSG + "bad_name", CrafterRegion.MAX_NAME_LENGTH));
        }
        save(player, profile.withRegionReplaced(regionIndex, region));
        return Feedback.ok(Component.translatable(MSG + "region_renamed", region.name()));
    }

    /** Lets every player on the server craft on the profile's regions, or only the owner again. */
    public static Feedback setShared(ServerPlayer player, CrafterProfile profile, boolean shared) {
        if (shared && !Config.allowSharing()) {
            return Feedback.fail(Component.translatable(MSG + "sharing_disabled"));
        }
        save(player, profile.withShared(shared));
        return Feedback.ok(Component.translatable(MSG + (shared ? "shared" : "unshared"), profile.name()));
    }

    /** Removes a region; removing the last region deletes the profile. */
    public static Feedback removeRegion(ServerPlayer player, CrafterProfile profile, int index) {
        if (index < 0 || index >= profile.regions().size()) {
            return Feedback.fail(Component.translatable(MSG + "no_such_region", index + 1));
        }
        if (profile.regions().size() == 1) {
            return deleteProfile(player, profile);
        }
        save(player, profile.withRegionRemoved(index));
        return Feedback.ok(Component.translatable(MSG + "region_removed", profile.regions().get(index).name(), profile.name()));
    }

    public static Feedback deleteProfile(ServerPlayer player, CrafterProfile profile) {
        delete(player, profile);
        return Feedback.ok(Component.translatable(MSG + "profile_removed", profile.name()));
    }

    private static Optional<CrafterProfile> activeProfile(ServerPlayer player) {
        UUID id = ACTIVE_PROFILE.get(player.getUUID());
        return Optional.ofNullable(id).flatMap(ProfileManager.get(player.server)::byId)
                .filter(p -> p.owner().equals(player.getUUID()) && p.dimension().equals(player.level().dimension()));
    }

    /** "Anlage n" for German clients, "Setup n" otherwise (the name is stored, so it is chosen once by the creator's language). */
    private static String nextProfileName(ServerPlayer player, List<CrafterProfile> own) {
        String prefix = player.clientInformation().language().startsWith("de") ? "Anlage " : "Setup ";
        for (int n = 1; ; n++) {
            String candidate = prefix + n;
            if (own.stream().noneMatch(p -> p.name().equals(candidate))) {
                return candidate;
            }
        }
    }

    // ---- shared with the /bcac commands (indices are 1-based, as shown by /bcac list) ----

    public static Optional<CrafterProfile> profileByIndex(ServerPlayer player, int index) {
        List<CrafterProfile> own = ProfileManager.get(player.server).byOwner(player.getUUID());
        return index >= 1 && index <= own.size() ? Optional.of(own.get(index - 1)) : Optional.empty();
    }

    public static void select(ServerPlayer player, CrafterProfile profile) {
        ACTIVE_PROFILE.put(player.getUUID(), profile.id());
    }

    /** Stores the profile (new or changed) and syncs everyone who can see it. */
    public static void save(ServerPlayer player, CrafterProfile profile) {
        ProfileManager manager = ProfileManager.get(player.server);
        boolean wasShared = manager.byId(profile.id()).map(CrafterProfile::shared).orElse(false);
        manager.put(profile);
        ProfileSync.syncChange(player.server, profile.owner(), wasShared || profile.shared());
    }

    public static void delete(ServerPlayer player, CrafterProfile profile) {
        ProfileManager.get(player.server).remove(profile.id());
        ACTIVE_PROFILE.remove(player.getUUID(), profile.id());
        ProfileSync.syncChange(player.server, profile.owner(), profile.shared());
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, false);
    }
}
