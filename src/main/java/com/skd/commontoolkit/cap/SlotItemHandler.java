package com.skd.commontoolkit.cap;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Local equivalent of NeoForge's {@code SlotItemHandler}, backed by {@link IItemHandler}.
 */
public class SlotItemHandler extends Slot {

    private final IItemHandler itemHandler;
    protected final int index;

    public SlotItemHandler(IItemHandler itemHandler, int index, int xPosition, int yPosition) {
        super(new EmptyContainer(), index, xPosition, yPosition);
        this.itemHandler = itemHandler;
        this.index = index;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return this.itemHandler.isItemValid(this.index, stack);
    }

    @Override
    public ItemStack getItem() {
        return this.itemHandler.getStackInSlot(this.index);
    }

    @Override
    public void set(ItemStack stack) {
        this.itemHandler.extractItem(this.index, Integer.MAX_VALUE, false);
        if (!stack.isEmpty()) {
            this.itemHandler.insertItem(this.index, stack, false);
        }
    }

    @Override
    public ItemStack remove(int amount) {
        return this.itemHandler.extractItem(this.index, amount, false);
    }

    public IItemHandler getItemHandler() {
        return this.itemHandler;
    }

    /**
     * Placeholder container required by the {@link Slot} superclass; all meaningful operations are delegated.
     */
    private static class EmptyContainer implements net.minecraft.world.Container {

        @Override
        public int getContainerSize() {
            return 0;
        }

        @Override
        public boolean isEmpty() {
            return true;
        }

        @Override
        public ItemStack getItem(int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int index, int count) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public void setItem(int index, ItemStack stack) {}

        @Override
        public void setChanged() {}

        @Override
        public boolean stillValid(net.minecraft.world.entity.player.Player player) {
            return true;
        }

        @Override
        public void clearContent() {}
    }

}
