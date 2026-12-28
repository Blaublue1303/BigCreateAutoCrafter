package com.blaublue1303.bigcreateautocrafter.recipe;

import com.simibubi.create.content.logistics.stockTicker.CraftableBigItemStack;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

/**
 * A Stock Keeper order entry added through a crafter profile: Create's {@link CraftableBigItemStack} plus the region the
 * recipe was placed in. It lives exactly as long as Create keeps the entry in its order list.
 */
public class RegionCraftable extends CraftableBigItemStack {
    /** No more item types than this in one order (a safety limit; Create itself allows 9). */
    public static final int MAX_ORDER_TYPES = 64;

    public final Placement placement;

    public RegionCraftable(ItemStack stack, Recipe<?> recipe, Placement placement) {
        super(stack, recipe);
        this.placement = placement;
    }

    /**
     * How many item types the order may have when crafts of this entry are added. Create stops at 9; a big recipe always
     * gets room for one type per different ingredient. Recipes with few ingredients keep Create's limit, so they do not
     * collect needless variants (such as every kind of planks).
     */
    public int orderTypeLimit(int typesInOrder, int createLimit) {
        int needed = (int) getIngredients().stream().filter(ingredient -> !ingredient.isEmpty()).distinct().count();
        return Math.max(typesInOrder, Math.min(MAX_ORDER_TYPES, Math.max(createLimit, typesInOrder + needed)));
    }
}
