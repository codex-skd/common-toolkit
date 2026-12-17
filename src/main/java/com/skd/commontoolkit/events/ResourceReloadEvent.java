package com.skd.commontoolkit.events;

import com.skd.commontoolkit.config.Configuration;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * This event is fired whenever client or server resources are reloaded.
 * It can be used to subscribe to both types without needing register sided handlers, which is useful for reloading {@link Configuration} files.
 * <p>
 * Consumers of this event should not rely on its timing with respect to other {@link PreparableReloadListener}s.
 */
public class ResourceReloadEvent {

    /**
     * Fabric callback for resource reload notifications.
     */
    @FunctionalInterface
    public interface Listener {
        void onResourceReload(ResourceReloadEvent event);
    }

    public static final Event<Listener> EVENT = EventFactory.createArrayBacked(Listener.class, listeners -> event -> {
        for (Listener listener : listeners) {
            listener.onResourceReload(event);
        }
    });

    protected final ResourceManager resourceManager;
    protected final EnvType side;

    public ResourceReloadEvent(ResourceManager resourceManager, EnvType side) {
        this.resourceManager = resourceManager;
        this.side = side;
    }

    public ResourceManager getResourceManager() {
        return this.resourceManager;
    }

    public EnvType getSide() {
        return this.side;
    }

}
