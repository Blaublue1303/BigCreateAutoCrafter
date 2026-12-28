package com.blaublue1303.bigcreateautocrafter.order;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jetbrains.annotations.Nullable;

import com.blaublue1303.bigcreateautocrafter.Config;
import com.blaublue1303.bigcreateautocrafter.profile.ProfileManager;
import com.google.common.collect.Multimap;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Crafting orders for registered crafter regions, at the moment Create's {@code LogisticsManager} sends them (server).
 *
 * <ul>
 *   <li><b>Recipe on every package:</b> Create attaches the recipe only to the first packager's packages. For region
 *       orders every package carries it, so no package has to wait for another one.</li>
 *   <li><b>One package run per craft:</b> an order for several crafts puts the items of all crafts together, and only a
 *       Repackager can sort them again. If all items come from one packager, it can pack craft by craft right away
 *       (each craft with its own order id). With several packagers the parts of different crafts could overtake each
 *       other, so those orders stay as they are and still need a Repackager.</li>
 * </ul>
 */
public final class RegionOrders {
    private static final RandomSource RANDOM = RandomSource.createNewThreadLocalInstance();
    /** Create's own upper limit of packages per call ({@code LogisticsManager.performPackageRequests}). */
    private static final int MAX_PACKAGES_PER_CRAFT = 100;

    private RegionOrders() {
    }

    /** Whether every recipe of this order is meant for a region: a big pattern, or sent to a region's address. */
    public static boolean isRegionOrder(PackageOrderWithCrafts order, String address) {
        if (order.orderedCrafts().isEmpty()) {
            return false;
        }
        boolean allLarge = true;
        for (CraftingEntry entry : order.orderedCrafts()) {
            List<BigItemStack> pattern = entry.pattern().stacks();
            if (!LargePatternPackaging.isPlausible(pattern)) {
                return false;
            }
            allLarge &= LargePatternPackaging.isLarge(pattern);
        }
        return allLarge || isRegionAddress(address);
    }

    private static boolean isRegionAddress(String address) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || address.isBlank()) {
            return false;
        }
        return ProfileManager.get(server).all().stream()
                .flatMap(profile -> profile.regions().stream())
                .anyMatch(region -> !region.address().isBlank() && PackageItem.matchAddress(address, region.address()));
    }

    /** The recipe context for a package Create would send without one; {@code null} keeps Create's behaviour. */
    @Nullable
    public static PackageOrderWithCrafts contextForLaterPackage(PackageOrderWithCrafts order, String address) {
        return PackageOrderWithCrafts.hasCraftingInformation(order) && isRegionOrder(order, address) ? order : null;
    }

    public static int crafts(PackageOrderWithCrafts order) {
        return order.orderedCrafts().stream().mapToInt(entry -> Math.max(0, entry.count())).sum();
    }

    /**
     * Sends an order for several crafts craft by craft, if that is possible (see the class description).
     *
     * @return the result for Create's {@code broadcastPackageRequest}, or {@code null} to let Create send the order
     */
    @Nullable
    public static Boolean sendCraftByCraft(UUID network, LogisticallyLinkedBehaviour.RequestType type, PackageOrderWithCrafts order,
                                           @Nullable IdentifiedInventory ignored, String address) {
        if (order.isEmpty() || order.orderedCrafts().isEmpty()) {
            return null;
        }
        int crafts = crafts(order);
        if (crafts < 2 || crafts > Config.maxCraftsWithoutRepackager() || !isRegionOrder(order, address)
                || !order.orderedStacksMatchOrderedRecipes()) {
            return null;
        }
        Multimap<PackagerBlockEntity, PackagingRequest> found = LogisticsManager.findPackagersForRequest(network, order, ignored, address);
        if (found.keySet().size() != 1) {
            return null;
        }
        int available = found.values().stream().mapToInt(PackagingRequest::getCount).sum();
        if (available != order.stacks().stream().mapToInt(stack -> stack.count).sum()) {
            return null; // not everything in stock
        }
        PackagerBlockEntity packager = found.keySet().iterator().next();
        if (packager.isTooBusyFor(type)) {
            return false;
        }
        packager.flashLink();
        for (CraftingEntry entry : order.orderedCrafts()) {
            List<BigItemStack> pattern = entry.pattern().stacks();
            List<BigItemStack> items = itemsOf(pattern);
            PackageOrderWithCrafts single = new PackageOrderWithCrafts(new PackageOrder(items),
                    List.of(new CraftingEntry(entry.pattern(), 1)));
            for (int craft = 0; craft < entry.count(); craft++) {
                int orderId = RANDOM.nextInt();
                List<PackagingRequest> requests = new ArrayList<>();
                for (BigItemStack item : items) {
                    requests.add(PackagingRequest.create(item.stack, item.count, address, 0, new MutableBoolean(true), 0, orderId, single));
                }
                for (int i = 0; i < MAX_PACKAGES_PER_CRAFT && !requests.isEmpty(); i++) {
                    packager.attemptToSend(requests);
                }
            }
        }
        packager.triggerStockCheck();
        packager.notifyUpdate();
        return true;
    }

    private static List<BigItemStack> itemsOf(List<BigItemStack> pattern) {
        InventorySummary summary = new InventorySummary();
        for (BigItemStack slot : pattern) {
            if (!slot.stack.isEmpty()) {
                summary.add(slot.stack, 1); // a crafter holds one item
            }
        }
        return summary.getStacks();
    }
}
