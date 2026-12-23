package com.blaublue1303.bigcreateautocrafter.profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.blaublue1303.bigcreateautocrafter.compat.create.ConnectedCrafterGroup;
import com.blaublue1303.bigcreateautocrafter.compat.create.CreateCompat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/**
 * Looks for the usual reasons why a region does not craft: crafters gone, not turning, arrows that do not lead to one
 * exit, items left over from an earlier delivery, no address. Shown by {@code /bcac check} and after Ctrl + right-click
 * on a registered group.
 */
public final class RegionCheck {
    private static final String KEY = ProfileService.MSG + "check.";

    private RegionCheck() {
    }

    /** @return one line per problem, empty if nothing is wrong; never loads chunks */
    public static List<Component> problems(ServerLevel level, CrafterRegion region) {
        if (!CreateCompat.isGroupLoaded(level, region.controller())) {
            return List.of(Component.translatable(KEY + "not_loaded").withStyle(ChatFormatting.GRAY));
        }
        Optional<ConnectedCrafterGroup> group = CreateCompat.findConnectedGroup(level, region.controller());
        if (group.isEmpty() || !CreateCompat.isGroupComplete(level, region.controller())) {
            return List.of(Component.translatable(KEY + "gone").withStyle(ChatFormatting.RED));
        }
        List<Component> problems = new ArrayList<>();
        if (!CreateCompat.isTurning(level, group.get())) {
            problems.add(Component.translatable(KEY + "no_rotation").withStyle(ChatFormatting.RED));
        }
        if (CreateCompat.exitIndex(level, group.get()) < 0) {
            problems.add(Component.translatable(KEY + "arrows").withStyle(ChatFormatting.RED));
        }
        int filled = CreateCompat.filledCrafters(level, group.get());
        if (filled > 0) {
            problems.add(Component.translatable(KEY + "items", filled, group.get().size()).withStyle(ChatFormatting.YELLOW));
        }
        if (region.address().isEmpty()) {
            problems.add(Component.translatable(KEY + "no_address").withStyle(ChatFormatting.YELLOW));
        }
        return problems;
    }
}
