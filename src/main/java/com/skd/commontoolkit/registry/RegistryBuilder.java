package com.skd.commontoolkit.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;

/**
 * Lightweight replacement for NeoForge's {@code RegistryBuilder}, backed by Fabric's registry builder.
 */
public class RegistryBuilder<T> {

    private final ResourceKey<? extends Registry<T>> key;

    public RegistryBuilder(ResourceKey<? extends Registry<T>> key) {
        this.key = key;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public Registry<T> create() {
        return FabricRegistryBuilder.createSimple((ResourceKey) this.key).buildAndRegister();
    }

}
