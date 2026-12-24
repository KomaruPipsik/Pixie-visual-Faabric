package com.custommusic.helpers;

import com.custommusic.platform.Platform;
import com.custommusic.config.ModConfig;
import com.custommusic.island.Island;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.CraftingScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

/**
 * "Sticky Shift" for inventories: while it is on, a click moves the stack across just like a
 * Shift-click, so Shift does not have to be held.
 */
public final class StickyShift {
    private static boolean toggled;
    private static Slot lastSlot;
    private static boolean dragging;

    private StickyShift() {}

    public static void register() {
        Platform.screens(screen -> {
            if (!(screen instanceof HandledScreen<?> handled) || screen instanceof CreativeInventoryScreen) return null;
            dragging = false;
            return new Platform.ScreenHooks() {
                @Override
                public boolean pressKey(int code) { return key(code); }

                @Override
                public boolean pressButton(int button) { return click(handled, button); }

                @Override
                public boolean dragMouse() { return drag(handled); }

                @Override
                public boolean releaseMouse() {
                    boolean mine = dragging;
                    dragging = false;
                    return mine;
                }

                @Override
                public void drawOver(DrawContext context) { badge(context, handled); }
            };
        });
    }

    private static boolean applies(HandledScreen<?> screen) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.shiftEnabled) return false;
        if (screen instanceof InventoryScreen) return cfg.shiftInventory;
        if (screen instanceof CraftingScreen) return cfg.shiftCrafting;
        return cfg.shiftContainers;
    }

    /** Whether a click right now would act like a Shift-click. */
    public static boolean active() {
        ModConfig cfg = ModConfig.get();
        if (!cfg.shiftEnabled) return false;
        if (cfg.shiftMode == 2) return true;
        if (cfg.shiftMode == 0) return toggled;
        var window = MinecraftClient.getInstance().getWindow();
        for (int code : cfg.shiftKeys) {
            if (code >= 0 && InputUtil.isKeyPressed(window, code)) return true;
        }
        return false;
    }

    /** Returns true when the key is one of ours and switched the mode. */
    private static boolean key(int code) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.shiftEnabled || cfg.shiftMode != 0 || !cfg.shiftKeys.contains(code)) return false;
        flip();
        return true;
    }

    private static void flip() {
        toggled = !toggled;
        Island.sound("ui.button.click", toggled ? 1.6f : 1.0f, 0.4f);
    }

    private static boolean click(HandledScreen<?> screen, int button) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.shiftEnabled) return false;
        // side buttons of the mouse can be the switching key too
        if (button >= 2 && cfg.shiftKeys.contains(-100 - button)) {
            if (cfg.shiftMode == 0) flip();
            return true;
        }
        if (!(button == 0 || button == 1 && cfg.shiftRight) || !applies(screen) || !active()) return false;
        Slot slot = screen.focusedSlot;
        // with something on the cursor the click keeps its usual meaning
        if (slot == null || !screen.getScreenHandler().getCursorStack().isEmpty() || !slot.hasStack()) return false;
        move(screen, slot, button);
        lastSlot = slot;
        dragging = true;
        return true;
    }

    /** Holding the button and sweeping over slots moves each one. */
    private static boolean drag(HandledScreen<?> screen) {
        if (!dragging) return false;
        Slot slot = screen.focusedSlot;
        if (slot != null && slot != lastSlot && slot.hasStack() && active()) move(screen, slot, 0);
        lastSlot = slot;
        return true;
    }

    private static void move(HandledScreen<?> screen, Slot slot, int button) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.interactionManager == null || mc.player == null) return;
        mc.interactionManager.clickSlot(screen.getScreenHandler().syncId, slot.id, button, SlotActionType.QUICK_MOVE, mc.player);
    }

    private static void badge(DrawContext c, HandledScreen<?> screen) {
        if (!applies(screen) || !active()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        String text = "⇧ SHIFT";
        int w = mc.textRenderer.getWidth(text) + 16;
        int x = c.getScaledWindowWidth() / 2 - w / 2;
        com.custommusic.Gfx.rrect(c, x, 4, w, 16, 8, com.custommusic.Gfx.alpha(ModConfig.get().accent(), 0xE0));
        c.drawText(mc.textRenderer, Text.literal(text), x + 8, 8, 0xFF10131A, false);
    }
}
