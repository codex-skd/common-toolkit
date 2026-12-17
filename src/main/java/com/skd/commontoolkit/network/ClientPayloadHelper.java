package com.skd.commontoolkit.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/**
 * Client-side receiver registration for payloads declared through {@link PayloadHelper}.
 */
public final class ClientPayloadHelper {

    private ClientPayloadHelper() {}

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void registerReceivers() {
        for (PayloadProvider prov : PayloadHelper.getProviders().values()) {
            java.util.Optional<net.minecraft.network.protocol.PacketFlow> flow = prov.getFlow();
            if (flow.isEmpty() || flow.get() == PacketFlow.CLIENTBOUND) {
                registerReceiver(prov);
            }
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static <T extends CustomPacketPayload> void registerReceiver(PayloadProvider<T> provider) {
        ClientPlayNetworking.registerGlobalReceiver(provider.getType(), (payload, context) -> {
            IPayloadContext ctx = new ClientContext(payload, context);
            PayloadHelper.handle(provider, payload, ctx);
        });
    }

    private static class ClientContext implements IPayloadContext {

        private final ClientPlayNetworking.Context context;

        ClientContext(CustomPacketPayload payload, ClientPlayNetworking.Context context) {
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
            return PacketFlow.CLIENTBOUND;
        }

        @Override
        public ConnectionProtocol protocol() {
            return ConnectionProtocol.PLAY;
        }

        @Override
        public void enqueueWork(Runnable work) {
            this.context.client().execute(work);
        }
    }

}
