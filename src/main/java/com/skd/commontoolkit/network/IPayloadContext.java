package com.skd.commontoolkit.network;

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.entity.player.Player;

/**
 * Network context passed to payload handlers. On Forge this wraps
 * {@link net.minecraftforge.event.network.CustomPayloadEvent.Context}.
 */
public interface IPayloadContext {

    /**
     * @return The direction this payload travelled.
     */
    PacketFlow flow();

    /**
     * @return The connection protocol this payload was received on.
     */
    ConnectionProtocol protocol();

    /**
     * @return The player involved in this exchange, or null when unavailable.
     */
    Player player();

    /**
     * Schedules work to run on the appropriate main thread.
     */
    void enqueueWork(Runnable work);
}
