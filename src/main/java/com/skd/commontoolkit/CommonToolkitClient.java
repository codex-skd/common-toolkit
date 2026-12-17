package com.skd.commontoolkit;

import org.jetbrains.annotations.Nullable;

import com.skd.commontoolkit.events.ResourceReloadEvent;
import com.skd.commontoolkit.util.SpecialTooltipItem;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = CommonToolkit.MODID)
public class CommonToolkitClient {

    public static long ticks = 0;
    private static int scrollIdx = 0;
    private static ItemStack currentTooltipItem = ItemStack.EMPTY;
    private static long tooltipTick = 0;

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        NeoForge.EVENT_BUS.addListener(CommonToolkitClient::tick);
        NeoForge.EVENT_BUS.addListener(CommonToolkitClient::tooltip);
        NeoForge.EVENT_BUS.addListener(CommonToolkitClient::scroll);
        NeoForge.EVENT_BUS.addListener(CommonToolkitClient::scroll2);
    }

    @SubscribeEvent
    public static void clientResource(AddClientReloadListenersEvent e) {
        e.addListener(CommonToolkit.loc("client_reload_event"), (ResourceManagerReloadListener) res -> NeoForge.EVENT_BUS.post(new ResourceReloadEvent(res, LogicalSide.CLIENT)));
    }

    public static float getColorTicks() {
        return (ticks + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 0.5F;
    }

    @Nullable
    public static RecipeManager getBrewingRegistry() {
        // 26.3 removed client-side PotionBrewing; brewing recipes now live in the integrated server's RecipeManager.
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return null;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        return server == null ? null : server.getRecipeManager();
    }

    public static int getTooltipScrollIndex() {
        return scrollIdx;
    }

    public static int getTooltipScrollIndex(int size) {
        return Math.floorMod(scrollIdx, size);
    }

    public static void tick(ClientTickEvent.Post e) {
        ticks++;
    }

    public static void scroll(ScreenEvent.MouseScrolled.Pre e) {
        if (currentTooltipItem.getItem() instanceof SpecialTooltipItem && tooltipTick == CommonToolkitClient.ticks && Minecraft.getInstance().hasShiftDown()) {
            scrollIdx += e.getScrollDeltaY() < 0 ? 1 : -1;
            e.setCanceled(true);
        }
    }

    public static void scroll2(InputEvent.MouseScrollingEvent e) {
        if (currentTooltipItem.getItem() instanceof SpecialTooltipItem && tooltipTick == CommonToolkitClient.ticks && Minecraft.getInstance().hasShiftDown()) {
            scrollIdx += e.getScrollDeltaY() < 0 ? 1 : -1;
            e.setCanceled(true);
        }
    }

    public static void tooltip(ItemTooltipEvent e) {
        currentTooltipItem = e.getItemStack();
        tooltipTick = CommonToolkitClient.ticks;
    }
}
