package com.skd.commontoolkit.events;

import com.skd.commontoolkit.config.Configuration;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.eventbus.api.bus.EventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;
import net.minecraftforge.fml.LogicalSide;

/**
 * This event is fired whenever client or server resources are reloaded.
 * It can be used to subscribe to both types without needing register sided handlers, which is useful for reloading {@link Configuration} files.
 * <p>
 * Consumers of this event should not rely on its timing with respect to other {@link PreparableReloadListener}s.
 */
public record ResourceReloadEvent(ResourceManager resourceManager, LogicalSide side) implements RecordEvent {

    public static final EventBus<ResourceReloadEvent> BUS = EventBus.create(ResourceReloadEvent.class);

    public ResourceManager getResourceManager() {
        return this.resourceManager;
    }

    public LogicalSide getSide() {
        return this.side;
    }

}
