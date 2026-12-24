package com.custommusic.waypoint;

import com.custommusic.platform.Platform;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.island.Island;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Marks in the world: a single point, a box between two corners, or a set of blocks picked one by
 * one. Each world and server keeps its own.
 */
public final class Waypoints {
    public static final int POINT = 0, AREA = 1, BLOCKS = 2;
    public static final int[] COLORS = {0xFF42D6A4, 0xFF5A9BFF, 0xFFFF8C42, 0xFFFF5E87, 0xFFB77AFF, 0xFFFFE14D, 0xFFFF4D4D, 0xFFFFFFFF};
    private static final int MAX_BLOCKS = 512;

    public static final class Mark {
        public String name = "";
        public int type;
        public int color;
        public boolean visible = true, beam = true;
        public String world = "", dim = "";
        public int x, y, z, x2, y2, z2;
        public List<int[]> blocks = new ArrayList<>();
    }

    private static final class Data {
        List<Mark> marks = new ArrayList<>();
        boolean showAll = true, through = true, labels = true, distance = true, deathMark = true;
        int range = 0;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Data data;
    private static BlockPos cornerA;
    private static boolean wasDead;

    private Waypoints() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    private static Path file() {
        return Platform.configDir().resolve("pixie_waypoints.json");
    }

    private static Data data() {
        if (data == null) {
            data = new Data();
            try {
                if (Files.exists(file())) {
                    Data read = GSON.fromJson(Files.readString(file()), Data.class);
                    if (read != null) data = read;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            if (data.marks == null) data.marks = new ArrayList<>();
            data.marks.removeIf(m -> m == null || m.name == null || m.world == null || m.dim == null);
            for (Mark m : data.marks) if (m.blocks == null) m.blocks = new ArrayList<>();
        }
        return data;
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(data()));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ------------------------------------------------------------ settings

    public static boolean showAll() { return data().showAll; }
    public static boolean through() { return data().through; }
    public static boolean labels() { return data().labels; }
    public static boolean distance() { return data().distance; }
    public static boolean deathMark() { return data().deathMark; }
    /** 0 means no limit. */
    public static int range() { return data().range; }

    public static void toggleShowAll() { data().showAll = !data().showAll; save(); }
    public static void toggleThrough() { data().through = !data().through; save(); }
    public static void toggleLabels() { data().labels = !data().labels; save(); }
    public static void toggleDistance() { data().distance = !data().distance; save(); }
    public static void toggleDeathMark() { data().deathMark = !data().deathMark; save(); }

    public static void cycleRange() {
        int[] r = {0, 100, 250, 500, 1000, 5000};
        int i = 0;
        while (i < r.length && r[i] != data().range) i++;
        data().range = r[(i + 1) % r.length];
        save();
    }

    // ------------------------------------------------------------ where we are

    public static String world() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getServer() != null) return "sp:" + mc.getServer().getSaveProperties().getLevelName();
        var server = mc.getCurrentServerEntry();
        return server != null ? "mp:" + server.address.toLowerCase(Locale.ROOT) : "other";
    }

    public static String dim() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.world == null ? "" : mc.world.getRegistryKey().getValue().getPath();
    }

    /** Marks of this world or server, in every dimension. */
    public static List<Mark> here() {
        String w = world();
        return data().marks.stream().filter(m -> m.world.equals(w)).toList();
    }

    /** The block under the crosshair, up to 256 blocks away. */
    public static BlockPos looking() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return null;
        HitResult hit = mc.player.raycast(256, 1f, false);
        return hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK ? b.getBlockPos() : null;
    }

    // ------------------------------------------------------------ changes

    private static Mark create(String name, int type, BlockPos p) {
        Mark m = new Mark();
        int n = here().size() + 1;
        m.name = name == null || name.isBlank() ? l("Mark ", "Метка ") + n : name.trim();
        m.type = type;
        m.color = (n - 1) % COLORS.length;
        m.world = world();
        m.dim = dim();
        m.x = m.x2 = p.getX();
        m.y = m.y2 = p.getY();
        m.z = m.z2 = p.getZ();
        m.beam = type == POINT;
        data().marks.add(m);
        save();
        Island.sound("entity.experience_orb.pickup", 1.4f, 0.5f);
        return m;
    }

    public static Mark addHere(String name) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player == null ? null : create(name, POINT, mc.player.getBlockPos());
    }

    public static Mark addLooking(String name) {
        BlockPos p = looking();
        return p == null ? null : create(name, POINT, p);
    }

    /** First call remembers one corner, the second makes the box. Returns what happened. */
    public static String corner(String name) {
        BlockPos p = looking();
        if (p == null) return l("Look at a block", "Наведись на блок");
        if (cornerA == null) {
            cornerA = p;
            return l("Corner A set, now corner B", "Угол A есть, теперь угол B");
        }
        Mark m = create(name, AREA, cornerA);
        m.x2 = p.getX();
        m.y2 = p.getY();
        m.z2 = p.getZ();
        cornerA = null;
        save();
        return l("Area created: ", "Область создана: ") + size(m);
    }

    public static boolean cornerPending() { return cornerA != null; }

    /** Adds the looked-at block to the block mark, or takes it out if it is already there. */
    public static String paint() {
        BlockPos p = looking();
        if (p == null) return l("Look at a block", "Наведись на блок");
        String w = world(), d = dim();
        Mark target = null;
        for (Mark m : data().marks) if (m.type == BLOCKS && m.world.equals(w) && m.dim.equals(d)) target = m;
        if (target == null) target = create(l("Blocks", "Блоки"), BLOCKS, p);
        boolean removed = target.blocks.removeIf(b -> b[0] == p.getX() && b[1] == p.getY() && b[2] == p.getZ());
        if (!removed && target.blocks.size() < MAX_BLOCKS) target.blocks.add(new int[]{p.getX(), p.getY(), p.getZ()});
        if (target.blocks.isEmpty()) {
            data().marks.remove(target);
        } else {
            int[] first = target.blocks.get(0);
            target.x = first[0];
            target.y = first[1];
            target.z = first[2];
        }
        save();
        return removed ? l("Block removed", "Блок убран") : l("Block marked: ", "Блок отмечен: ") + target.blocks.size();
    }

    public static void delete(Mark m) {
        data().marks.remove(m);
        save();
    }

    public static int clear() {
        String w = world(), d = dim();
        int before = data().marks.size();
        data().marks.removeIf(m -> m.world.equals(w) && m.dim.equals(d));
        save();
        return before - data().marks.size();
    }

    public static Mark byName(String name) {
        for (Mark m : here()) if (m.name.equalsIgnoreCase(name.trim())) return m;
        return null;
    }

    /** The visible mark closest to where the player is looking, within a small angle. */
    public static Mark aimed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return null;
        Vec3d eye = mc.player.getCameraPosVec(1f), look = mc.player.getRotationVec(1f);
        Mark best = null;
        double bestDot = Math.cos(Math.toRadians(12));
        for (Mark m : here()) {
            if (!m.dim.equals(dim())) continue;
            Vec3d to = center(m).subtract(eye);
            double len = to.length();
            double dot = len < 0.5 ? 1 : to.dotProduct(look) / len;
            if (dot > bestDot) {
                bestDot = dot;
                best = m;
            }
        }
        return best;
    }

    public static void moveToLooking(Mark m) {
        BlockPos p = looking();
        if (p == null || m.type == BLOCKS) return;
        int dx = p.getX() - m.x, dy = p.getY() - m.y, dz = p.getZ() - m.z;
        m.x += dx;
        m.y += dy;
        m.z += dz;
        m.x2 += dx;
        m.y2 += dy;
        m.z2 += dz;
        m.dim = dim();
        save();
    }

    /** Makes an area bigger or smaller along one axis (0 x, 1 y, 2 z). */
    public static void grow(Mark m, int axis, int by) {
        if (m.type == BLOCKS) return;
        int lo = axis == 0 ? Math.min(m.x, m.x2) : axis == 1 ? Math.min(m.y, m.y2) : Math.min(m.z, m.z2);
        int hi = axis == 0 ? Math.max(m.x, m.x2) : axis == 1 ? Math.max(m.y, m.y2) : Math.max(m.z, m.z2);
        hi = Math.max(lo, Math.min(lo + 255, hi + by));
        m.type = AREA;
        if (axis == 0) {
            m.x = lo;
            m.x2 = hi;
        } else if (axis == 1) {
            m.y = lo;
            m.y2 = hi;
        } else {
            m.z = lo;
            m.z2 = hi;
        }
        save();
    }

    public static String size(Mark m) {
        if (m.type == BLOCKS) return m.blocks.size() + l(" blocks", " блоков");
        if (m.type == POINT) return m.x + " " + m.y + " " + m.z;
        return (Math.abs(m.x2 - m.x) + 1) + "×" + (Math.abs(m.y2 - m.y) + 1) + "×" + (Math.abs(m.z2 - m.z) + 1);
    }

    public static Vec3d center(Mark m) {
        if (m.type == AREA) return new Vec3d((m.x + m.x2 + 1) / 2.0, (m.y + m.y2 + 1) / 2.0, (m.z + m.z2 + 1) / 2.0);
        return new Vec3d(m.x + 0.5, m.y + 0.5, m.z + 0.5);
    }

    /** Leaves a mark where the player died. */
    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        boolean dead = mc.player.isDead();
        if (dead && !wasDead && data().deathMark && ModConfig.get().notifyDeath) {
            String name = l("Death", "Смерть");
            data().marks.removeIf(m -> m.name.equals(name) && m.world.equals(world()));
            create(name, POINT, mc.player.getBlockPos()).color = 6;
            save();
        }
        wasDead = dead;
    }
}
