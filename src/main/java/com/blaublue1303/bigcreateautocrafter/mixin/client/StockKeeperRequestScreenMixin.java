package com.blaublue1303.bigcreateautocrafter.mixin.client;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.blaublue1303.bigcreateautocrafter.recipe.PatternBuilder;
import com.blaublue1303.bigcreateautocrafter.recipe.RegionCraftable;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.CraftableBigItemStack;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen;

import net.minecraft.world.item.crafting.CraftingRecipe;

/**
 * Limit L4: when sending an order, Create turns every recipe into a 3×3 pattern. Entries added for a crafter region get a
 * pattern for that region instead (one slot per crafter, in Create's crafter order).
 */
@Mixin(StockKeeperRequestScreen.class)
public abstract class StockKeeperRequestScreenMixin {
    @Shadow
    public List<BigItemStack> itemsToOrder;

    /**
     * Limit L3: Create allows 9 item types per order (the {@code 9} in {@code 9 - itemsToOrder.size()}). The limit is only
     * in this screen; packages, network and Repackager cope with more. The result must not drop below the current
     * number of types, because Create reads a difference of -1 as "no limit".
     */
    @ModifyExpressionValue(method = "requestCraftable", at = @At(value = "CONSTANT", args = "intValue=9"))
    private int bcac$moreItemTypes(int limit, @Local(argsOnly = true) CraftableBigItemStack entry) {
        int types = itemsToOrder.size();
        return entry instanceof RegionCraftable region ? region.orderTypeLimit(types, limit) : Math.max(types, limit);
    }

    @WrapOperation(method = "sendIt", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/logistics/factoryBoard/FactoryPanelScreen;convertRecipeToPackageOrderContext(Lnet/minecraft/world/item/crafting/CraftingRecipe;Ljava/util/List;Z)Ljava/util/List;"))
    private List<BigItemStack> bcac$patternForRegion(CraftingRecipe recipe, List<BigItemStack> inputs, boolean respectAmounts,
                                                     Operation<List<BigItemStack>> original, @Local CraftableBigItemStack entry) {
        if (entry instanceof RegionCraftable regionEntry) {
            return PatternBuilder.build(regionEntry.placement.template(), inputs, respectAmounts);
        }
        return original.call(recipe, inputs, respectAmounts);
    }
}
