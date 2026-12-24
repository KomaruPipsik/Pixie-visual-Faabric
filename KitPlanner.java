package com.custommusic.kits;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Pure logic of "put everything back where it was": looks at the inventory and returns the next
 * few mouse clicks. Has no Minecraft classes, so it can be tested on its own.
 * Slots: 0-8 hotbar, 9-35 main, 36 feet, 37 legs, 38 chest, 39 head, 40 off hand.
 */
public final class KitPlanner {
    public static final int SIZE = 41;

    /** An item stack: id of the item, signature (id + enchantments, potion, name), count, stack limit. */
    public record Item(String id, String sig, int count, int max) {}

    /** What the kit wants in one slot. */
    public record Want(int slot, String id, String sig, int count, String name) {}

    /** A click on an inventory slot: button 0 = left (all), 1 = right (one item). */
    public record Click(int slot, int button) {}

    private KitPlanner() {}

    /** 2 = exactly the saved item, 1 = same kind, 0 = something else. */
    public static int tier(Item it, Want w) {
        if (it == null || !it.id().equals(w.id())) return 0;
        return it.sig().equals(w.sig()) ? 2 : 1;
    }

    private static int order(int slot) {
        if (slot >= 36) return slot == 40 ? 1 : 0; // armour first, then off hand
        return slot < 9 ? 2 : 3;
    }

    /** Returns the clicks for one move, or null when nothing else can be improved. */
    public static List<Click> nextMove(Item[] inv, List<Want> wants, BiPredicate<Item, Integer> fits) {
        Want[] by = new Want[SIZE];
        for (Want w : wants) if (w.slot() >= 0 && w.slot() < SIZE) by[w.slot()] = w;
        List<Want> sorted = new ArrayList<>(wants);
        sorted.sort((a, b) -> order(a.slot()) != order(b.slot()) ? order(a.slot()) - order(b.slot()) : a.slot() - b.slot());

        for (int pass = 2; pass >= 1; pass--) { // exact items are placed before look-alikes
            for (Want w : sorted) {
                List<Click> move = fill(inv, by, w, pass, fits);
                if (move != null) return move;
            }
        }
        return null;
    }

    private static List<Click> fill(Item[] inv, Want[] by, Want w, int wantedTier, BiPredicate<Item, Integer> fits) {
        int t = w.slot();
        Item dst = inv[t];
        int cur = tier(dst, w);
        if (cur > wantedTier || (cur == 2 && dst.count() >= w.count())) return null;

        int best = -1, bestScore = Integer.MIN_VALUE, bestFree = 0;
        for (int k = 0; k < SIZE; k++) {
            Item src = inv[k];
            if (k == t || tier(src, w) != wantedTier || !fits.test(src, t)) continue;
            boolean merge = cur == wantedTier && dst.sig().equals(src.sig()) && dst.max() > 1
                    && dst.count() < Math.min(w.count(), dst.max());
            if (cur >= wantedTier && !merge) continue;

            // How many items may be taken from k without breaking what k itself needs.
            int free = src.count();
            Want other = by[k];
            if (other != null && tier(src, other) >= wantedTier) free = src.count() - other.count();
            if (free <= 0) continue;
            int need = w.count() - (merge ? dst.count() : 0);
            int score = (other == null ? 10000 : 0) + (free >= need ? 1000 + (200 - (free - need)) : free);
            if (score > bestScore) {
                best = k;
                bestScore = score;
                bestFree = free;
            }
        }
        if (best < 0) return null;

        Item src = inv[best];
        boolean merge = cur == wantedTier && dst.sig().equals(src.sig()) && dst.max() > 1;
        boolean partialOnly = bestFree < src.count();
        boolean split = partialOnly || (src.count() > w.count() && othersNeed(inv, by, w));

        if (merge) {
            int give = Math.min(Math.min(bestFree, src.count()), Math.min(w.count(), dst.max()) - dst.count());
            if (split) return single(best, t, give);
            return List.of(new Click(best, 0), new Click(t, 0), new Click(best, 0));
        }
        if (dst != null && (split || !fits.test(dst, best))) return stash(inv, by, t, fits);
        if (split) return single(best, t, Math.min(bestFree, w.count()));
        if (dst == null) return List.of(new Click(best, 0), new Click(t, 0));
        return List.of(new Click(best, 0), new Click(t, 0), new Click(best, 0));
    }

    /** Is the same item still missing in some other slot of the kit? */
    private static boolean othersNeed(Item[] inv, Want[] by, Want w) {
        for (Want o : by) {
            if (o == null || o == w || !o.id().equals(w.id())) continue;
            Item have = inv[o.slot()];
            if (tier(have, o) == 0 || have.count() < o.count()) return true;
        }
        return false;
    }

    private static List<Click> single(int from, int to, int n) {
        List<Click> out = new ArrayList<>();
        out.add(new Click(from, 0));
        for (int i = 0; i < n; i++) out.add(new Click(to, 1));
        out.add(new Click(from, 0));
        return out;
    }

    /** Moves whatever occupies the slot to a free place. */
    private static List<Click> stash(Item[] inv, Want[] by, int t, BiPredicate<Item, Integer> fits) {
        int free = -1;
        for (int i = 9; i < 36 && free < 0; i++) if (inv[i] == null && by[i] == null) free = i;
        for (int i = 0; i < 36 && free < 0; i++) if (inv[i] == null) free = i;
        if (free < 0) return null;
        return List.of(new Click(t, 0), new Click(free, 0));
    }

    /** Lines like "Ender pearl: 4 of 16" for everything the kit still lacks. */
    public static List<String> missing(Item[] inv, List<Want> wants, boolean ru) {
        java.util.Map<String, int[]> sum = new java.util.LinkedHashMap<>(); // {have, want, wrongVariant}
        for (Want w : wants) {
            Item it = inv[w.slot()];
            int[] s = sum.computeIfAbsent(w.name(), k -> new int[3]);
            int tier = tier(it, w);
            if (tier > 0) s[0] += Math.min(it.count(), w.count());
            s[1] += w.count();
            if (tier == 1) s[2] = 1;
        }
        List<String> out = new ArrayList<>();
        for (var e : sum.entrySet()) {
            int[] s = e.getValue();
            if (s[0] == 0) out.add((ru ? "Нет: " : "Missing: ") + e.getKey() + (s[1] > 1 ? " ×" + s[1] : ""));
            else if (s[0] < s[1]) out.add(e.getKey() + ": " + s[0] + (ru ? " из " : " of ") + s[1]);
            else if (s[2] == 1) out.add(e.getKey() + (ru ? ": другой вариант" : ": different variant"));
        }
        return out;
    }
}
