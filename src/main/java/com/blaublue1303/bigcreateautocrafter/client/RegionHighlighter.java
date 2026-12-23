package com.blaublue1303.bigcreateautocrafter.client;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import com.blaublue1303.bigcreateautocrafter.BigCreateAutoCrafter;
import com.blaublue1303.bigcreateautocrafter.compat.create.ConnectedCrafterGroup;
import com.blaublue1303.bigcreateautocrafter.compat.create.CreateCompat;
import com.blaublue1303.bigcreateautocrafter.profile.CrafterProfile;
import com.blaublue1303.bigcreateautocrafter.profile.CrafterRegion;
import com.simibubi.create.AllSpecialTextures;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Outlines crafter groups in the world with Create's own outlines: the group you look at while holding the profile key,
 * and the regions picked with a right-click in the profile menu.
 */
public final class RegionHighlighter {
    private static final String KEY = BigCreateAutoCrafter.MODID + ".highlight.";
    /** Green: one of your regions. Blue: shared by another player. Yellow: not registered. */
    private static final int OWN = 0x68C586;
    private static final int SHARED = 0x5391E1;
    private static final int UNREGISTERED = 0xDDC166;
    private static final int SHOW_TICKS = 20 * 15;

    private static List<CrafterRegion> shown = List.of();
    private static int shownTicks;
    /** Number of crafters outlined under the crosshair in the last tick (client smoke test). */
    private static int lookedAt;

    private RegionHighlighter() {
    }

    /** Outlines {@code regions} for some seconds, also through the menu being closed. */
    public static void show(List<CrafterRegion> regions) {
        shown = List.copyOf(regions);
        shownTicks = SHOW_TICKS;
    }

    static void clear() {
        shown = List.of();
        shownTicks = 0;
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        lookedAt = 0;
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (shownTicks > 0) {
            shownTicks--;
            for (CrafterRegion region : shown) {
                List<BlockPos> members = CreateCompat.findConnectedGroup(mc.level, region.controller())
                        .map(ConnectedCrafterGroup::members).orElse(List.of(region.controller()));
                outline(List.of("bcac_shown", region.controller()), members, OWN);
            }
        }
        if (ClientConfig.highlightRegions() && CrafterClickHandler.isModifierHeld()) {
            lookAt(mc.level, mc.hitResult);
        }
    }

    /** Outlines the group under the crosshair and names it above the hotbar. */
    public static void lookAt(ClientLevel level, @Nullable HitResult hit) {
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK
                || !CreateCompat.isMechanicalCrafter(level.getBlockState(block.getBlockPos()))) {
            return;
        }
        Optional<ConnectedCrafterGroup> found = CreateCompat.findConnectedGroup(level, block.getBlockPos());
        if (found.isEmpty()) {
            return;
        }
        ConnectedCrafterGroup group = found.get();
        lookedAt = group.size();
        Minecraft mc = Minecraft.getInstance();
        for (CrafterProfile profile : ClientProfileCache.all()) {
            if (!profile.dimension().equals(level.dimension())) {
                continue;
            }
            for (CrafterRegion region : profile.regions()) {
                if (group.members().contains(region.controller())) {
                    boolean own = profile.owner().equals(mc.player.getUUID());
                    outline("bcac_look", group.members(), own ? OWN : SHARED);
                    Component text = region.address().isEmpty()
                            ? Component.translatable(KEY + "region_no_address", profile.name(), region.name())
                            : Component.translatable(KEY + "region", profile.name(), region.name(), region.address());
                    mc.player.displayClientMessage(text.copy().withStyle(own ? ChatFormatting.GREEN : ChatFormatting.BLUE), true);
                    return;
                }
            }
        }
        outline("bcac_look", group.members(), UNREGISTERED);
        mc.player.displayClientMessage(Component.translatable(KEY + "unregistered", group.size()).withStyle(ChatFormatting.YELLOW), true);
    }

    private static void outline(Object slot, List<BlockPos> members, int color) {
        Outliner.getInstance().showCluster(slot, members)
                .colored(color)
                .withFaceTexture(AllSpecialTextures.THIN_CHECKERED)
                .disableCull()
                .lineWidth(1 / 16f);
    }

    /** Crafters outlined under the crosshair (client smoke test). */
    public static int lookedAtForTest() {
        return lookedAt;
    }
}
