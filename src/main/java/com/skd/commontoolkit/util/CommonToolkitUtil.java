package com.skd.commontoolkit.util;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.common.collect.ImmutableList;

import com.skd.commontoolkit.CommonToolkit;
import com.skd.commontoolkit.color.GradientColor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ItemLike;

/**
 * Collection of misc util stuff.
 */
@SuppressWarnings("deprecation")
public class CommonToolkitUtil {

    /**
     * Returns an ArrayList (non-fixed) with the provided elements.
     */
    @SafeVarargs
    public static <T> List<T> asList(T... objs) {
        ArrayList<T> list = new ArrayList<>();
        for (T t : objs)
            list.add(t);
        return list;
    }

    /**
     * Creates an ItemStack out of an appropriate stack-like object.<br>
     * An {@link ItemLike} returns a new itemstack with a size of 1.<br>
     * An {@link ItemStack} will return itself.
     *
     * @param thing An {@link ItemLike} or {@link ItemStack}
     * @return An ItemStack representing <code>thing</code>.
     * @throws IllegalArgumentException if <code>thing</code> is not a valid type.
     */
    public static ItemStack makeStack(Object thing) {
        if (thing instanceof ItemStack stack) return stack;
        if (thing instanceof ItemLike il) return new ItemStack(il);
        if (thing instanceof Holder h) return makeStack(h.value());
        throw new IllegalArgumentException("Attempted to create an ItemStack from something that cannot be converted: " + thing);
    }

    public static ItemStack[] toStackArray(Object... args) {
        ItemStack[] out = new ItemStack[args.length];
        for (int i = 0; i < args.length; i++)
            out[i] = makeStack(args[i]);
        return out;
    }

    /**
     * Returns a mutable version of the passed list.
     * If the list is already mutable, the list is returned.
     */
    public static <T> List<T> toMutable(List<T> list) {
        if (list instanceof ImmutableList) {
            list = new ArrayList<>(list);
        }
        return list;
    }

    /**
     * Attempt to break a block as this player.
     *
     * @param player The player breaking the block.
     * @param pos    The location of the block to break.
     * @return If a block was successfully broken.
     * @deprecated Use {@link ServerPlayerGameMode#destroyBlock(BlockPos)} instead.
     */
    @Deprecated(forRemoval = true, since = "9.9.1")
    public static boolean tryHarvestBlock(ServerPlayer player, BlockPos pos) {
        return player.gameMode.destroyBlock(pos);
    }

    /**
     * Adds a component to the lore tag of an itemstack.
     *
     * @param stack The ItemStack to append lore to.
     * @param lore  The actual lore.
     */
    public static void addLore(ItemStack stack, Component lore) {
        ItemLore comp = stack.get(DataComponents.LORE);
        stack.set(DataComponents.LORE, comp.withLineAdded(lore));
    }

    /**
     * Ensures the named-color lookup used by {@link TextColor} is mutable.
     * Forge applies the access transformer at runtime, so reflection is used here to
     * keep this code compilable against the untransformed Minecraft classes.
     */
    @SuppressWarnings("unchecked")
    public static void prepareNamedColors() {
        try {
            Field field = TextColor.class.getDeclaredField("NAMED_COLORS");
            field.setAccessible(true);
            Map<String, TextColor> colors = (Map<String, TextColor>) field.get(null);
            field.set(null, new HashMap<>(colors));
        }
        catch (ReflectiveOperationException ex) {
            CommonToolkit.LOGGER.error("Failed to prepare named colors", ex);
        }
    }

    /**
     * Used to register a custom named color.
     * Should be called during common setup from within an enqueue work call.
     * This is not required for any static color values, because they can be represented as a hex int.
     * <p>
     * {@link TextColor} is final on Forge, so only a snapshot of the gradient can be registered.
     */
    @SuppressWarnings("unchecked")
    public static <T extends GradientColor> void registerCustomColor(T color) {
        try {
            Constructor<TextColor> ctor = TextColor.class.getDeclaredConstructor(int.class, String.class);
            ctor.setAccessible(true);
            TextColor textColor = ctor.newInstance(color.getValue(), color.serialize());
            Field field = TextColor.class.getDeclaredField("NAMED_COLORS");
            field.setAccessible(true);
            ((Map<String, TextColor>) field.get(null)).put(color.serialize(), textColor);
        }
        catch (ReflectiveOperationException ex) {
            CommonToolkit.LOGGER.error("Failed to register custom color {}", color.serialize(), ex);
        }
    }

}
