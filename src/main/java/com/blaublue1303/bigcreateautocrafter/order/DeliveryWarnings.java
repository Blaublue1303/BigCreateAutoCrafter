package com.blaublue1303.bigcreateautocrafter.order;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.blaublue1303.bigcreateautocrafter.BigCreateAutoCrafter;
import com.blaublue1303.bigcreateautocrafter.Config;
import com.blaublue1303.bigcreateautocrafter.compat.create.CreateCompat;
import com.blaublue1303.bigcreateautocrafter.profile.RegionOwners;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Tells the owner of a crafter region (and the server log) when a delivery cannot be put into the crafters as ordered,
 * instead of letting it wait or go wrong silently. At most once a minute per crafter group and kind of problem.
 */
public final class DeliveryWarnings {
    private static final String MSG = "message." + BigCreateAutoCrafter.MODID + ".";

    enum Kind {
        /** A package without recipe waits for the package of the same order that carries it. */
        WAITING_FOR_RECIPE("delivery_waiting", ChatFormatting.YELLOW),
        /** No package with the recipe came in time; Create's own order-less filling was used. */
        GAVE_UP("delivery_gave_up", ChatFormatting.RED),
        /** The controller lists a crafter Create cannot reach; the package waits. */
        GROUP_INCOMPLETE("delivery_incomplete", ChatFormatting.RED),
        /** Crafters still hold items of something else; the package waits. */
        ITEMS_IN_THE_WAY("delivery_items_in_way", ChatFormatting.RED),
        /** The package holds items of several crafts; only a Repackager can sort them. */
        NEEDS_REPACKAGER("delivery_needs_repackager", ChatFormatting.RED);

        private final String key;
        private final ChatFormatting colour;

        Kind(String key, ChatFormatting colour) {
            this.key = key;
            this.colour = colour;
        }
    }

    private record Key(ResourceKey<Level> dimension, BlockPos controller, Kind kind) {
    }

    /** How long the crafters of a group have been blocked by other items, and when that was last seen. */
    private record Blocked(long since, long lastSeen) {
    }

    /** Items of a running craft are in the way for a moment as well: only report what lasts longer. */
    private static final long BLOCKED_WARN_AFTER_TICKS = 20 * 30;
    private static final long BLOCKED_FORGET_TICKS = 20 * 10;
    private static final Map<Key, Blocked> BLOCKED = new ConcurrentHashMap<>();
    private static final Map<Key, Long> LAST = new ConcurrentHashMap<>();

    private DeliveryWarnings() {
    }

    public static void waitingForRecipe(ServerLevel level, BlockPos controller) {
        report(level, controller, Kind.WAITING_FOR_RECIPE);
    }

    public static void gaveUp(ServerLevel level, BlockPos controller) {
        report(level, controller, Kind.GAVE_UP);
    }

    /** {@code pos} is any crafter of the group. */
    public static void groupIncomplete(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            report(serverLevel, CreateCompat.controllerPos(level, pos).orElse(pos), Kind.GROUP_INCOMPLETE);
        }
    }

    public static void needsRepackager(ServerLevel level, BlockPos controller) {
        report(level, controller, Kind.NEEDS_REPACKAGER);
    }

    /** {@code pos} is any crafter of the group. Reported once it has lasted for {@link #BLOCKED_WARN_AFTER_TICKS}. */
    public static void itemsInTheWay(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos controller = CreateCompat.controllerPos(level, pos).orElse(pos).immutable();
        long now = level.getGameTime();
        BLOCKED.values().removeIf(b -> now < b.lastSeen() || now - b.lastSeen() > BLOCKED_FORGET_TICKS);
        Blocked blocked = BLOCKED.compute(new Key(level.dimension(), controller, Kind.ITEMS_IN_THE_WAY),
                (key, before) -> new Blocked(before == null ? now : before.since(), now));
        if (now - blocked.since() >= BLOCKED_WARN_AFTER_TICKS) {
            report(serverLevel, controller, Kind.ITEMS_IN_THE_WAY);
        }
    }

    /** @return whether the warning went out now (false while the same warning is still recent) */
    static boolean report(ServerLevel level, BlockPos controller, Kind kind) {
        long now = level.getGameTime();
        Key key = new Key(level.dimension(), controller.immutable(), kind);
        Long last = LAST.get(key);
        if (last != null && now >= last && now - last < Config.warningIntervalTicks()) {
            return false;
        }
        LAST.put(key, now);
        LAST.values().removeIf(t -> now < t || now - t > Config.warningIntervalTicks() * 10);
        List<RegionOwners.Owned> owners = RegionOwners.of(level, controller);
        String label = owners.isEmpty() ? controller.toShortString() : owners.get(0).label();
        BigCreateAutoCrafter.LOGGER.warn("Crafter group '{}' at {}: {}", label, controller.toShortString(), kind);
        if (!Config.chatWarnings()) {
            return true;
        }
        for (RegionOwners.Owned owned : owners) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(owned.profile().owner());
            if (player != null) {
                player.sendSystemMessage(Component.translatable(MSG + kind.key, owned.label(), Config.splitOrderWaitTicks() / 20).withStyle(kind.colour));
            }
        }
        return true;
    }

    public static void clear() {
        LAST.clear();
        BLOCKED.clear();
    }
}
