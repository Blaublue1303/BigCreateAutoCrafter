package com.blaublue1303.bigcreateautocrafter.gametest;

import java.util.ArrayList;
import java.util.List;

import com.blaublue1303.bigcreateautocrafter.BigCreateAutoCrafter;
import com.blaublue1303.bigcreateautocrafter.Config;
import com.blaublue1303.bigcreateautocrafter.order.LargePatternPackaging;
import com.blaublue1303.bigcreateautocrafter.profile.ProfileManager;
import com.simibubi.create.content.logistics.BigItemStack;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Server-side checks of client data (0.2.1) and profile data that cannot be decoded. */
@GameTestHolder(BigCreateAutoCrafter.MODID)
@PrefixGameTestTemplate(false)
public class ValidationGameTests {
    private static List<BigItemStack> pattern(int slots, ItemStack item) {
        List<BigItemStack> list = new ArrayList<>();
        for (int i = 0; i < slots; i++) {
            list.add(new BigItemStack(item.copy()));
        }
        return list;
    }

    @GameTest(template = TestCrafters.ARENA)
    public static void implausiblePatternsAreRejected(GameTestHelper helper) {
        helper.assertTrue(LargePatternPackaging.isPlausible(pattern(21, new ItemStack(Items.STONE))), "A 21 slot pattern is fine");
        helper.assertFalse(LargePatternPackaging.isPlausible(pattern(Config.maxPatternSlots() + 1, new ItemStack(Items.STONE))),
                "A pattern longer than the largest region must be rejected");
        helper.assertFalse(LargePatternPackaging.isPlausible(pattern(21, ItemStack.EMPTY)), "A pattern of only empty slots must be rejected");
        helper.succeed();
    }

    @GameTest(template = TestCrafters.ARENA)
    public static void undecodableProfilesAreKept(GameTestHelper helper) {
        CompoundTag broken = new CompoundTag();
        broken.put("name", StringTag.valueOf("from a newer version"));
        ListTag list = new ListTag();
        list.add(broken);
        CompoundTag root = new CompoundTag();
        root.put("profiles", list);

        ProfileManager manager = ProfileManager.load(root, helper.getLevel().registryAccess());
        helper.assertTrue(manager.all().isEmpty(), "The broken profile must not be loaded");
        CompoundTag saved = manager.save(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(saved.getList("profiles", Tag.TAG_COMPOUND).size() == 1, "The broken profile must be written back unchanged");
        helper.succeed();
    }
}
