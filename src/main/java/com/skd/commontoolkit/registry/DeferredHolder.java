package com.skd.commontoolkit.registry;

import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Lightweight, eagerly-resolved replacement for NeoForge's {@code DeferredHolder}.
 */
public class DeferredHolder<R, T extends R> implements Supplier<T> {

    private final ResourceKey<? extends Registry<R>> registryKey;
    private final ResourceLocation id;
    private T value;

    protected DeferredHolder(ResourceKey<? extends Registry<R>> registryKey, ResourceLocation id) {
        this.registryKey = registryKey;
        this.id = id;
    }

    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<? extends Registry<R>> registryKey, ResourceLocation id) {
        return new DeferredHolder<>(registryKey, id);
    }

    public void set(T value) {
        this.value = value;
    }

    @Override
    public T get() {
        return this.value;
    }

    public T value() {
        return this.value;
    }

    public ResourceLocation getId() {
        return this.id;
    }

    public ResourceKey<? extends Registry<R>> getRegistryKey() {
        return this.registryKey;
    }

}
