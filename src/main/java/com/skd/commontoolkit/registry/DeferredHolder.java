package com.skd.commontoolkit.registry;

import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * Lightweight, eagerly-resolved replacement for NeoForge's {@code DeferredHolder}.
 */
public class DeferredHolder<R, T extends R> implements Supplier<T> {

    private final ResourceKey<? extends Registry<R>> registryKey;
    private final Identifier id;
    private T value;

    protected DeferredHolder(ResourceKey<? extends Registry<R>> registryKey, Identifier id) {
        this.registryKey = registryKey;
        this.id = id;
    }

    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<? extends Registry<R>> registryKey, Identifier id) {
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

    public Identifier getId() {
        return this.id;
    }

    public ResourceKey<? extends Registry<R>> getRegistryKey() {
        return this.registryKey;
    }

}
