package com.skd.commontoolkit.menu;

import java.util.function.Predicate;

import com.google.common.base.Predicates;

import com.skd.commontoolkit.cap.InternalItemHandler;
import com.skd.commontoolkit.cap.SlotItemHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Extension of {@link SlotItemHandler} which takes a filter on what may enter the slot.
 */
public class FilteredSlot extends SlotItemHandler {

    protected final InternalItemHandler handler;
    protected final Predicate<ItemStack> filter;
    protected final int index;

    /**
     * Creates a new filtered slot
     *
     * @param handler The backing item handler
     * @param index   The slot index
     * @param x       The x coordinate
     * @param y       The y coordinate
     * @param filter  A filter controlling what items may be placed in the slot by a player
     */
    public FilteredSlot(InternalItemHandler handler, int index, int x, int y, Predicate<ItemStack> filter) {
        super(handler, index, x, y);
        this.handler = handler;
        this.filter = filter;
        this.index = index;
    }

    public FilteredSlot(InternalItemHandler handler, int index, int x, int y) {
        this(handler, index, x, y, Predicates.alwaysTrue());
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return this.filter.test(stack);
    }

    /**
     * Overridden to bypass any restrictive {@code extractItem} overrides on {@link InternalItemHandler}
     * subclasses — the parent's default uses the public {@code extractItem}, which would fail for slots
     * the menu considers valid but that mod automation would reject.
     */
    @Override
    public boolean mayPickup(Player playerIn) {
        return !this.handler.extractItemInternal(this.index, 1, true).isEmpty();
    }

    @Override
    public ItemStack remove(int amount) {
        return this.handler.extractItemInternal(this.index, amount, false);
    }

}
