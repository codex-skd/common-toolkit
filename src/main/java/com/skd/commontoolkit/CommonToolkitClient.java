package com.skd.commontoolkit;

import org.jetbrains.annotations.Nullable;

import com.skd.commontoolkit.events.ResourceReloadListener;
import com.skd.commontoolkit.network.ClientPayloadHelper;
import com.skd.commontoolkit.util.SpecialTooltipItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeManager;

public class CommonToolkitClient implements ClientModInitializer {

    public static long ticks = 0;
    private static int scrollIdx = 0;
    private static ItemStack currentTooltipItem = ItemStack.EMPTY;
    private static long tooltipTick = 0;

    @Override
    public void onInitializeClient() {
        ClientPayloadHelper.registerReceivers();
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES)
            .registerReloadListener(new ResourceReloadListener(EnvType.CLIENT, "client_reload_event"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> ticks++);
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipFlag, lines) -> {
            currentTooltipItem = stack;
            tooltipTick = CommonToolkitClient.ticks;
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            ScreenMouseEvents.allowMouseScroll(screen).register((activeScreen, mouseX, mouseY, scrollDeltaX, scrollDeltaY) -> {
                if (currentTooltipItem.getItem() instanceof SpecialTooltipItem && tooltipTick == CommonToolkitClient.ticks && Minecraft.getInstance().hasShiftDown()) {
                    scrollIdx += scrollDeltaY < 0 ? 1 : -1;
                    return false;
                }
                return true;
            });
        });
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

    /**
     * @return The registry lookup of the connected client, or {@code null} when not in a world.
     */
    @Nullable
    public static HolderLookup.Provider currentRegistries() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return null;
        }
        ClientLevel level = mc.level;
        return level == null ? null : level.registryAccess();
    }

    public static int getTooltipScrollIndex() {
        return scrollIdx;
    }

    public static int getTooltipScrollIndex(int size) {
        return Math.floorMod(scrollIdx, size);
    }

}
