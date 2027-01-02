package com.skd.commontoolkit.events;

import com.skd.commontoolkit.config.Configuration;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.eventbus.api.bus.EventBus;
import net.minecraftforge.eventbus.api.event.MutableEvent;
import net.minecraftforge.fml.LogicalSide;

/**
 * This event is fired whenever client or server resources are reloaded.
 * It can be used to subscribe to both types without needing register sided handlers, which is useful for reloading {@link Configuration} files.
 * <p>
 * Consumers of this event should not rely on its timing with respect to other {@link PreparableReloadListener}s.
 */
public class ResourceReloadEvent extends MutableEvent {

    public static final EventBus<ResourceReloadEvent> BUS = EventBus.create(ResourceReloadEvent.class);

    protected final ResourceManager resourceManager;
    protected final LogicalSide side;

    public ResourceReloadEvent(ResourceManager resourceManager, LogicalSide side) {
        this.resourceManager = resourceManager;
        this.side = side;
    }

    public ResourceManager getResourceManager() {
        return this.resourceManager;
    }

    public LogicalSide getSide() {
        return this.side;
    }

}
