package com.custommusic.config;

import com.custommusic.platform.Platform;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModConfig {
    public static final int BIND_SLOTS = 10;
    private static final String CHEST_PRESET = "ifworn:elytra; item:netherite_chestplate|chestplate; use; wait:2; restore";
    private static final String ELYTRA_PRESET = "ifnotworn:elytra; item:elytra; use; wait:2; restore";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = Platform.configDir()
            .resolve("custom_music_player.json");
    private static ModConfig instance;

    public enum IslandPosition {
        TOP_CENTER, TOP_LEFT, TOP_RIGHT,
        BOTTOM_CENTER, BOTTOM_LEFT, BOTTOM_RIGHT, CUSTOM
    }

    /** State of one draggable HUD widget. fx/fy are fractions of the screen size. */
    public static final class WidgetState {
        public boolean enabled;
        public float fx, fy;
        public float scale = 1f;
        public float opacity = 1f;
        public boolean background = true;
        public WidgetState() {}
    }

    // ---- player / island
    public int accentColor = 0xFF42D6A4;
    public int backgroundColor = 0xE8151820;
    public float alpha = 0.92f;
    public float scale = 1.0f;
    public int offsetX;
    public int offsetY;
    public IslandPosition position = IslandPosition.TOP_CENTER;
    public boolean showOnPause;
    public boolean shuffle;
    public boolean repeat;
    public float volume = 0.75f;
    public boolean showIsland = true;
    public String language = "auto"; // auto / en / ru
    public List<String> trackOrder = new ArrayList<>();

    // ---- visuals
    public int themeIndex = 0;
    public boolean beatGlow = true;
    public boolean customCrosshair = false;
    public boolean customHotbar = false;
    public int crosshairStyle = 0;
    public int visStyle = 0;
    public boolean damageNumbers = true;
    public boolean hitParticles = true;
    public boolean jumpParticles = false;
    public boolean noRain = false;
    public boolean zoomEnabled = true;
    public int zoomFov = 30;
    // info widget lines
    public boolean infoFps = true, infoPing = true, infoXyz = true, infoBiome = true,
            infoDir = true, infoTime = true, infoSpeed = false, infoRam = false,
            infoCps = false, infoClock = false;
    // ---- Pixie Visual 3.0
    public boolean rainbow = false;
    public int hudRadius = 5;
    public boolean hudBorder = false;
    public int ambient = 0;                // 0 off, 1 snow, 2 sakura, 3 stars, 4 fireflies
    public float ambientAmount = 0.4f;
    public boolean vignette = false;
    public boolean damageFlash = true;
    public boolean lowHpWarn = true;
    public boolean durabilityWarn = true;
    public boolean foodWarn = false;
    public float crosshairSize = 1f;
    public int crosshairColor = 0;
    public boolean hitMarker = true;
    public boolean crosshairDynamic = true;
    public int hitParticleType = 0;
    public int hitSound = 0;
    public boolean comboCounter = true;
    public boolean killEffect = true;
    public int trail = 0;
    public int halo = 0;
    public boolean landParticles = false;
    public boolean ecoMode = false;
    // values saved before "FPS boost", so they can be restored
    public boolean boosted = false;
    public int bkView, bkSim, bkBiome;
    public boolean bkShadows, bkVsync, bkEco;
    public double bkEntity;

    // ---- Pixie Visual 4.0
    public List<String> favorites = new ArrayList<>();
    public Map<String, List<String>> playlists = new LinkedHashMap<>();
    public String activeList = "";
    public String lastTab = "HOME";
    public boolean alwaysHome = false;
    public boolean islandNotify = true;
    public boolean mentionNotify = true;
    public boolean mentionSound = true;
    public String mentionKeywords = "";
    public boolean notifyLowHp = true;
    public boolean notifyDeath = true;
    public boolean notifyTotem = true;
    public boolean notifyTrack = true;
    public boolean lowFire = false;
    public boolean smallShield = false;
    public boolean shieldBreakFx = true;
    public boolean maceMeter = true;
    public boolean cooldownRings = true;
    public boolean closeOnDamage = true;
    public int ringCount = 18, ringScale = 0, growthStep = 2, fieldSize = 20, fieldTeams = 2, fieldBalls = 2;
    public boolean growthSquare = false;

    /** One remembered slot of an inventory kit. */
    public static final class KitSlot {
        public int slot;
        public String id = "", sig = "", name = "";
        public int count = 1;
        public KitSlot() {}
    }

    public static final class Kit {
        public String name = "";
        public List<KitSlot> slots = new ArrayList<>();
        public Kit() {}
    }

    public List<Kit> kits = new ArrayList<>();

    // ---- cosmetics: 0 = nothing
    public int cosHalo, cosWings, cosHat, cosCape, cosPet, cosAura, cosFace, cosBack;
    /** Tuning of each cosmetic slot. */
    public float[] cosScale = filled(1f), cosHeight = filled(0f), cosSpeed = filled(1f);
    public int[] cosTint = new int[8];

    // ---- own cape
    public String capeFile = "";
    public float capeWidth = 1f, capeLength = 1f, capeWave = 1f, capeSpeed = 1f;
    public boolean capeWaves = true, capeScroll, capePulse, capeRainbow, capeGlitch;
    public int capeFps = 8, capeFit = 0;

    // ---- trails, alerts, menu
    public boolean trailArrows = true, trailPearls = true, trailSword;
    public int trailColor;
    public boolean potionAlert = true, totemAlert = true;
    public boolean customTitle = true, menuSounds = true;

    // ---- sticky shift
    public boolean shiftEnabled = true;
    /** 0 the key switches it on and off, 1 only while the key is held, 2 always on. */
    public int shiftMode = 0;
    /** GLFW key codes; mouse buttons are stored as -100 - button. */
    public List<Integer> shiftKeys = new ArrayList<>(List.of(342));
    public boolean shiftInventory = true, shiftCrafting = true, shiftContainers = true, shiftRight;

    private static float[] filled(float v) {
        float[] a = new float[8];
        java.util.Arrays.fill(a, v);
        return a;
    }
    public int killFx = 1;
    public boolean streaks = true;
    public int awards;
    /** Three saved looks, one number per cosmetic slot. */
    public int[][] looks = new int[3][8];

    public void saveLook(int n) {
        for (var slot : com.custommusic.cosmetic.Models.Slot.values()) looks[n][slot.ordinal()] = cosmetic(slot);
        save();
    }

    public void wearLook(int n) {
        for (var slot : com.custommusic.cosmetic.Models.Slot.values()) {
            int style = looks[n][slot.ordinal()];
            setCosmetic(slot, style >= 0 && style <= com.custommusic.cosmetic.Models.names(slot).length ? style : 0);
        }
    }

    public int cosmetic(com.custommusic.cosmetic.Models.Slot slot) {
        return switch (slot) {
            case HALO -> cosHalo;
            case WINGS -> cosWings;
            case HAT -> cosHat;
            case CAPE -> cosCape;
            case PET -> cosPet;
            case AURA -> cosAura;
            case FACE -> cosFace;
            case BACK -> cosBack;
        };
    }

    public void setCosmetic(com.custommusic.cosmetic.Models.Slot slot, int style) {
        switch (slot) {
            case HALO -> cosHalo = style;
            case WINGS -> cosWings = style;
            case HAT -> cosHat = style;
            case CAPE -> cosCape = style;
            case PET -> cosPet = style;
            case AURA -> cosAura = style;
            case FACE -> cosFace = style;
            case BACK -> cosBack = style;
        }
        save();
    }

    public Map<String, WidgetState> widgets = new LinkedHashMap<>();

    // ---- binds
    /** One user bind: a key (keyboard or mouse) and a script. Any number of binds, keys may repeat. */
    public static final class BindData {
        public boolean enabled = true;
        public int keyType;      // 0 = none, 1 = keyboard, 2 = mouse
        public int keyCode = -1;
        public String script = "";
        public transient boolean down;
        public BindData() {}
    }

    public List<BindData> binds;
    public boolean presetsAdded;
    // legacy (v2.0 - v2.3): fixed 10 slots, migrated into `binds` on load
    public String[] bindScripts;
    public boolean[] bindEnabled;
    public String[] bindKeys;

    private ModConfig() {}

    private static float[] fix(float[] a, float def, float min, float max) {
        float[] out = filled(def);
        if (a != null) for (int i = 0; i < Math.min(8, a.length); i++) out[i] = Math.max(min, Math.min(max, a[i]));
        return out;
    }

    public static synchronized ModConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static synchronized void load() {
        try {
            if (Files.exists(FILE)) {
                instance = GSON.fromJson(Files.readString(FILE), ModConfig.class);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (instance == null) instance = new ModConfig();
        normalize();
        save();
    }

    private static void normalize() {
        ModConfig c = instance;
        if (c.position == null) c.position = IslandPosition.TOP_CENTER;
        if (c.trackOrder == null) c.trackOrder = new ArrayList<>();
        if (c.language == null) c.language = "auto";
        if (c.widgets == null) c.widgets = new LinkedHashMap<>();
        if (c.favorites == null) c.favorites = new ArrayList<>();
        if (c.playlists == null) c.playlists = new LinkedHashMap<>();
        c.playlists.values().removeIf(v -> v == null);
        if (c.activeList == null || !(c.activeList.isEmpty() || c.activeList.equals("*")
                || c.playlists.containsKey(c.activeList))) c.activeList = "";
        if (c.lastTab == null) c.lastTab = "HOME";
        if (c.mentionKeywords == null) c.mentionKeywords = "";
        if (c.kits == null) c.kits = new ArrayList<>();
        c.kits.removeIf(k -> k == null || k.slots == null);
        for (Kit k : c.kits) {
            if (k.name == null) k.name = "";
            k.slots.removeIf(s -> s == null || s.id == null || s.sig == null || s.name == null
                    || s.slot < 0 || s.slot > 40);
        }
        for (var slot : com.custommusic.cosmetic.Models.Slot.values()) {
            int max = com.custommusic.cosmetic.Models.names(slot).length;
            if (c.cosmetic(slot) < 0 || c.cosmetic(slot) > max) c.setCosmetic(slot, 0);
        }
        c.killFx = Math.floorMod(c.killFx, 5);
        if (c.looks == null || c.looks.length != 3) c.looks = new int[3][8];
        for (int i = 0; i < 3; i++) {
            if (c.looks[i] == null) c.looks[i] = new int[8];
            else if (c.looks[i].length != 8) c.looks[i] = java.util.Arrays.copyOf(c.looks[i], 8);
        }
        c.cosScale = fix(c.cosScale, 1f, 0.5f, 1.8f);
        c.cosHeight = fix(c.cosHeight, 0f, -6f, 6f);
        c.cosSpeed = fix(c.cosSpeed, 1f, 0f, 3f);
        if (c.cosTint == null || c.cosTint.length != 8) c.cosTint = new int[8];
        if (c.capeFile == null) c.capeFile = "";
        if (c.shiftKeys == null) c.shiftKeys = new ArrayList<>();
        c.shiftKeys.removeIf(java.util.Objects::isNull);
        c.ringCount = Math.max(8, Math.min(24, c.ringCount));
        c.growthStep = Math.max(1, Math.min(3, c.growthStep));
        if (c.fieldSize != 16 && c.fieldSize != 24) c.fieldSize = 20;
        c.fieldTeams = c.fieldTeams == 4 ? 4 : 2;
        c.fieldBalls = Math.max(1, Math.min(4, c.fieldBalls));
        c.hudRadius = Math.max(0, Math.min(10, c.hudRadius));
        c.ambientAmount = clamp(c.ambientAmount, 0f, 1f);
        c.crosshairSize = clamp(c.crosshairSize, 0.5f, 3f);
        c.alpha = clamp(c.alpha, 0.1f, 1f);
        c.scale = clamp(c.scale, 0.5f, 2f);
        c.volume = clamp(c.volume, 0f, 1f);
        c.zoomFov = Math.max(30, Math.min(70, c.zoomFov));
        c.themeIndex = Math.floorMod(c.themeIndex, Theme.ALL.length);

        if (c.binds == null) {
            c.binds = new ArrayList<>();
            if (c.bindScripts != null) {
                for (int i = 0; i < c.bindScripts.length; i++) {
                    String sc = c.bindScripts[i] == null ? "" : c.bindScripts[i];
                    String kt = c.bindKeys != null && i < c.bindKeys.length && c.bindKeys[i] != null ? c.bindKeys[i] : "";
                    int[] k = com.custommusic.binds.BindManager.parseKey(kt);
                    if (sc.isEmpty() && k[0] == 0) continue;
                    BindData bd = new BindData();
                    bd.script = sc;
                    bd.keyType = k[0];
                    bd.keyCode = k[1];
                    bd.enabled = c.bindEnabled == null || i >= c.bindEnabled.length || c.bindEnabled[i];
                    c.binds.add(bd);
                }
            }
            if (c.binds.isEmpty() && !c.presetsAdded) {
                BindData chest = new BindData();
                chest.script = CHEST_PRESET;
                BindData elytra = new BindData();
                elytra.script = ELYTRA_PRESET;
                c.binds.add(chest);
                c.binds.add(elytra);
            }
            c.presetsAdded = true;
            c.bindScripts = null;
            c.bindKeys = null;
            c.bindEnabled = null;
        }
        c.binds.removeIf(x -> x == null);
        for (BindData bd : c.binds) {
            if (bd.script == null) bd.script = "";
            // v2.2-2.4 presets ran as a chain on a shared key; upgrade them to the toggle version.
            if (bd.script.equals("item:netherite_chestplate|chestplate; use; wait:2; restore")) bd.script = CHEST_PRESET;
            if (bd.script.equals("item:elytra; use; wait:2; restore")) bd.script = ELYTRA_PRESET;
        }
    }

    private static volatile long dirtySince;
    private static final java.util.concurrent.ExecutorService WRITER =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "Pixie-Config");
                t.setDaemon(true);
                return t;
            });

    /** Only marks the settings as changed; the file is written a moment later, off the game thread. */
    public static void save() {
        dirtySince = System.currentTimeMillis();
    }

    /** Called every tick: writes once the settings have been quiet for half a second. */
    public static void saveIfNeeded() {
        if (dirtySince == 0 || System.currentTimeMillis() - dirtySince < 500) return;
        dirtySince = 0;
        String json = toJson();
        WRITER.execute(() -> write(json));
    }

    /** Writes right now; used when the game is closing. */
    public static void flush() {
        if (dirtySince == 0 || instance == null) return;
        dirtySince = 0;
        write(toJson());
    }

    private static synchronized void write(String json) {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, json);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static synchronized String toJson() {
        return GSON.toJson(get());
    }

    /** Replaces the whole config with an imported one. Returns false if the JSON is unusable. */
    public static synchronized boolean importJson(String json) {
        try {
            ModConfig n = GSON.fromJson(json, ModConfig.class);
            if (n == null) return false;
            instance = n;
            normalize();
            save();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static void setAccentHex(String hex) {
        try {
            String s = hex.trim().replace("#", "");
            if (s.length() == 6) {
                get().accentColor = (int) Long.parseLong(s, 16);
                save();
            }
        } catch (NumberFormatException ignored) {}
    }

    /** Returns (creating if needed) the state of a widget. */
    public synchronized WidgetState widget(String id, boolean defEnabled, float defFx, float defFy) {
        return widgets.computeIfAbsent(id, k -> {
            WidgetState w = new WidgetState();
            w.enabled = defEnabled;
            w.fx = defFx;
            w.fy = defFy;
            return w;
        });
    }

    public void toggleIsland() { showIsland = !showIsland; save(); }
    public void toggleShowOnPause() { showOnPause = !showOnPause; save(); }

    public void cycleLanguage() {
        language = switch (language) {
            case "auto" -> "en";
            case "en" -> "ru";
            default -> "auto";
        };
        save();
    }

    public void cycleTheme() {
        themeIndex = (themeIndex + 1) % Theme.ALL.length;
        Theme t = Theme.ALL[themeIndex];
        accentColor = t.accent();
        backgroundColor = t.island() & 0xFFFFFF;
        save();
    }

    public void setPosition(IslandPosition value) { position = value; save(); }
    public void setAlpha(float value) { alpha = clamp(value, 0.1f, 1f); save(); }
    public void setScale(float value) { scale = clamp(value, 0.5f, 2f); save(); }

    public void setOffset(int x, int y) {
        offsetX = x;
        offsetY = y;
        position = IslandPosition.CUSTOM;
        save();
    }

    public int accent() {
        if (rainbow) return rainbowColor(0);
        return 0xFF000000 | (accentColor & 0xFFFFFF);
    }

    /** Smoothly cycling colour; offset (0..1) shifts the hue. */
    public static int rainbowColor(float offset) {
        float h = ((System.currentTimeMillis() % 6000L) / 6000f + offset) % 1f * 6f;
        float x = 1f - Math.abs(h % 2f - 1f);
        float r = 0, g = 0, b = 0;
        switch ((int) h) {
            case 0 -> { r = 1; g = x; }
            case 1 -> { r = x; g = 1; }
            case 2 -> { g = 1; b = x; }
            case 3 -> { g = x; b = 1; }
            case 4 -> { r = x; b = 1; }
            default -> { r = 1; b = x; }
        }
        float sat = 0.6f;
        int ri = (int) (255 * (1 - sat + sat * r)), gi = (int) (255 * (1 - sat + sat * g)), bi = (int) (255 * (1 - sat + sat * b));
        return 0xFF000000 | (ri << 16) | (gi << 8) | bi;
    }

    public void applyTheme(int index) {
        themeIndex = Math.floorMod(index, Theme.ALL.length);
        Theme t = Theme.ALL[themeIndex];
        accentColor = t.accent();
        backgroundColor = t.island() & 0xFFFFFF;
        rainbow = false;
        save();
    }

    public int background() {
        int a = Math.round(alpha * 255);
        return (a << 24) | (backgroundColor & 0xFFFFFF);
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
