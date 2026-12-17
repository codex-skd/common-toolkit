package com.skd.commontoolkit.registry;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/**
 * Lightweight, eagerly-resolved replacement for NeoForge's {@code DeferredItem}.
 */
public class DeferredItem<T extends Item> extends DeferredHolder<Item, T> {

    protected DeferredItem(Identifier id) {
        super(net.minecraft.core.registries.Registries.ITEM, id);
    }

    public static <T extends Item> DeferredItem<T> createItem(Identifier id) {
        return new DeferredItem<>(id);
    }

}
