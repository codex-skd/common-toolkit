package com.skd.commontoolkit.util;

import java.util.ArrayList;
import java.util.List;

import com.skd.commontoolkit.mixin.client.AbstractContainerScreenMixin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

/**
 * Implement this on a screen class to be able to call {@link #drawOnLeft(GuiGraphics, List, int)}
 * <p>
 * Applied to all screens via {@link AbstractContainerScreenMixin}.
 */
public interface DrawsOnLeft {

    /**
     * Renders a list of text as a tooltip attached to the left edge of the currently open container screen.
     * <p>
     * This method will automatically compress the text to fit in the available space between the left edge of the screen and the left edge of the game window.
     */
    default void drawOnLeft(GuiGraphics gfx, List<? extends FormattedText> list, int y) {
        if (list.isEmpty()) return;
        int xPos = __ths().leftPos - 16 - list.stream().map(__ths().font::width).max(Integer::compare).get();
        int maxWidth = 9999;
        if (xPos < 0) {
            maxWidth = __ths().leftPos - 6;
            xPos = -8;
        }

        List<Component> split = new ArrayList<>();
        int _maxWidth = maxWidth;
        list.forEach(text -> {
            Style style = text instanceof Component comp ? comp.getStyle() : Style.EMPTY;
            __ths().font.getSplitter().splitLines(text, _maxWidth, style, (splitLine, isBlank) -> split.add(toComponent(splitLine, style)));
        });

        gfx.renderComponentTooltip(__ths().font, split, xPos, y);
    }

    /**
     * Renders a list of text as a tooltip attached to the left edge of the currently open container screen.
     * <p>
     * This method will compress the text to fit in the specified maxWidth, ignoring the size of the game window.
     */
    default void drawOnLeft(GuiGraphics gfx, List<? extends FormattedText> list, int y, int maxWidth) {
        if (list.isEmpty()) {
            return;
        }

        List<Component> split = new ArrayList<>();
        list.forEach(text -> {
            Style style = text instanceof Component comp ? comp.getStyle() : Style.EMPTY;
            __ths().font.getSplitter().splitLines(text, maxWidth, style, (splitLine, isBlank) -> split.add(toComponent(splitLine, style)));
        });

        int xPos = __ths().leftPos - 16 - split.stream().map(__ths().font::width).max(Integer::compare).get();
        gfx.renderComponentTooltip(__ths().font, split, xPos, y);
    }

    private static Component toComponent(FormattedText text, Style style) {
        if (text instanceof Component comp) {
            return comp;
        }
        return Component.literal(text.getString()).withStyle(style);
    }

    default AbstractContainerScreen<?> __ths() {
        return (AbstractContainerScreen<?>) this;
    }

    public static void draw(AbstractContainerScreen<?> screen, GuiGraphics gfx, List<Component> list, int y) {
        ((DrawsOnLeft) screen).drawOnLeft(gfx, list, y);
    }

}
