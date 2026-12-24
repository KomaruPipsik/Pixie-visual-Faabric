package com.custommusic.hud;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** Big blinking warnings: a potion about to run out, and how many totems are left. */
public final class Alerts {
    private static boolean hadTotem;

    private Alerts() {}

    public static void render(DrawContext c, MinecraftClient mc) {
        ModConfig cfg = ModConfig.get();
        if (mc.player == null || mc.options.hudHidden) return;
        int cx = c.getScaledWindowWidth() / 2, y = c.getScaledWindowHeight() - 92;
        boolean blink = System.currentTimeMillis() / 250 % 2 == 0;

        if (cfg.potionAlert) {
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                if (e.isInfinite() || e.getDuration() > 200 || e.getDuration() <= 0) continue;
                String text = e.getEffectType().value().getName().getString() + "  " + (e.getDuration() / 20 + 1)
                        + (Lang.isRu() ? " с" : " s");
                int w = mc.textRenderer.getWidth(text) + 20;
                int color = 0xFF000000 | e.getEffectType().value().getColor();
                Gfx.rrect(c, cx - w / 2, y, w, 16, 8, blink ? Gfx.alpha(color, 0xD0) : 0xB0101218);
                c.drawText(mc.textRenderer, Text.literal(text), cx - w / 2 + 10, y + 4, 0xFFFFFFFF, true);
                y -= 19;
            }
        }

        if (cfg.totemAlert) {
            int totems = 0;
            var inventory = mc.player.getInventory();
            for (int i = 0; i < inventory.size(); i++) {
                ItemStack s = inventory.getStack(i);
                if (s.isOf(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
            }
            if (totems > 0) hadTotem = true;
            if (mc.player.isDead()) hadTotem = false;
            // only once you have carried totems: warn about the last one and about none
            if (hadTotem && totems <= 1) {
                boolean none = totems == 0;
                int x = cx + 96, ty = c.getScaledWindowHeight() - 42;
                Gfx.rrect(c, x, ty, 40, 22, 8, blink ? (none ? 0xE0D8323C : 0xE0E0A030) : 0xB0101218);
                c.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), x + 3, ty + 3);
                c.drawText(mc.textRenderer, Text.literal("×" + totems), x + 22, ty + 7, 0xFFFFFFFF, true);
            }
        }
    }
}
