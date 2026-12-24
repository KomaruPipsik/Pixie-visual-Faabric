package com.custommusic.profile;

import com.custommusic.platform.Platform;
import com.custommusic.Lang;
import com.custommusic.audio.MusicManager;
import com.custommusic.config.ModConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** One-click transfer of settings, binds, song order and songs between installations. */
public final class ProfileManager {
    public static final Path FILE = Platform.gameDir().resolve("custom_music_profile.zip");
    private static volatile String status = "";
    private static volatile boolean busy;

    private ProfileManager() {}

    public static String getStatus() { return status; }
    public static boolean isBusy() { return busy; }

    public static void exportProfile(boolean withMusic) {
        run(() -> {
            ModConfig.save();
            int songs = 0;
            Path tmp = FILE.resolveSibling("custom_music_profile.zip.tmp");
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(tmp))) {
                zip.putNextEntry(new ZipEntry("settings.json"));
                zip.write(ModConfig.toJson().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
                if (withMusic) {
                    for (Path p : MusicManager.getTracks()) {
                        zip.putNextEntry(new ZipEntry("music/" + p.getFileName()));
                        Files.copy(p, zip);
                        zip.closeEntry();
                        songs++;
                    }
                }
            }
            Files.move(tmp, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            status = String.format(Lang.tr("st_exported"), songs);
        });
    }

    public static void importProfile() {
        run(() -> {
            if (!Files.isRegularFile(FILE)) {
                status = Lang.tr("st_missing");
                return;
            }
            int songs = 0;
            String json = null;
            Path musicDir = MusicManager.getMusicDirectory();
            Files.createDirectories(musicDir);
            try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(FILE))) {
                ZipEntry e;
                while ((e = zip.getNextEntry()) != null) {
                    String name = e.getName();
                    if (e.isDirectory()) continue;
                    if (name.equals("settings.json")) {
                        json = new String(readLimited(zip, 5_000_000), StandardCharsets.UTF_8);
                    } else if (name.startsWith("music/") && name.toLowerCase(Locale.ROOT).endsWith(".wav")) {
                        // Only the bare file name is used, so a crafted zip cannot write outside the music folder.
                        String file = Path.of(name).getFileName().toString();
                        Path target = musicDir.resolve(file).normalize();
                        if (!target.getParent().equals(musicDir.normalize())) continue;
                        Files.copy(zip, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        songs++;
                    }
                }
            }
            if (json != null && ModConfig.importJson(json)) {
                MusicManager.reloadFromConfig();
            }
            MusicManager.scanMusic();
            status = String.format(Lang.tr("st_imported"), songs);
        });
    }

    private static byte[] readLimited(InputStream in, int max) throws IOException {
        byte[] data = in.readNBytes(max);
        return data;
    }

    private interface Job { void run() throws Exception; }

    private static void run(Job job) {
        if (busy) return;
        busy = true;
        status = Lang.tr("st_working");
        Thread t = new Thread(() -> {
            try {
                job.run();
            } catch (Throwable e) {
                e.printStackTrace();
                status = Lang.tr("st_error") + e.getMessage();
            } finally {
                busy = false;
            }
        }, "CustomMusic-Profile");
        t.setDaemon(true);
        t.start();
    }
}
