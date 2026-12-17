package com.skd.commontoolkit.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Lightweight, eagerly-resolved replacement for NeoForge's {@code DeferredItem}.
 */
public class DeferredItem<T extends Item> extends DeferredHolder<Item, T> {

    protected DeferredItem(ResourceLocation id) {
        super(net.minecraft.core.registries.Registries.ITEM, id);
    }

    public static <T extends Item> DeferredItem<T> createItem(ResourceLocation id) {
        return new DeferredItem<>(id);
    }

}
