package com.custommusic.kits;

import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.config.ModConfig.Kit;
import com.custommusic.config.ModConfig.KitSlot;
import com.custommusic.island.Island;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;

import java.util.ArrayList;
import java.util.List;

/** Saves the inventory as a named kit and later puts the items back with ordinary slot clicks. */
public final class Kits {
    private static Kit running;
    private static int wait, moves;

    /** What happened the last time, shown in the menu. */
    public static final List<String> report = new ArrayList<>();
    public static String reportKit = "";

    private Kits() {}

    private static ItemStack stack(MinecraftClient mc, int slot) {
        return mc.player.getInventory().getStack(slot);
    }

    private static String signature(ItemStack s) {
        StringBuilder sig = new StringBuilder(Registries.ITEM.getId(s.getItem()).toString());
        List<String> extra = new ArrayList<>();
        var ench = s.getEnchantments();
        for (var e : ench.getEnchantments()) extra.add(e.getIdAsString() + "=" + ench.getLevel(e));
        var potion = s.get(DataComponentTypes.POTION_CONTENTS);
        if (potion != null && potion.potion().isPresent()) extra.add(potion.potion().get().getIdAsString());
        extra.sort(String::compareTo);
        for (String x : extra) sig.append('|').append(x);
        sig.append('|').append(s.getName().getString());
        return sig.toString();
    }

    private static KitPlanner.Item item(ItemStack s) {
        if (s.isEmpty()) return null;
        return new KitPlanner.Item(Registries.ITEM.getId(s.getItem()).toString(), signature(s),
                s.getCount(), s.getMaxCount());
    }

    private static KitPlanner.Item[] snapshot(MinecraftClient mc) {
        KitPlanner.Item[] inv = new KitPlanner.Item[KitPlanner.SIZE];
        for (int i = 0; i < inv.length; i++) inv[i] = item(stack(mc, i));
        return inv;
    }

    /** Stores the current inventory into the kit. */
    public static int save(Kit kit) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return 0;
        kit.slots = new ArrayList<>();
        for (int i = 0; i < KitPlanner.SIZE; i++) {
            ItemStack s = stack(mc, i);
            if (s.isEmpty()) continue;
            KitSlot k = new KitSlot();
            k.slot = i;
            k.id = Registries.ITEM.getId(s.getItem()).toString();
            k.sig = signature(s);
            k.name = s.getName().getString();
            k.count = s.getCount();
            kit.slots.add(k);
        }
        ModConfig.save();
        return kit.slots.size();
    }

    private static List<KitPlanner.Want> wants(Kit kit) {
        List<KitPlanner.Want> out = new ArrayList<>();
        for (KitSlot k : kit.slots) out.add(new KitPlanner.Want(k.slot, k.id, k.sig, k.count, k.name));
        return out;
    }

    public static List<String> missing(Kit kit) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return new ArrayList<>();
        return KitPlanner.missing(snapshot(mc), wants(kit), Lang.isRu());
    }

    public static boolean busy() { return running != null; }

    public static void arrange(Kit kit) {
        MinecraftClient mc = MinecraftClient.getInstance();
        report.clear();
        reportKit = kit.name;
        String problem = problem(mc);
        if (problem != null) {
            report.add(problem);
            return;
        }
        running = kit;
        moves = 0;
        wait = 0;
    }

    private static String problem(MinecraftClient mc) {
        boolean ru = Lang.isRu();
        var p = mc.player;
        if (p == null || mc.interactionManager == null) return ru ? "Зайди в мир" : "Join a world first";
        if (p.currentScreenHandler != p.playerScreenHandler) return ru ? "Сначала закрой сундук" : "Close the container first";
        if (p.isSpectator() || p.isCreative()) return ru ? "Работает только в выживании" : "Survival mode only";
        if (!p.currentScreenHandler.getCursorStack().isEmpty()) return ru ? "Убери предмет с курсора" : "Cursor is not empty";
        return null;
    }

    /** Index in the player's own screen: armour 5-8, main 9-35, hotbar 36-44, off hand 45. */
    private static int screenSlot(int inv) {
        if (inv < 9) return 36 + inv;
        if (inv < 36) return inv;
        if (inv == 40) return 45;
        return 8 - (inv - 36); // 36 = feet -> 8, 39 = head -> 5
    }

    public static void tick(MinecraftClient mc) {
        if (running == null) return;
        if (wait-- > 0) return;
        wait = 1; // one move every second tick
        String problem = problem(mc);
        if (problem != null) {
            report.add(problem);
            running = null;
            return;
        }
        KitPlanner.Item[] inv = snapshot(mc);
        var handler = mc.player.playerScreenHandler;
        List<KitPlanner.Click> move = KitPlanner.nextMove(inv, wants(running), (it, slot) -> {
            if (slot < 36 || slot == 40) return true;
            // Armour slots only take items the game allows there.
            for (int i = 0; i < KitPlanner.SIZE; i++) {
                if (inv[i] == it) return handler.getSlot(screenSlot(slot)).canInsert(stack(mc, i));
            }
            return false;
        });
        if (move == null || ++moves > 120) {
            finish(mc);
            return;
        }
        for (KitPlanner.Click click : move) {
            mc.interactionManager.clickSlot(handler.syncId, screenSlot(click.slot()), click.button(),
                    SlotActionType.PICKUP, mc.player);
        }
    }

    private static void finish(MinecraftClient mc) {
        Kit kit = running;
        running = null;
        report.addAll(KitPlanner.missing(snapshot(mc), wants(kit), Lang.isRu()));
        boolean ru = Lang.isRu();
        Island.push(new Island.Note("▦", (ru ? "Набор: " : "Kit: ") + kit.name,
                report.isEmpty() ? (ru ? "Всё на месте" : "Everything in place")
                        : (ru ? "Не хватает: " : "Missing: ") + report.size(),
                report.isEmpty() ? 0xFF5CFF6A : 0xFFFFB347, 2600));
    }
}
