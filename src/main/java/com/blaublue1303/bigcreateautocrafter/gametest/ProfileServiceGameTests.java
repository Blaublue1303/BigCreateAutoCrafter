package com.blaublue1303.bigcreateautocrafter.gametest;

import java.util.List;
import java.util.UUID;

import com.blaublue1303.bigcreateautocrafter.BigCreateAutoCrafter;
import com.blaublue1303.bigcreateautocrafter.compat.create.ConnectedCrafterGroup;
import com.blaublue1303.bigcreateautocrafter.net.EditProfilePayload;
import com.blaublue1303.bigcreateautocrafter.profile.CrafterProfile;
import com.blaublue1303.bigcreateautocrafter.profile.CrafterRegion;
import com.blaublue1303.bigcreateautocrafter.profile.ProfileManager;
import com.blaublue1303.bigcreateautocrafter.profile.ProfileService;
import com.blaublue1303.bigcreateautocrafter.profile.RegionCheck;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.kinetics.crafter.CrafterHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Ctrl + right-click flow on the server, with a mock player and real crafter groups. */
@GameTestHolder(BigCreateAutoCrafter.MODID)
@PrefixGameTestTemplate(false)
public class ProfileServiceGameTests {
    @GameTest(template = TestCrafters.ARENA)
    public static void ctrlClickCreatesAndEditsProfiles(GameTestHelper helper) {
        ConnectedCrafterGroup big = TestCrafters.build(helper, Direction.NORTH, TestCrafters.positionsXY(ProfileCodecGameTests.LAYOUT_21, 3));
        ConnectedCrafterGroup small = TestCrafters.build(helper, Direction.NORTH, TestCrafters.positionsXY(ProfileCodecGameTests.LAYOUT_3X3, 5));
        // A FakePlayer is a real ServerPlayer without network connection or login events.
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "bcac-test"));
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 3, 1))));
        ProfileManager manager = ProfileManager.get(player.server);
        try {
            ProfileService.handleCrafterClick(player, big.members().get(4), false);
            List<CrafterProfile> own = manager.byOwner(player.getUUID());
            helper.assertTrue(own.size() == 1 && own.get(0).name().equals("Setup 1") && own.get(0).regions().size() == 1,
                    "First click must create profile 'Setup 1' (fake players use en_us): " + own);
            helper.assertTrue(own.get(0).regions().get(0).crafterCount() == 21 && own.get(0).regions().get(0).name().equals("5×5 (21)"),
                    "Region must be the 21-crafter group: " + own.get(0).regions());

            ProfileService.handleCrafterClick(player, small.members().get(0), false);
            own = manager.byOwner(player.getUUID());
            helper.assertTrue(own.size() == 1 && own.get(0).regions().size() == 2 && own.get(0).regions().get(1).crafterCount() == 9,
                    "Second group must be added to the active profile: " + own);

            ProfileService.handleCrafterClick(player, big.controller(), false);
            helper.assertTrue(manager.byOwner(player.getUUID()).get(0).regions().size() == 2, "Clicking a known group must not add it again");

            ProfileService.handleCrafterClick(player, small.controller(), true);
            own = manager.byOwner(player.getUUID());
            helper.assertTrue(own.size() == 1 && own.get(0).regions().size() == 1, "Shift click must remove the 3×3 region: " + own);

            ProfileService.handleCrafterClick(player, big.controller(), true);
            helper.assertTrue(manager.byOwner(player.getUUID()).isEmpty(), "Removing the last region must delete the profile");

            ProfileService.handleCrafterClick(player, small.controller(), true);
            own = manager.byOwner(player.getUUID());
            helper.assertTrue(own.size() == 1 && own.get(0).regions().get(0).crafterCount() == 9, "Shift click on a new group must start a profile: " + own);

            player.moveTo(Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 3, 1))).add(40, 0, 0));
            ProfileService.handleCrafterClick(player, big.controller(), false);
            helper.assertTrue(manager.byOwner(player.getUUID()).get(0).regions().size() == 1, "Clicks out of reach must be ignored");
        } finally {
            manager.byOwner(player.getUUID()).forEach(p -> manager.remove(p.id()));
        }
        helper.succeed();
    }

    /** Sharing: visible to and usable by others, but only the owner may change the profile. */
    @GameTest(template = TestCrafters.ARENA)
    public static void sharedProfilesAreVisibleButNotEditable(GameTestHelper helper) {
        ConnectedCrafterGroup small = TestCrafters.build(helper, Direction.NORTH, TestCrafters.positionsXY(ProfileCodecGameTests.LAYOUT_3X3, 5));
        ServerPlayer owner = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "bcac-sharer"));
        ServerPlayer friend = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "bcac-friend"));
        owner.moveTo(Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 3, 1))));
        ProfileManager manager = ProfileManager.get(owner.server);
        try {
            ProfileService.handleCrafterClick(owner, small.controller(), false);
            UUID id = manager.byOwner(owner.getUUID()).get(0).id();
            helper.assertTrue(manager.visibleTo(friend.getUUID()).stream().noneMatch(p -> p.id().equals(id)), "A private profile must stay private");

            ProfileService.handleEdit(friend, new EditProfilePayload(id, EditProfilePayload.Action.SET_SHARED, -1, "true"));
            helper.assertTrue(!manager.byId(id).orElseThrow().shared(), "Only the owner may share a profile");
            ProfileService.handleEdit(owner, new EditProfilePayload(id, EditProfilePayload.Action.SET_SHARED, -1, "true"));
            helper.assertTrue(manager.visibleTo(friend.getUUID()).stream().anyMatch(p -> p.id().equals(id)), "A shared profile must be visible to others");
            helper.assertTrue(manager.visibleTo(owner.getUUID()).stream().filter(p -> p.id().equals(id)).count() == 1, "The owner must see it once");

            ProfileService.handleEdit(owner, new EditProfilePayload(id, EditProfilePayload.Action.RENAME_REGION, 0, " Kleinteile "));
            ProfileService.handleEdit(friend, new EditProfilePayload(id, EditProfilePayload.Action.RENAME_REGION, 0, "Fremd"));
            CrafterProfile profile = manager.byId(id).orElseThrow();
            helper.assertTrue(profile.shared() && profile.regions().get(0).name().equals("Kleinteile"), "Wrong region name or sharing lost: " + profile);
            ProfileService.handleEdit(owner, new EditProfilePayload(id, EditProfilePayload.Action.RENAME_REGION, 0, ""));
            helper.assertTrue(manager.byId(id).orElseThrow().regions().get(0).name().equals("3×3"), "A blank name must go back to the size label");

            ProfileService.handleEdit(owner, new EditProfilePayload(id, EditProfilePayload.Action.SET_SHARED, -1, "false"));
            helper.assertTrue(manager.visibleTo(friend.getUUID()).stream().noneMatch(p -> p.id().equals(id)), "Unsharing must hide it again");
        } finally {
            manager.byOwner(owner.getUUID()).forEach(p -> manager.remove(p.id()));
        }
        helper.succeed();
    }

    /** /bcac check: names standing crafters, left-over items and a missing address, and a group that is gone. */
    @GameTest(template = TestCrafters.ARENA)
    public static void checkFindsProblems(GameTestHelper helper) {
        ConnectedCrafterGroup small = TestCrafters.build(helper, Direction.NORTH, TestCrafters.positionsXY(ProfileCodecGameTests.LAYOUT_3X3, 5));
        CrafterRegion region = new CrafterRegion("3×3", small.controller(), Direction.NORTH, ProfileCodecGameTests.LAYOUT_3X3, "");
        List<String> keys = problemKeys(helper, region);
        helper.assertTrue(keys.contains("no_rotation") && keys.contains("no_address") && !keys.contains("items") && !keys.contains("gone"),
                "Unexpected problems of an idle group: " + keys);

        CrafterHelper.getCrafter(helper.getLevel(), small.members().get(4)).getInventory().setStackInSlot(0, new ItemStack(Items.STONE));
        keys = problemKeys(helper, region.withAddress("a"));
        helper.assertTrue(keys.contains("items") && !keys.contains("no_address"), "Left-over item not reported: " + keys);

        for (BlockPos member : small.members()) {
            helper.getLevel().setBlock(member, Blocks.AIR.defaultBlockState(), 3);
        }
        keys = problemKeys(helper, region);
        helper.assertTrue(keys.equals(List.of("gone")), "A removed group must be reported as gone: " + keys);
        helper.succeed();
    }

    private static List<String> problemKeys(GameTestHelper helper, CrafterRegion region) {
        return RegionCheck.problems(helper.getLevel(), region).stream()
                .map(line -> ((TranslatableContents) line.getContents()).getKey())
                .map(key -> key.substring(key.lastIndexOf('.') + 1))
                .toList();
    }

    /** Edits from the profile menu (EditProfilePayload) as the server handles them, including the ownership check. */
    @GameTest(template = TestCrafters.ARENA)
    public static void menuEditsProfiles(GameTestHelper helper) {
        ConnectedCrafterGroup big = TestCrafters.build(helper, Direction.NORTH, TestCrafters.positionsXY(ProfileCodecGameTests.LAYOUT_21, 3));
        ConnectedCrafterGroup small = TestCrafters.build(helper, Direction.NORTH, TestCrafters.positionsXY(ProfileCodecGameTests.LAYOUT_3X3, 5));
        ServerPlayer owner = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "bcac-owner"));
        ServerPlayer stranger = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "bcac-stranger"));
        owner.moveTo(Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 3, 1))));
        ProfileManager manager = ProfileManager.get(owner.server);
        try {
            ProfileService.handleCrafterClick(owner, big.controller(), false);
            ProfileService.handleCrafterClick(owner, small.controller(), false);
            UUID id = manager.byOwner(owner.getUUID()).get(0).id();

            ProfileService.handleEdit(owner, new EditProfilePayload(id, EditProfilePayload.Action.RENAME, -1, "  Hauptanlage  "));
            ProfileService.handleEdit(owner, new EditProfilePayload(id, EditProfilePayload.Action.SET_ADDRESS, 0, "crafter_gross"));
            ProfileService.handleEdit(owner, new EditProfilePayload(id, EditProfilePayload.Action.RENAME, -1, "   "));
            ProfileService.handleEdit(stranger, new EditProfilePayload(id, EditProfilePayload.Action.RENAME, -1, "Fremd"));
            ProfileService.handleEdit(stranger, new EditProfilePayload(id, EditProfilePayload.Action.DELETE, -1, ""));
            CrafterProfile profile = manager.byId(id).orElseThrow();
            helper.assertTrue(profile.name().equals("Hauptanlage"), "Rename failed or was overwritten: " + profile.name());
            helper.assertTrue(profile.regions().get(0).address().equals("crafter_gross"), "Address not set: " + profile.regions().get(0));

            ProfileService.handleEdit(owner, new EditProfilePayload(id, EditProfilePayload.Action.REMOVE_REGION, 1, ""));
            helper.assertTrue(manager.byId(id).orElseThrow().regions().size() == 1, "Region not removed");
            ProfileService.handleEdit(owner, new EditProfilePayload(id, EditProfilePayload.Action.DELETE, -1, ""));
            helper.assertTrue(manager.byId(id).isEmpty(), "Profile not deleted");
        } finally {
            manager.byOwner(owner.getUUID()).forEach(p -> manager.remove(p.id()));
        }
        helper.succeed();
    }
}
