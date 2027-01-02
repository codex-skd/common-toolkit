package com.skd.commontoolkit;

import org.jetbrains.annotations.Nullable;

import com.skd.commontoolkit.events.ResourceReloadEvent;
import com.skd.commontoolkit.util.SpecialTooltipItem;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = CommonToolkit.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CommonToolkitClient {

    public static long ticks = 0;
    private static int scrollIdx = 0;
    private static ItemStack currentTooltipItem = ItemStack.EMPTY;
    private static long tooltipTick = 0;

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        TickEvent.ClientTickEvent.Post.BUS.addListener(CommonToolkitClient::tick);
        ItemTooltipEvent.BUS.addListener(CommonToolkitClient::tooltip);
        ScreenEvent.MouseScrolled.Pre.BUS.addListener((java.util.function.Predicate<ScreenEvent.MouseScrolled.Pre>) CommonToolkitClient::scroll);
        InputEvent.MouseScrollingEvent.BUS.addListener((java.util.function.Predicate<InputEvent.MouseScrollingEvent>) CommonToolkitClient::scroll2);
    }

    @SubscribeEvent
    public static void clientResource(RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((ResourceManagerReloadListener) res -> ResourceReloadEvent.BUS.post(new ResourceReloadEvent(res, LogicalSide.CLIENT)));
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

    public static void tick(TickEvent.ClientTickEvent.Post e) {
        ticks++;
    }

    public static boolean scroll(ScreenEvent.MouseScrolled.Pre e) {
        if (currentTooltipItem.getItem() instanceof SpecialTooltipItem && tooltipTick == CommonToolkitClient.ticks && Minecraft.getInstance().hasShiftDown()) {
            scrollIdx += e.getDeltaY() < 0 ? 1 : -1;
            return false;
        }
        return true;
    }

    public static boolean scroll2(InputEvent.MouseScrollingEvent e) {
        if (currentTooltipItem.getItem() instanceof SpecialTooltipItem && tooltipTick == CommonToolkitClient.ticks && Minecraft.getInstance().hasShiftDown()) {
            scrollIdx += e.getDeltaY() < 0 ? 1 : -1;
            return false;
        }
        return true;
    }

    public static void tooltip(ItemTooltipEvent e) {
        currentTooltipItem = e.getItemStack();
        tooltipTick = CommonToolkitClient.ticks;
    }
}
