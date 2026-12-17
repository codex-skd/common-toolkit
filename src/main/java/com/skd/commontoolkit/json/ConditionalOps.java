package com.skd.commontoolkit.json;

import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;

import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.core.HolderLookup;

/**
 * Portable replacement for NeoForge's {@code ConditionalOps}.
 * <p>
 * Wraps the serialization ops used to decode an entry and evaluates Fabric resource conditions attached to that entry.
 */
public final class ConditionalOps {

    /** Condition keys understood by this loader and by Fabric's resource condition system. */
    private static final List<String> CONDITION_KEYS = List.of(ResourceConditions.CONDITIONS_KEY, "conditions");

    private final DynamicOps<JsonElement> delegate;
    private final HolderLookup.Provider registries;

    private ConditionalOps(DynamicOps<JsonElement> delegate, HolderLookup.Provider registries) {
        this.delegate = delegate;
        this.registries = registries;
    }

    /**
     * Creates condition-aware ops for the given registry lookup (which may be {@code null}).
     */
    public static ConditionalOps create(HolderLookup.Provider registries) {
        DynamicOps<JsonElement> base = registries == null ? JsonOps.INSTANCE : registries.createSerializationContext(JsonOps.INSTANCE);
        return new ConditionalOps(base, registries);
    }

    /**
     * @return The underlying serialization ops.
     */
    public DynamicOps<JsonElement> ops() {
        return this.delegate;
    }

    /**
     * Evaluates every condition attached to the given JSON object. Missing conditions are treated as a match.
     */
    public boolean matches(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return true;
        }
        JsonObject obj = element.getAsJsonObject();
        for (String key : CONDITION_KEYS) {
            JsonElement conditions = obj.get(key);
            if (conditions != null && !conditions.isJsonNull()) {
                List<ResourceCondition> parsed = ResourceCondition.LIST_CODEC.parse(this.delegate, conditions).result()
                    .orElseGet(List::of);
                for (ResourceCondition condition : parsed) {
                    if (this.registries == null || !condition.test(this.registries)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Returns a copy of the given JSON object with condition keys removed, so codecs never see them.
     */
    public static JsonElement withoutConditions(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return element;
        }
        JsonObject copy = element.getAsJsonObject().deepCopy();
        for (String key : CONDITION_KEYS) {
            copy.remove(key);
        }
        return copy;
    }

}
