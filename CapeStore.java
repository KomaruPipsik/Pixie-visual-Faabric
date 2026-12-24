package com.custommusic.cosmetic;

import com.custommusic.platform.Platform;
import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * The player's own cape pictures: a PNG or JPG is a still cape, a GIF or a folder of pictures is an
 * animation.
 */
public final class CapeStore {
    private static final int W = 160, H = 256, MAX_FRAMES = 48;
    private static final List<String> registered = new ArrayList<>();
    private static String loaded = "";
    private static String status = "";
    private static int generation;

    private CapeStore() {}

    public static Path folder() {
        return Platform.configDir().resolve("pixie_visual").resolve("capes");
    }

    /** Creates the folder with an example the first time. */
    public static void prepare() {
        try {
            if (Files.isDirectory(folder())) return;
            Files.createDirectories(folder());
            for (String name : new String[]{"galaxy", "flame"}) {
                try (InputStream in = CapeStore.class.getResourceAsStream(
                        "/assets/custom_music_player/textures/cosmetic/cape_" + name + ".png")) {
                    if (in != null) Files.copy(in, folder().resolve("example_" + name + ".png"));
                }
            }
        } catch (IOException e) {
            status = e.getMessage();
        }
    }

    public static List<String> files() {
        prepare();
        try (Stream<Path> s = Files.list(folder())) {
            return s.filter(p -> Files.isDirectory(p) || isPicture(p))
                    .map(p -> p.getFileName().toString())
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private static boolean isPicture(Path p) {
        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".gif");
    }

    /** Forgets the loaded pictures so they are read again. */
    public static void reload() { loaded = ""; }

    public static String status() { return status; }

    public static int frames() { return registered.size(); }

    /** How to draw the own cape right now, or null when no picture is available. */
    public static Pose.CapeLook look() {
        ModConfig cfg = ModConfig.get();
        String key = cfg.capeFile + "|" + cfg.capeFit;
        if (!key.equals(loaded)) {
            loaded = key;
            load(cfg.capeFile, cfg.capeFit);
        }
        if (registered.isEmpty()) return null;
        int frame = (int) (System.currentTimeMillis() * Math.max(1, cfg.capeFps) / 1000 % registered.size());
        return new Pose.CapeLook("@" + registered.get(frame), cfg.capeWidth, cfg.capeLength, cfg.capeWave,
                cfg.capeSpeed, cfg.capeWaves, cfg.capeScroll, cfg.capePulse, cfg.capeRainbow, cfg.capeGlitch);
    }

    private static void load(String name, int fit) {
        var textures = MinecraftClient.getInstance().getTextureManager();
        for (String path : registered) textures.destroyTexture(Identifier.of("custom_music_player", path));
        registered.clear();
        status = "";
        if (name.isEmpty()) return;
        try {
            prepare();
            Path file = folder().resolve(name).normalize();
            if (!file.startsWith(folder()) || !Files.exists(file)) return;
            generation++;
            for (BufferedImage picture : read(file)) {
                String path = "capes/g" + generation + "_" + registered.size();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageIO.write(fitted(picture, fit), "png", out);
                NativeImage image = NativeImage.read(out.toByteArray());
                textures.registerTexture(Identifier.of("custom_music_player", path),
                        new NativeImageBackedTexture(() -> path, image));
                registered.add(path);
            }
        } catch (Exception e) {
            status = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }

    private static List<BufferedImage> read(Path file) throws IOException {
        List<BufferedImage> out = new ArrayList<>();
        if (Files.isDirectory(file)) {
            List<Path> list;
            try (Stream<Path> s = Files.list(file)) {
                list = s.filter(CapeStore::isPicture)
                        .sorted(Comparator.comparing((Path p) -> p.getFileName().toString().length())
                                .thenComparing(p -> p.getFileName().toString()))
                        .limit(MAX_FRAMES).toList();
            }
            for (Path p : list) {
                BufferedImage img = ImageIO.read(p.toFile());
                if (img != null) out.add(img);
            }
            return out;
        }
        try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) return out;
            ImageReader reader = readers.next();
            reader.setInput(in);
            if (reader.getFormatName().equalsIgnoreCase("gif")) {
                // GIF frames often hold only what changed, so each is painted over the previous one
                BufferedImage canvas = null;
                int count = Math.min(MAX_FRAMES, reader.getNumImages(true));
                for (int i = 0; i < count; i++) {
                    BufferedImage frame = reader.read(i);
                    if (canvas == null) canvas = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    int x = 0, y = 0;
                    var node = reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0").getFirstChild();
                    while (node != null) {
                        if (node.getNodeName().equals("ImageDescriptor")) {
                            var a = node.getAttributes();
                            x = Integer.parseInt(a.getNamedItem("imageLeftPosition").getNodeValue());
                            y = Integer.parseInt(a.getNamedItem("imageTopPosition").getNodeValue());
                        }
                        node = node.getNextSibling();
                    }
                    Graphics2D g = canvas.createGraphics();
                    g.drawImage(frame, x, y, null);
                    g.dispose();
                    BufferedImage copy = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    Graphics2D cg = copy.createGraphics();
                    cg.drawImage(canvas, 0, 0, null);
                    cg.dispose();
                    out.add(copy);
                }
            } else {
                out.add(reader.read(0));
            }
            reader.dispose();
        }
        return out;
    }

    /** fit: 0 fill and crop, 1 stretch, 2 whole picture with empty edges. */
    private static BufferedImage fitted(BufferedImage src, int fit) {
        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int w = W, h = H;
        if (fit != 1) {
            double a = W / (double) src.getWidth(), b = H / (double) src.getHeight();
            double k = fit == 0 ? Math.max(a, b) : Math.min(a, b);
            w = (int) Math.round(src.getWidth() * k);
            h = (int) Math.round(src.getHeight() * k);
        }
        g.drawImage(src, (W - w) / 2, (H - h) / 2, w, h, null);
        g.dispose();
        return out;
    }
}
