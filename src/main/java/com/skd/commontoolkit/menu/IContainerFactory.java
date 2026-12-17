package com.skd.commontoolkit.menu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Local equivalent of NeoForge's {@code IContainerFactory}.
 * <p>
 * Note: Fabric's {@code MenuType} cannot read extra data from the opening packet on its own; use
 * {@code ExtendedScreenHandlerType} for menus that actually need extra data.
 */
@FunctionalInterface
public interface IContainerFactory<T extends AbstractContainerMenu> {

    T create(int id, Inventory inv, RegistryFriendlyByteBuf buf);

}
