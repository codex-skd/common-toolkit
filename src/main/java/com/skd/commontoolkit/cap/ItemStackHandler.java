package com.skd.commontoolkit.cap;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

/**
 * Local equivalent of NeoForge's {@code ItemStackHandler}.
 */
public class ItemStackHandler implements IItemHandler {

    protected final NonNullList<ItemStack> stacks;

    public ItemStackHandler(int size) {
        this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    @Override
    public int getSlots() {
        return this.stacks.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        this.validateSlotIndex(slot);
        return this.stacks.get(slot);
    }

    /**
     * Replaces the stack in a slot directly. Provided for menu code that needs to mirror vanilla {@code Slot#set}.
     */
    public void setStackInSlot(int slot, ItemStack stack) {
        this.validateSlotIndex(slot);
        this.stacks.set(slot, stack);
        this.onContentsChanged(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        this.validateSlotIndex(slot);
        if (stack.isEmpty() || !this.isItemValid(slot, stack)) {
            return stack;
        }

        ItemStack existing = this.stacks.get(slot);
        int limit = this.getSlotLimit(slot);
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameComponents(existing, stack)) {
                return stack;
            }
            limit -= existing.getCount();
        }

        if (limit <= 0) {
            return stack;
        }

        int inserted = Math.min(limit, stack.getCount());
        if (!simulate) {
            if (existing.isEmpty()) {
                this.stacks.set(slot, stack.copyWithCount(inserted));
            }
            else {
                existing.grow(inserted);
            }
            this.onContentsChanged(slot);
        }
        return stack.copyWithCount(stack.getCount() - inserted);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        this.validateSlotIndex(slot);
        if (amount == 0 || this.stacks.get(slot).isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack existing = this.stacks.get(slot);
        int extracted = Math.min(amount, existing.getCount());
        ItemStack result = existing.copyWithCount(extracted);
        if (!simulate) {
            existing.shrink(extracted);
            if (existing.isEmpty()) {
                this.stacks.set(slot, ItemStack.EMPTY);
            }
            this.onContentsChanged(slot);
        }
        return result;
    }

    /**
     * Called whenever the contents of a slot change.
     */
    protected void onContentsChanged(int slot) {}

    private void validateSlotIndex(int slot) {
        if (slot < 0 || slot >= this.stacks.size()) {
            throw new RuntimeException("Slot " + slot + " not in valid range - [0," + this.stacks.size() + ")");
        }
    }

}
