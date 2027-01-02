package com.skd.commontoolkit.network;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.HashMap;
import java.util.Map;

import com.google.common.base.Preconditions;

import com.skd.commontoolkit.CommonToolkit;
import net.minecraft.client.Minecraft;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkProtocol;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

public class PayloadHelper {

    /**
     * The single SimpleChannel used by every payload registered through {@link #registerPayload}.
     */
    public static final SimpleChannel CHANNEL = ChannelBuilder.named(CommonToolkit.loc("main"))
        .networkProtocolVersion(1)
        .simpleChannel();

    private static final Map<CustomPacketPayload.Type<?>, PayloadProvider<?>> ALL_PROVIDERS = new HashMap<>();
    private static boolean locked = false;
    private static int nextId = 0;

    /**
     * Registers a payload using {@link PayloadProvider}.
     *
     * @param prov An instance of the payload provider.
     */
    public static <T extends CustomPacketPayload> void registerPayload(PayloadProvider<T> prov) {
        Preconditions.checkNotNull(prov);
        synchronized (ALL_PROVIDERS) {
            if (locked) throw new UnsupportedOperationException("Attempted to register a payload provider after registration has finished.");
            if (ALL_PROVIDERS.containsKey(prov.getType())) throw new UnsupportedOperationException("Attempted to register payload provider with duplicate ID: " + prov.getType().id());
            ALL_PROVIDERS.put(prov.getType(), prov);
        }
    }

    /**
     * Binds every staged provider to the {@link #CHANNEL SimpleChannel}. Forge has no
     * {@code RegisterPayloadHandlersEvent}, so this is called at the end of common setup instead.
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void registerProviders() {
        synchronized (ALL_PROVIDERS) {
            for (PayloadProvider prov : ALL_PROVIDERS.values()) {
                registerProvider(prov, nextId++);
            }
            locked = true;
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static <T extends CustomPacketPayload> void registerProvider(PayloadProvider<T> prov, int id) {
        Class<T> messageClass = (Class<T>) messageClass(prov);
        var builder = CHANNEL.messageBuilder(messageClass, id, NetworkProtocol.PLAY)
            .codec((StreamCodec<RegistryFriendlyByteBuf, T>) prov.getCodec())
            .direction(prov.getFlow().orElse(PacketFlow.CLIENTBOUND));
        HandlerThread thread = prov.getHandlerThread();
        if (thread == HandlerThread.NETWORK) {
            builder.consumerNetworkThread((java.util.function.BiConsumer<T, CustomPayloadEvent.Context>) (msg, ctx) -> handle(prov, msg, new SimpleContext(ctx)));
        }
        else {
            builder.consumerMainThread((msg, ctx) -> handle(prov, msg, new SimpleContext(ctx)));
        }
        builder.add();
    }

    private static <T extends CustomPacketPayload> void handle(PayloadProvider<T> prov, T payload, IPayloadContext ctx) {
        if (prov.getFlow().isPresent() && prov.getFlow().get() != ctx.flow()) {
            CommonToolkit.LOGGER.error("Received a payload {} on the incorrect side.", payload.type().id());
            return;
        }
        if (!prov.getSupportedProtocols().contains(ctx.protocol())) {
            CommonToolkit.LOGGER.error("Received a payload {} on the incorrect protocol.", payload.type().id());
            return;
        }
        if (prov.getHandlerThread() == HandlerThread.MAIN && !(ctx instanceof MainThreadContext)) {
            ctx.enqueueWork(() -> prov.handle(payload, ctx));
        }
        else {
            prov.handle(payload, ctx);
        }
    }

    /**
     * Sends a payload to every connected player.
     */
    public static void sendToAll(CustomPacketPayload payload) {
        CHANNEL.send(payload, PacketDistributor.ALL.noArg());
    }

    /**
     * Sends a payload to a single player.
     */
    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
    }

    /**
     * Sends a payload to the server.
     */
    public static void sendToServer(CustomPacketPayload payload) {
        CHANNEL.send(payload, PacketDistributor.SERVER.noArg());
    }

    /**
     * Infers the concrete payload class from the provider's generic interface parameter, since
     * Forge's SimpleChannel identifies messages by class.
     */
    private static Class<?> messageClass(PayloadProvider<?> prov) {
        for (Type iface : prov.getClass().getGenericInterfaces()) {
            if (iface instanceof ParameterizedType pt && pt.getRawType() == PayloadProvider.class) {
                Type arg = pt.getActualTypeArguments()[0];
                if (arg instanceof Class<?> c) return c;
                if (arg instanceof ParameterizedType p && p.getRawType() instanceof Class<?> c) return c;
                if (arg instanceof WildcardType w && w.getUpperBounds()[0] instanceof Class<?> c) return c;
            }
        }
        throw new IllegalStateException("Cannot determine the payload class for " + prov.getClass());
    }

    private static class SimpleContext implements IPayloadContext, MainThreadContext {

        private final CustomPayloadEvent.Context context;

        private SimpleContext(CustomPayloadEvent.Context context) {
            this.context = context;
        }

        @Override
        public PacketFlow flow() {
            return this.context.isClientSide() ? PacketFlow.CLIENTBOUND : PacketFlow.SERVERBOUND;
        }

        @Override
        public ConnectionProtocol protocol() {
            return this.context.getConnection().getProtocol();
        }

        @Override
        public Player player() {
            if (this.context.isServerSide()) {
                return this.context.getSender();
            }
            return Minecraft.getInstance().player;
        }

        @Override
        public void enqueueWork(Runnable work) {
            this.context.enqueueWork(work);
        }
    }

    /** Marker used to avoid double-enqueuing handlers registered with {@code consumerMainThread}. */
    private interface MainThreadContext {}
}
