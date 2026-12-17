package com.skd.commontoolkit.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * Lightweight, eagerly-resolved replacement for NeoForge's {@code DeferredBlock}.
 */
public class DeferredBlock<T extends Block> extends DeferredHolder<Block, T> {

    protected DeferredBlock(ResourceLocation id) {
        super(net.minecraft.core.registries.Registries.BLOCK, id);
    }

    public static <T extends Block> DeferredBlock<T> createBlock(ResourceLocation id) {
        return new DeferredBlock<>(id);
    }

}
