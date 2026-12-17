package com.skd.commontoolkit.network;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.entity.player.Player;

/**
 * Portable replacement for NeoForge's {@code IPayloadContext}, backed by Fabric's networking contexts.
 */
public interface IPayloadContext {

    Player player();

    RegistryAccess registryAccess();

    PacketFlow flow();

    ConnectionProtocol protocol();

    void enqueueWork(Runnable work);

}
