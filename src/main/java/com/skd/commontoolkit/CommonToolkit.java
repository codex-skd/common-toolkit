package com.skd.commontoolkit;

import java.util.HashMap;

import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

import com.skd.commontoolkit.color.GradientColor;
import com.skd.commontoolkit.commands.CommonToolkitCommand;
import com.skd.commontoolkit.datagen.FieldOrderingFactory;
import com.skd.commontoolkit.datagen.RegisterFieldOrderingsEvent;
import com.skd.commontoolkit.dynreg.DynRegPayloads;
import com.skd.commontoolkit.dynreg.TagSyncPayload;
import com.skd.commontoolkit.events.ResourceReloadListener;
import com.skd.commontoolkit.network.PayloadHelper;
import com.skd.commontoolkit.payloads.ButtonClickPayload;
import com.skd.commontoolkit.systems.gear.GearSetRegistry;
import com.skd.commontoolkit.systems.mixes.MixRegistry;
import com.skd.commontoolkit.tabs.TabFillingRegistry;
import com.skd.commontoolkit.util.CommonToolkitTaskQueue;
import com.skd.commontoolkit.util.CommonToolkitUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;

@SuppressWarnings("deprecation")
public class CommonToolkit implements ModInitializer {

    public static final String MODID = "common_toolkit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    private static MinecraftServer currentServer;

    @Override
    public void onInitialize() {
        TextColor.NAMED_COLORS = new HashMap<>(TextColor.NAMED_COLORS);
        CommonToolkitConfig.load();

        PayloadHelper.registerPayload(new ButtonClickPayload.Provider());
        PayloadHelper.registerPayload(new DynRegPayloads.Start.Provider());
        PayloadHelper.registerPayload(new DynRegPayloads.Content.Provider<>());
        PayloadHelper.registerPayload(new DynRegPayloads.End.Provider());
        PayloadHelper.registerPayload(new TagSyncPayload.Provider());
        PayloadHelper.registerProviders();

        CommonToolkitUtil.registerCustomColor(GradientColor.RAINBOW);
        GearSetRegistry.INSTANCE.registerToBus();
        MixRegistry.INSTANCE.registerToBus();

        RegisterFieldOrderingsEvent.EVENT.register(CommonToolkit::registerFieldOrderings);
        CommonToolkitTaskQueue.Impl.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> CommonToolkitCommand.register(dispatcher, buildContext));
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new ResourceReloadListener(EnvType.SERVER, "resource_reload_event"));

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            currentServer = server;
            MixRegistry.applyMixes();
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> currentServer = server);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> currentServer = null);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> currentServer = null);
    }

    public static void registerFieldOrderings(RegisterFieldOrderingsEvent e) {
        e.register(FieldOrderingFactory.forType(MixRegistry.INSTANCE.getId(), b -> b.put("mix_type", 0)));
    }

    /**
     * @return The currently running server, or {@code null} on the client before a connection is established.
     */
    public static MinecraftServer getCurrentServer() {
        return currentServer;
    }

    /**
     * @return The registry lookup of the current side, or {@code null} if none is available yet.
     */
    public static HolderLookup.Provider currentRegistries() {
        if (currentServer != null) {
            return currentServer.registryAccess();
        }
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            return CommonToolkitClient.currentRegistries();
        }
        return null;
    }

    public static ResourceLocation loc(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

}
