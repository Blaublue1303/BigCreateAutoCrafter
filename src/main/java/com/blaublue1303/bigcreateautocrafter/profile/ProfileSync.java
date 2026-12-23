package com.blaublue1303.bigcreateautocrafter.profile;

import java.util.UUID;

import com.blaublue1303.bigcreateautocrafter.net.SyncProfilesPayload;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends players the profiles they can use: their own and shared ones (on login and after every change). */
public final class ProfileSync {
    private ProfileSync() {
    }

    public static void syncTo(ServerPlayer player) {
        if (player instanceof FakePlayer || !player.connection.hasChannel(SyncProfilesPayload.TYPE)) {
            return; // fake players (e.g. Create deployers) and clients without this mod
        }
        var profiles = ProfileManager.get(player.server).visibleTo(player.getUUID());
        PacketDistributor.sendToPlayer(player, new SyncProfilesPayload(profiles));
    }

    /** After a change of {@code owner}'s profile: to everyone if it is or was shared, otherwise only to the owner. */
    public static void syncChange(MinecraftServer server, UUID owner, boolean everyone) {
        if (everyone) {
            server.getPlayerList().getPlayers().forEach(ProfileSync::syncTo);
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        if (player != null) {
            syncTo(player);
        }
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncTo(player);
        }
    }
}
