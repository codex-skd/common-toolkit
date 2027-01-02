package com.skd.commontoolkit;

import java.util.HashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.skd.commontoolkit.color.GradientColor;
import com.skd.commontoolkit.commands.CommonToolkitCommand;
import com.skd.commontoolkit.datagen.FieldOrderingFactory;
import com.skd.commontoolkit.datagen.RegisterFieldOrderingsEvent;
import com.skd.commontoolkit.dynreg.DynRegPayloads;
import com.skd.commontoolkit.dynreg.TagSyncPayload;
import com.skd.commontoolkit.dynreg.tag.DynamicTagManager;
import com.skd.commontoolkit.events.ResourceReloadEvent;
import com.skd.commontoolkit.network.PayloadHelper;
import com.skd.commontoolkit.payloads.ButtonClickPayload;
import com.skd.commontoolkit.systems.gear.GearSetRegistry;
import com.skd.commontoolkit.systems.mixes.MixRegistry;
import com.skd.commontoolkit.tabs.TabFillingRegistry;
import com.skd.commontoolkit.util.CommonToolkitUtil;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.IModBusEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CommonToolkit.MODID)
@SuppressWarnings("deprecation")
public class CommonToolkit {

    public static final String MODID = "common_toolkit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public CommonToolkit(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();
        FMLCommonSetupEvent.getBus(modBusGroup).addListener(this::setup);
        IModBusEvent.getBus(modBusGroup, RegisterFieldOrderingsEvent.class).addListener(this::registerFieldOrderings);
        BuildCreativeModeTabContentsEvent.BUS.addListener(TabFillingRegistry::fillTabs);
        RegisterCommandsEvent.BUS.addListener(this::registerCommands);
        AddReloadListenerEvent.BUS.addListener(this::serverReload);
        ServerAboutToStartEvent.BUS.addListener(this::serverStart);
        TextColor.NAMED_COLORS = new HashMap<>(TextColor.NAMED_COLORS);
        CommonToolkitConfig.load();
    }

    public void setup(FMLCommonSetupEvent e) {
        PayloadHelper.registerPayload(new ButtonClickPayload.Provider());
        PayloadHelper.registerPayload(new DynRegPayloads.Start.Provider());
        PayloadHelper.registerPayload(new DynRegPayloads.Content.Provider<>());
        PayloadHelper.registerPayload(new DynRegPayloads.End.Provider());
        PayloadHelper.registerPayload(new TagSyncPayload.Provider());
        PayloadHelper.registerProviders();
        e.enqueueWork(() -> {
            CommonToolkitUtil.registerCustomColor(GradientColor.RAINBOW);
        });
        GearSetRegistry.INSTANCE.registerToBus();
        MixRegistry.INSTANCE.registerToBus();
    }

    public void registerFieldOrderings(RegisterFieldOrderingsEvent e) {
        e.register(FieldOrderingFactory.forType(MixRegistry.INSTANCE.getId(), b -> b.put("mix_type", 0)));
    }

    public void registerCommands(RegisterCommandsEvent e) {
        CommonToolkitCommand.register(e.getDispatcher(), e.getBuildContext());
    }

    public void serverReload(AddReloadListenerEvent e) {
        e.addListener((ResourceManagerReloadListener) res -> ResourceReloadEvent.BUS.post(new ResourceReloadEvent(res, LogicalSide.SERVER)));
    }

    public void serverStart(ServerAboutToStartEvent e) {
        MixRegistry.applyMixes();
    }

    public static Identifier loc(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

}
