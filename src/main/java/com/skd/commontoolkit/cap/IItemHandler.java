package com.skd.commontoolkit.cap;

import net.minecraft.world.item.ItemStack;

/**
 * Local equivalent of NeoForge's {@code IItemHandler}, used by this mod's menu helpers.
 */
public interface IItemHandler {

    int getSlots();

    ItemStack getStackInSlot(int slot);

    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    ItemStack extractItem(int slot, int amount, boolean simulate);

    default int getSlotLimit(int slot) {
        return 64;
    }

    default boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }

}
