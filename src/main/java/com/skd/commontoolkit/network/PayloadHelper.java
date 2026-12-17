package com.skd.commontoolkit.network;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.google.common.base.Preconditions;

import com.skd.commontoolkit.CommonToolkit;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

public class PayloadHelper {

    private static final Map<CustomPacketPayload.Type<?>, PayloadProvider<?>> ALL_PROVIDERS = new HashMap<>();
    private static boolean locked = false;

    /**
     * Registers a payload using {@link PayloadProvider}.
     *
     * @param channel Channel to register for.
     * @param id      The ID of the payload being registered.
     * @param prov    An instance of the payload provider.
     */
    public static <T extends CustomPacketPayload> void registerPayload(PayloadProvider<T> prov) {
        Preconditions.checkNotNull(prov);
        synchronized (ALL_PROVIDERS) {
            if (locked) {
                throw new UnsupportedOperationException("Attempted to register a payload provider after registration has finished.");
            }
            if (ALL_PROVIDERS.containsKey(prov.getType())) {
                throw new UnsupportedOperationException("Attempted to register payload provider with duplicate ID: " + prov.getType().id());
            }
            ALL_PROVIDERS.put(prov.getType(), prov);
        }
    }

    /**
     * Registers all staged payload types and server-bound receivers with Fabric's networking API.
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void registerProviders() {
        synchronized (ALL_PROVIDERS) {
            for (PayloadProvider prov : ALL_PROVIDERS.values()) {
                registerProvider(prov);
            }
            locked = true;
        }
    }

    /**
     * @return The registered payload providers, keyed by payload type.
     */
    public static Map<CustomPacketPayload.Type<?>, PayloadProvider<?>> getProviders() {
        return Collections.unmodifiableMap(ALL_PROVIDERS);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static <T extends CustomPacketPayload> void registerProvider(PayloadProvider<T> prov) {
        Optional<PacketFlow> flow = prov.getFlow();
        if (flow.isEmpty() || flow.get() == PacketFlow.SERVERBOUND) {
            PayloadTypeRegistry.serverboundPlay().register(prov.getType(), prov.getCodec());
            ServerPlayNetworking.registerGlobalReceiver(prov.getType(), (payload, context) -> {
                IPayloadContext ctx = new ServerContext((T) payload, context);
                handle((PayloadProvider<T>) prov, (T) payload, ctx);
            });
        }
        if (flow.isEmpty() || flow.get() == PacketFlow.CLIENTBOUND) {
            PayloadTypeRegistry.clientboundPlay().register(prov.getType(), prov.getCodec());
        }
    }

    /**
     * Validates and dispatches a received payload to its provider.
     */
    public static <T extends CustomPacketPayload> void handle(PayloadProvider<T> provider, T payload, IPayloadContext context) {
        Optional<PacketFlow> flow = provider.getFlow();
        if (flow.isPresent() && flow.get() != context.flow()) {
            CommonToolkit.LOGGER.error("Received a payload {} on the incorrect side.", payload.type().id());
            return;
        }

        if (!provider.getSupportedProtocols().contains(context.protocol())) {
            CommonToolkit.LOGGER.error("Received a payload {} on the incorrect protocol.", payload.type().id());
            return;
        }

        switch (context.flow()) {
            case CLIENTBOUND -> {
                switch (provider.getHandlerThread()) {
                    case MAIN -> context.enqueueWork(() -> provider.handleClient(payload, context));
                    case NETWORK -> provider.handleClient(payload, context);
                }
            }
            case SERVERBOUND -> {
                switch (provider.getHandlerThread()) {
                    case MAIN -> context.enqueueWork(() -> provider.handleServer(payload, context));
                    case NETWORK -> provider.handleServer(payload, context);
                }
            }
        }
    }

    private static class ServerContext implements IPayloadContext {

        private final CustomPacketPayload payload;
        private final ServerPlayNetworking.Context context;

        ServerContext(CustomPacketPayload payload, ServerPlayNetworking.Context context) {
            this.payload = payload;
            this.context = context;
        }

        @Override
        public Player player() {
            return this.context.player();
        }

        @Override
        public RegistryAccess registryAccess() {
            return this.context.player().registryAccess();
        }

        @Override
        public PacketFlow flow() {
            return PacketFlow.SERVERBOUND;
        }

        @Override
        public ConnectionProtocol protocol() {
            return ConnectionProtocol.PLAY;
        }

        @Override
        public void enqueueWork(Runnable work) {
            this.context.server().execute(work);
        }

        @Override
        public String toString() {
            return this.payload.type().id().toString();
        }
    }

}
