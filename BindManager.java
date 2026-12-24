package com.custommusic.binds;

import com.custommusic.Lang;
import com.custommusic.audio.MusicManager;
import com.custommusic.config.ModConfig;
import com.custommusic.hud.HudWidgets;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * User-defined key binds. Every bind has a key and a small script such as
 * "item:spear; use; wait:3; restore". Supported steps: item, slot, use, wait, restore, music, island, widget.
 */
public final class BindManager {
    public record Step(String type, String arg) {}

    private static final class Runner {
        final ModConfig.BindData bind;
        final List<Step> steps;
        int index;
        int waitTicks;
        int prevSlot = -1;
        Runner(ModConfig.BindData bind, List<Step> steps) { this.bind = bind; this.steps = steps; }
    }

    /** Binds that were triggered run one after another, so two binds on the same key become a chain. */
    private static final Deque<Runner> queue = new ArrayDeque<>();

    private BindManager() {}

    // ------------------------------------------------------------ keys

    public static String keyName(ModConfig.BindData b) {
        if (b.keyType == 0 || b.keyCode < 0) return Lang.tr("bind_none");
        InputUtil.Type type = b.keyType == 2 ? InputUtil.Type.MOUSE : InputUtil.Type.KEYSYM;
        return type.createFromCode(b.keyCode).getLocalizedText().getString();
    }

    /** Keyboard key (GLFW code), or clears the key when code < 0. */
    public static void setKey(ModConfig.BindData b, int code) {
        b.keyType = code < 0 ? 0 : 1;
        b.keyCode = code;
        ModConfig.save();
    }

    /** Mouse button (1 = right, 2 = middle, 3+ = side buttons). */
    public static void setMouseButton(ModConfig.BindData b, int button) {
        b.keyType = 2;
        b.keyCode = button;
        ModConfig.save();
    }

    /** Converts an old translation key such as "key.keyboard.r" to {type, code}. */
    public static int[] parseKey(String translationKey) {
        if (translationKey == null || translationKey.isEmpty()) return new int[]{0, -1};
        try {
            InputUtil.Key k = InputUtil.fromTranslationKey(translationKey);
            if (k.getCode() < 0) return new int[]{0, -1};
            return new int[]{k.getCategory() == InputUtil.Type.MOUSE ? 2 : 1, k.getCode()};
        } catch (Throwable e) {
            return new int[]{0, -1};
        }
    }

    private static boolean isDown(long window, ModConfig.BindData b) {
        if (b.keyType == 1 && b.keyCode >= 0) return GLFW.glfwGetKey(window, b.keyCode) == GLFW.GLFW_PRESS;
        if (b.keyType == 2 && b.keyCode >= 0) return GLFW.glfwGetMouseButton(window, b.keyCode) == GLFW.GLFW_PRESS;
        return false;
    }

    // ------------------------------------------------------------ script parsing

    /** Parses a script. On error, errorOut[0] gets a message and the steps parsed so far are returned. */
    public static List<Step> parse(String script, String[] errorOut) {
        List<Step> steps = new ArrayList<>();
        errorOut[0] = null;
        if (script == null) return steps;
        for (String raw : script.split("[;\n]")) {
            String part = raw.trim();
            if (part.isEmpty()) continue;
            int colon = part.indexOf(':');
            String type = (colon < 0 ? part : part.substring(0, colon)).trim().toLowerCase(Locale.ROOT);
            String arg = colon < 0 ? "" : part.substring(colon + 1).trim();
            boolean ok;
            switch (type) {
                case "item", "ifworn", "ifnotworn" -> ok = !arg.isEmpty();
                case "slot" -> ok = isInt(arg, 1, 9);
                case "wait" -> ok = isInt(arg, 0, 200);
                case "timer" -> ok = isInt(arg, 1, 36000);
                case "use", "restore", "island" -> ok = true;
                case "music" -> ok = List.of("play", "pause", "toggle", "next", "prev", "shuffle", "repeat")
                        .contains(arg.toLowerCase(Locale.ROOT));
                case "widget" -> ok = HudWidgets.byId(arg.toLowerCase(Locale.ROOT)) != null;
                default -> {
                    errorOut[0] = Lang.tr("err_unknown") + part;
                    return steps;
                }
            }
            if (!ok) {
                errorOut[0] = Lang.tr("err_arg") + part;
                return steps;
            }
            steps.add(new Step(type, arg));
        }
        return steps;
    }

    private static boolean isInt(String s, int min, int max) {
        try {
            int v = Integer.parseInt(s);
            return v >= min && v <= max;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // ------------------------------------------------------------ running

    public static void tick(MinecraftClient mc) {
        ModConfig cfg = ModConfig.get();
        long window = mc.getWindow().getHandle();
        for (ModConfig.BindData b : cfg.binds) {
            boolean pressed = b.enabled && mc.currentScreen == null && isDown(window, b);
            if (pressed && !b.down) trigger(mc, b);
            b.down = pressed;
        }

        Runner r = queue.peek();
        if (r == null) return;
        if (r.waitTicks > 0) {
            r.waitTicks--;
            return;
        }
        while (r.index < r.steps.size()) {
            Step st = r.steps.get(r.index++);
            if (st.type().equals("wait")) {
                r.waitTicks = Integer.parseInt(st.arg());
                if (r.waitTicks > 0) return;
                continue;
            }
            try {
                execute(mc, r, st);
            } catch (Exception e) {
                e.printStackTrace();
                r.index = r.steps.size();
            }
        }
        queue.poll(); // finished, the next bind (if any) starts on the next tick
    }

    private static void trigger(MinecraftClient mc, ModConfig.BindData b) {
        for (Runner r : queue) if (r.bind == b) return; // already queued
        String[] err = new String[1];
        List<Step> parsed = parse(b.script, err);
        if (err[0] != null || parsed.isEmpty()) return;

        // ifworn / ifnotworn are checked right now, at key press, for every bind on this key.
        // That is what makes "two binds on one key" work as a toggle instead of a chain.
        List<Step> steps = new ArrayList<>();
        for (Step st : parsed) {
            switch (st.type()) {
                case "ifworn" -> { if (!worn(mc, st.arg())) return; }
                case "ifnotworn" -> { if (worn(mc, st.arg())) return; }
                default -> steps.add(st);
            }
        }
        if (!steps.isEmpty()) queue.add(new Runner(b, steps));
    }

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    /** True if any armor slot holds an item whose id or name contains one of the "a|b" alternatives. */
    private static boolean worn(MinecraftClient mc, String alternatives) {
        if (mc.player == null) return false;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack s = mc.player.getEquippedStack(slot);
            if (s.isEmpty()) continue;
            String id = Registries.ITEM.getId(s.getItem()).getPath().toLowerCase(Locale.ROOT);
            String name = s.getName().getString().toLowerCase(Locale.ROOT);
            for (String alt : alternatives.toLowerCase(Locale.ROOT).split("\\|")) {
                String q = alt.trim();
                if (!q.isEmpty() && (id.contains(q) || name.contains(q))) return true;
            }
        }
        return false;
    }

    private static void execute(MinecraftClient mc, Runner run, Step st) {
        var player = mc.player;
        switch (st.type()) {
            case "item" -> {
                if (player == null) return;
                PlayerInventory inv = player.getInventory();
                // "a|b|c" - alternatives are tried in order, the first one found in the hotbar wins
                for (String alt : st.arg().toLowerCase(Locale.ROOT).split("\\|")) {
                    String q = alt.trim();
                    if (q.isEmpty()) continue;
                    for (int i = 0; i < 9; i++) {
                        ItemStack s = inv.getStack(i);
                        if (s.isEmpty()) continue;
                        String id = Registries.ITEM.getId(s.getItem()).getPath().toLowerCase(Locale.ROOT);
                        String name = s.getName().getString().toLowerCase(Locale.ROOT);
                        if (id.contains(q) || name.contains(q)) {
                            selectSlot(run, inv, i);
                            return;
                        }
                    }
                }
            }
            case "slot" -> {
                if (player != null) selectSlot(run, player.getInventory(), Integer.parseInt(st.arg()) - 1);
            }
            case "restore" -> {
                if (player != null && run.prevSlot >= 0) {
                    player.getInventory().setSelectedSlot(run.prevSlot);
                    run.prevSlot = -1;
                }
            }
            case "use" -> {
                if (player != null && mc.interactionManager != null) {
                    ActionResult r = mc.interactionManager.interactItem(player, Hand.MAIN_HAND);
                    if (r.isAccepted()) player.swingHand(Hand.MAIN_HAND);
                }
            }
            case "music" -> {
                switch (st.arg().toLowerCase(Locale.ROOT)) {
                    case "play", "pause", "toggle" -> MusicManager.togglePlayPause();
                    case "next" -> MusicManager.next();
                    case "prev" -> MusicManager.previous();
                    case "shuffle" -> MusicManager.toggleShuffle();
                    case "repeat" -> MusicManager.toggleRepeat();
                    default -> {}
                }
            }
            case "island" -> ModConfig.get().toggleIsland();
            case "timer" -> com.custommusic.island.Island.startTimer(Integer.parseInt(st.arg()));
            case "widget" -> {
                var w = HudWidgets.byId(st.arg().toLowerCase(Locale.ROOT));
                if (w != null) {
                    w.state().enabled = !w.state().enabled;
                    ModConfig.save();
                }
            }
            default -> {}
        }
    }

    private static void selectSlot(Runner run, PlayerInventory inv, int slot) {
        if (run.prevSlot < 0) run.prevSlot = inv.getSelectedSlot();
        inv.setSelectedSlot(slot);
    }
}
