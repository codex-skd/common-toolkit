package com.skd.commontoolkit;

import org.jetbrains.annotations.Nullable;

import com.skd.commontoolkit.events.ResourceReloadListener;
import com.skd.commontoolkit.network.ClientPayloadHelper;
import com.skd.commontoolkit.util.SpecialTooltipItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;

public class CommonToolkitClient implements ClientModInitializer {

    public static long ticks = 0;
    private static int scrollIdx = 0;
    private static ItemStack currentTooltipItem = ItemStack.EMPTY;
    private static long tooltipTick = 0;

    @Override
    public void onInitializeClient() {
        ClientPayloadHelper.registerReceivers();
        ResourceManagerHelper.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(new ResourceReloadListener(EnvType.CLIENT, "resource_reload_event_client"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> ticks++);
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipFlag, lines) -> {
            currentTooltipItem = stack;
            tooltipTick = CommonToolkitClient.ticks;
        });
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            ScreenMouseEvents.allowMouseScroll(screen).register((activeScreen, mouseX, mouseY, scrollDeltaX, scrollDeltaY) -> {
                if (currentTooltipItem.getItem() instanceof SpecialTooltipItem && tooltipTick == CommonToolkitClient.ticks && Screen.hasShiftDown()) {
                    scrollIdx += scrollDeltaY < 0 ? 1 : -1;
                    return false;
                }
                return true;
            });
        });
    }

    public static float getColorTicks() {
        return (ticks + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)) / 0.5F;
    }

    @Nullable
    public static PotionBrewing getBrewingRegistry() {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? null : level.potionBrewing();
    }

    /**
     * @return The registry lookup of the connected client, or {@code null} when not in a world.
     */
    @Nullable
    public static HolderLookup.Provider currentRegistries() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            return level.registryAccess();
        }
        return null;
    }

    public static int getTooltipScrollIndex() {
        return scrollIdx;
    }

    public static int getTooltipScrollIndex(int size) {
        return Math.floorMod(scrollIdx, size);
    }

}
