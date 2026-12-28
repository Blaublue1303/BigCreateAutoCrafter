package com.blaublue1303.bigcreateautocrafter.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.blaublue1303.bigcreateautocrafter.BigCreateAutoCrafter;
import com.blaublue1303.bigcreateautocrafter.Config;
import com.blaublue1303.bigcreateautocrafter.compat.create.ConnectedCrafterGroup;
import com.blaublue1303.bigcreateautocrafter.order.LargePatternPackaging;
import com.blaublue1303.bigcreateautocrafter.order.SplitOrderUnpacking;
import com.blaublue1303.bigcreateautocrafter.profile.CrafterProfile;
import com.blaublue1303.bigcreateautocrafter.profile.CrafterRegion;
import com.blaublue1303.bigcreateautocrafter.profile.ProfileManager;
import com.blaublue1303.bigcreateautocrafter.profile.RegionScanner;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.crafter.CrafterHelper;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.impl.unpacking.CrafterUnpackingHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Orders for crafter regions through Create's real logistics: barrels with Packager and Stock Link, an order sent with
 * {@code LogisticsManager.broadcastPackageRequest}, and the packages that come out of it.
 */
@GameTestHolder(BigCreateAutoCrafter.MODID)
@PrefixGameTestTemplate(false)
public class RegionOrderGameTests {
    /** Links register with their network in their first ticks. */
    private static final int LINK_DELAY = 15;
    private static final String ADDRESS = "somewhere";

    private static final Item[] TWELVE = {Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.DIAMOND, Items.EMERALD,
            Items.REDSTONE, Items.LAPIS_LAZULI, Items.COAL, Items.QUARTZ, Items.BRICK, Items.CLAY_BALL, Items.FLINT};

    /** A barrel with a Packager on top and a Stock Link on the Packager, all in the network {@code network}. */
    private static PackagerBlockEntity storage(GameTestHelper helper, int x, UUID network, ItemStack... stock) {
        BlockPos barrel = new BlockPos(x, 1, 0);
        helper.setBlock(barrel, Blocks.BARREL);
        BarrelBlockEntity inventory = (BarrelBlockEntity) helper.getBlockEntity(barrel);
        for (int i = 0; i < stock.length; i++) {
            inventory.setItem(i, stock[i]);
        }
        // a packager works on the block behind it
        helper.setBlock(barrel.above(), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.UP));
        helper.setBlock(barrel.above(2), AllBlocks.STOCK_LINK.getDefaultState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        ((PackagerLinkBlockEntity) helper.getBlockEntity(barrel.above(2))).behaviour.freqId = network;
        return (PackagerBlockEntity) helper.getBlockEntity(barrel.above());
    }

    private static List<ItemStack> packagesOf(PackagerBlockEntity packager) {
        List<ItemStack> boxes = new ArrayList<>();
        if (!packager.heldBox.isEmpty()) {
            boxes.add(packager.heldBox);
        }
        packager.queuedExitingPackages.forEach(box -> boxes.add(box.stack));
        return boxes;
    }

    private static InventorySummary contentsOf(ItemStack box) {
        InventorySummary contents = new InventorySummary();
        ItemHelper.getNonEmptyStacks(PackageItem.getContents(box)).forEach(contents::add);
        return contents;
    }

    /** A 21-slot pattern: 16 iron, 4 gold, 1 copper. */
    private static List<BigItemStack> wheelLikePattern() {
        List<BigItemStack> pattern = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            pattern.add(new BigItemStack(new ItemStack(i < 16 ? Items.IRON_INGOT : i < 20 ? Items.GOLD_INGOT : Items.COPPER_INGOT), 1));
        }
        return pattern;
    }

    /** What the Stock Keeper sends for {@code crafts} crafts of the pattern. */
    private static PackageOrderWithCrafts order(List<BigItemStack> pattern, int crafts) {
        InventorySummary items = new InventorySummary();
        pattern.stream().filter(slot -> !slot.stack.isEmpty()).forEach(slot -> items.add(slot.stack, crafts));
        return new PackageOrderWithCrafts(new PackageOrder(items.getStacks()),
                List.of(new PackageOrderWithCrafts.CraftingEntry(new PackageOrder(pattern), crafts)));
    }

    private static void send(GameTestHelper helper, UUID network, PackageOrderWithCrafts order) {
        helper.assertTrue(LogisticsManager.broadcastPackageRequest(network, LogisticallyLinkedBehaviour.RequestType.PLAYER, order, null, ADDRESS),
                "The order must be accepted");
    }

    private static boolean unpack(GameTestHelper helper, ConnectedCrafterGroup group, ItemStack box) {
        BlockPos target = group.controller();
        return SplitOrderUnpacking.unpack(helper.getLevel(), target, box, PackageItem.getOrderContext(box), false, true,
                context -> CrafterUnpackingHandler.INSTANCE.unpack(helper.getLevel(), target, helper.getLevel().getBlockState(target),
                        Direction.NORTH, ItemHelper.getNonEmptyStacks(PackageItem.getContents(box)), context, false));
    }

    private static ConnectedCrafterGroup build21(GameTestHelper helper) {
        return TestCrafters.build(helper, Direction.NORTH, TestCrafters.positionsXY(ProfileCodecGameTests.LAYOUT_21));
    }

    private static ItemStack held(GameTestHelper helper, ConnectedCrafterGroup group, int crafter) {
        return CrafterHelper.getCrafter(helper.getLevel(), group.members().get(crafter)).getInventory().getStackInSlot(0);
    }

    /** L3: one craft with 12 item types needs two packages; both carry the recipe and fill the right crafters. */
    @GameTest(template = TestCrafters.ARENA)
    public static void moreThanNineItemTypes(GameTestHelper helper) {
        UUID network = UUID.randomUUID();
        ItemStack[] stock = new ItemStack[TWELVE.length];
        List<BigItemStack> pattern = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            pattern.add(i < TWELVE.length ? new BigItemStack(new ItemStack(TWELVE[i]), 1) : new BigItemStack(ItemStack.EMPTY, 1));
        }
        for (int i = 0; i < stock.length; i++) {
            stock[i] = new ItemStack(TWELVE[i], 8);
        }
        PackagerBlockEntity packager = storage(helper, 1, network, stock);
        ConnectedCrafterGroup group = build21(helper);
        helper.runAfterDelay(LINK_DELAY, () -> {
            send(helper, network, order(pattern, 1));
            List<ItemStack> boxes = packagesOf(packager);
            helper.assertTrue(boxes.size() == 2, "12 item types need 2 packages, got " + boxes.size());
            for (ItemStack box : boxes) {
                helper.assertTrue(PackageOrderWithCrafts.hasCraftingInformation(PackageItem.getOrderContext(box)), "Every package must carry the recipe");
            }
            // in the wrong order on purpose
            helper.assertTrue(unpack(helper, group, boxes.get(1)), "The second package must go in first");
            helper.assertTrue(unpack(helper, group, boxes.get(0)), "The first package must go in as well");
            for (int i = 0; i < group.size(); i++) {
                helper.assertTrue(ItemStack.isSameItem(held(helper, group, i), pattern.get(i).stack), "Crafter " + i + " holds " + held(helper, group, i));
            }
            helper.succeed();
        });
    }

    /** R14: three crafts from one storage leave as three packages, each with exactly one craft and its own order id. */
    @GameTest(template = TestCrafters.ARENA)
    public static void severalCraftsWithoutRepackager(GameTestHelper helper) {
        UUID network = UUID.randomUUID();
        PackagerBlockEntity packager = storage(helper, 1, network, new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 5),
                new ItemStack(Items.GOLD_INGOT, 59), new ItemStack(Items.COPPER_INGOT, 64));
        helper.runAfterDelay(LINK_DELAY, () -> {
            send(helper, network, order(wheelLikePattern(), 3));
            List<ItemStack> boxes = packagesOf(packager);
            helper.assertTrue(boxes.size() == 3, "3 crafts must become 3 packages, got " + boxes.size());
            Set<Integer> orderIds = new HashSet<>();
            for (ItemStack box : boxes) {
                InventorySummary contents = contentsOf(box);
                helper.assertTrue(contents.getCountOf(new ItemStack(Items.IRON_INGOT)) == 16 && contents.getCountOf(new ItemStack(Items.GOLD_INGOT)) == 4
                        && contents.getCountOf(new ItemStack(Items.COPPER_INGOT)) == 1, "A package must hold exactly one craft");
                PackageOrderWithCrafts context = PackageItem.getOrderContext(box);
                helper.assertTrue(PackageOrderWithCrafts.hasCraftingInformation(context) && context.orderedCrafts().get(0).count() == 1
                        && !context.isEmpty(), "A package must carry the recipe for one craft");
                helper.assertTrue(PackageItem.isFinal(box) && PackageItem.isFinalLink(box), "Each craft is a complete order");
                helper.assertTrue(PackageItem.getAddress(box).equals(ADDRESS), "Address lost");
                orderIds.add(PackageItem.getOrderId(box));
            }
            helper.assertTrue(orderIds.size() == 3, "Each craft needs its own order id");
            helper.succeed();
        });
    }

    /** {@code maxCraftsWithoutRepackager = 0}: the order leaves as Create packs it. */
    @GameTest(template = TestCrafters.ARENA)
    public static void craftByCraftCanBeSwitchedOff(GameTestHelper helper) {
        UUID network = UUID.randomUUID();
        PackagerBlockEntity packager = storage(helper, 1, network, new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 64),
                new ItemStack(Items.COPPER_INGOT, 64));
        helper.runAfterDelay(LINK_DELAY, () -> {
            int before = Config.MAX_CRAFTS_WITHOUT_REPACKAGER.get();
            Config.MAX_CRAFTS_WITHOUT_REPACKAGER.set(0);
            try {
                send(helper, network, order(wheelLikePattern(), 3));
            } finally {
                Config.MAX_CRAFTS_WITHOUT_REPACKAGER.set(before);
            }
            helper.assertTrue(packagesOf(packager).size() == 1, "Expected Create's single package, got " + packagesOf(packager).size());
            helper.succeed();
        });
    }

    /** Ingredients from two storages: every package has the recipe, and several crafts stay one order for the Repackager. */
    @GameTest(template = TestCrafters.ARENA)
    public static void twoStoragesKeepOneOrder(GameTestHelper helper) {
        UUID network = UUID.randomUUID();
        PackagerBlockEntity iron = storage(helper, 1, network, new ItemStack(Items.IRON_INGOT, 64));
        PackagerBlockEntity rest = storage(helper, 5, network, new ItemStack(Items.GOLD_INGOT, 64), new ItemStack(Items.COPPER_INGOT, 64));
        helper.runAfterDelay(LINK_DELAY, () -> {
            send(helper, network, order(wheelLikePattern(), 2));
            List<ItemStack> boxes = new ArrayList<>(packagesOf(iron));
            boxes.addAll(packagesOf(rest));
            helper.assertTrue(boxes.size() == 2, "Expected one package per storage, got " + boxes.size());
            helper.assertTrue(PackageItem.getOrderId(boxes.get(0)) == PackageItem.getOrderId(boxes.get(1)), "Both packages belong to one order");
            for (ItemStack box : boxes) {
                helper.assertTrue(PackageOrderWithCrafts.hasCraftingInformation(PackageItem.getOrderContext(box)), "Every package must carry the recipe");
            }
            helper.succeed();
        });
    }

    /** Orders for anything but a region (here: a 3×3 pattern to an unknown address) stay exactly as Create sends them. */
    @GameTest(template = TestCrafters.ARENA)
    public static void otherOrdersStayUnchanged(GameTestHelper helper) {
        UUID network = UUID.randomUUID();
        PackagerBlockEntity packager = storage(helper, 1, network, new ItemStack(Items.IRON_INGOT, 64));
        helper.runAfterDelay(LINK_DELAY, () -> {
            List<BigItemStack> pattern = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                pattern.add(new BigItemStack(new ItemStack(Items.IRON_INGOT), 1));
            }
            send(helper, network, order(pattern, 3));
            helper.assertTrue(packagesOf(packager).size() == 1, "Create packs all 27 items into one package");
            helper.succeed();
        });
    }

    /** A 3×3 region that gets its order in two packages must not start after the first one. */
    @GameTest(template = TestCrafters.ARENA)
    public static void smallRegionWaitsForWholeOrder(GameTestHelper helper) {
        ConnectedCrafterGroup group = TestCrafters.build(helper, Direction.NORTH, TestCrafters.positionsXY(List.of("###", "###", "###")));
        CrafterRegion region = new CrafterRegion("3×3", group.controller(), group.facing(), RegionScanner.layoutOf(group, 9, 9).getOrThrow(), "");
        List<BigItemStack> pattern = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            pattern.add(new BigItemStack(new ItemStack(TWELVE[i]), 1));
        }
        PackageOrderWithCrafts recipe = PackageOrderWithCrafts.singleRecipe(pattern);
        BlockPos controller = group.controller();
        MechanicalCrafterBlockEntity crafter = CrafterHelper.getCrafter(helper.getLevel(), controller);
        for (int i = 0; i < 5; i++) {
            CrafterHelper.getCrafter(helper.getLevel(), group.members().get(i)).getInventory().setStackInSlot(0, new ItemStack(TWELVE[i]));
        }
        ItemStack part = PackageItem.containing(List.of(new ItemStack(TWELVE[0])));
        PackageItem.setOrder(part, 201, 0, false, 0, true, recipe);
        ItemStack whole = PackageItem.containing(List.of(new ItemStack(TWELVE[0])));
        PackageItem.setOrder(whole, 202, 0, true, 0, true, recipe);

        helper.assertTrue(starts(helper, controller, crafter, part), "A group nobody registered starts like in Create");
        ProfileManager profiles = ProfileManager.get(helper.getLevel().getServer());
        CrafterProfile profile = new CrafterProfile(UUID.randomUUID(), "Small", helper.getLevel().dimension(), UUID.randomUUID(), List.of(region));
        profiles.put(profile);
        try {
            helper.assertFalse(starts(helper, controller, crafter, part), "Half an order must not start the crafters");
            helper.assertTrue(starts(helper, controller, crafter, whole), "A complete order starts like in Create");
            for (int i = 5; i < 9; i++) {
                CrafterHelper.getCrafter(helper.getLevel(), group.members().get(i)).getInventory().setStackInSlot(0, new ItemStack(TWELVE[i]));
            }
            helper.assertTrue(starts(helper, controller, crafter, part), "The full grid must start");
        } finally {
            profiles.remove(profile.id());
        }
        helper.succeed();
    }

    private static boolean starts(GameTestHelper helper, BlockPos controller, MechanicalCrafterBlockEntity crafter, ItemStack box) {
        return SplitOrderUnpacking.unpack(helper.getLevel(), controller, box, PackageItem.getOrderContext(box), true, true,
                context -> LargePatternPackaging.shouldStartCrafting(helper.getLevel(), controller, crafter, context));
    }

    /** An item left in a crafter must not end up in the next recipe. */
    @GameTest(template = TestCrafters.ARENA)
    public static void leftoverItemsKeepPackageWaiting(GameTestHelper helper) {
        ConnectedCrafterGroup group = build21(helper);
        List<BigItemStack> pattern = wheelLikePattern();
        ItemStack goldOnly = PackageItem.containing(List.of(new ItemStack(Items.GOLD_INGOT, 4)));
        PackageItem.setOrder(goldOnly, 203, 0, false, 0, true, PackageOrderWithCrafts.singleRecipe(pattern));
        MechanicalCrafterBlockEntity first = CrafterHelper.getCrafter(helper.getLevel(), group.members().get(0));
        first.getInventory().setStackInSlot(0, new ItemStack(Items.DIRT));
        helper.assertFalse(unpack(helper, group, goldOnly), "The package must wait while dirt lies in a crafter of the recipe");
        helper.assertTrue(held(helper, group, 16).isEmpty(), "Nothing may be put in while waiting");
        first.getInventory().setStackInSlot(0, ItemStack.EMPTY);
        helper.assertTrue(unpack(helper, group, goldOnly), "The package must go in once the crafter is empty");
        helper.assertTrue(held(helper, group, 16).is(Items.GOLD_INGOT), "Gold belongs into crafter 16");
        helper.succeed();
    }
}
