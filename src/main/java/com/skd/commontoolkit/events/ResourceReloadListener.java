package com.skd.commontoolkit.events;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import com.skd.commontoolkit.CommonToolkit;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * Adapter that bridges Fabric's reload listener registration to {@link ResourceReloadEvent}.
 */
public class ResourceReloadListener implements IdentifiableResourceReloadListener {

    private final EnvType side;
    private final Identifier id;
    private final ResourceManagerReloadListener delegate;

    public ResourceReloadListener(EnvType side, String path) {
        this.side = side;
        this.id = CommonToolkit.loc(path);
        this.delegate = manager -> ResourceReloadEvent.EVENT.invoker().onResourceReload(new ResourceReloadEvent(manager, this.side));
    }

    @Override
    public Identifier getFabricId() {
        return this.id;
    }

    @Override
    public CompletableFuture<Void> reload(PreparableReloadListener.SharedState sharedState, Executor prepareExecutor,
        PreparableReloadListener.PreparationBarrier barrier, Executor applyExecutor) {
        return this.delegate.reload(sharedState, prepareExecutor, barrier, applyExecutor);
    }

}
