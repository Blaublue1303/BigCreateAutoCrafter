package com.blaublue1303.bigcreateautocrafter.mixin;

import java.util.UUID;

import org.apache.commons.lang3.mutable.MutableBoolean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.blaublue1303.bigcreateautocrafter.order.RegionOrders;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;

import net.createmod.catnip.data.Pair;
import net.minecraft.world.item.ItemStack;

/** Sends crafting orders for registered regions so that they can be unpacked without a Repackager (see {@link RegionOrders}). */
@Mixin(LogisticsManager.class)
public abstract class LogisticsManagerMixin {
    @Inject(method = "broadcastPackageRequest", at = @At("HEAD"), cancellable = true)
    private static void bcac$sendCraftByCraft(UUID freqId, LogisticallyLinkedBehaviour.RequestType type, PackageOrderWithCrafts order,
                                              IdentifiedInventory ignoredHandler, String address, CallbackInfoReturnable<Boolean> cir) {
        Boolean sent = RegionOrders.sendCraftByCraft(freqId, type, order, ignoredHandler, address);
        if (sent != null) {
            cir.setReturnValue(sent);
        }
    }

    @WrapOperation(method = "findPackagersForRequest", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/logistics/packagerLink/LogisticallyLinkedBehaviour;processRequest(Lnet/minecraft/world/item/ItemStack;ILjava/lang/String;ILorg/apache/commons/lang3/mutable/MutableBoolean;ILcom/simibubi/create/content/logistics/stockTicker/PackageOrderWithCrafts;Lcom/simibubi/create/content/logistics/packager/IdentifiedInventory;)Lnet/createmod/catnip/data/Pair;"))
    private static Pair<PackagerBlockEntity, PackagingRequest> bcac$recipeOnEveryPackage(
            LogisticallyLinkedBehaviour link, ItemStack stack, int amount, String address, int linkIndex, MutableBoolean finalLink, int orderId,
            PackageOrderWithCrafts context, IdentifiedInventory ignoredHandler, Operation<Pair<PackagerBlockEntity, PackagingRequest>> original,
            @Local(argsOnly = true) PackageOrderWithCrafts order) {
        PackageOrderWithCrafts used = context != null ? context : RegionOrders.contextForLaterPackage(order, address);
        return original.call(link, stack, amount, address, linkIndex, finalLink, orderId, used, ignoredHandler);
    }
}
