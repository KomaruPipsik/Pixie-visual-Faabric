package com.custommusic;

import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;

import java.util.HashMap;
import java.util.Map;

/** Tiny built-in translator (English / Russian). Language is chosen in the settings tab. */
public final class Lang {
    private static final Map<String, String[]> T = new HashMap<>();

    private static void put(String key, String en, String ru) {
        T.put(key, new String[]{en, ru});
    }

    static {
        put("title", "Pixie Visual", "Pixie Visual");
        put("player", "PLAYER", "ПЛЕЕР");
        put("settings", "SETTINGS", "НАСТРОЙКИ");
        put("your_music", "YOUR MUSIC", "ВАША МУЗЫКА");
        put("reorder_hint", "Use the arrows to change the order", "Порядок меняется стрелками справа");
        put("refresh", "Refresh", "Обновить");
        put("folder", "Folder", "Папка");
        put("no_files", "No WAV files found in .minecraft/custom_music", "В .minecraft/custom_music нет WAV-файлов");
        put("nothing", "Nothing playing", "Ничего не играет");
        put("prev", "Prev", "Назад");
        put("next", "Next", "Далее");
        put("play", "Play", "Играть");
        put("pause", "Pause", "Пауза");
        put("shuffle", "Shuffle", "Перемешать");
        put("repeat", "Repeat", "Повтор");
        put("volume", "Volume", "Громкость");
        put("close_hint", "ESC - Close", "ESC - закрыть");
        put("accent", "ACCENT COLOR", "ЦВЕТ АКЦЕНТА");
        put("transparency", "PANEL TRANSPARENCY", "ПРОЗРАЧНОСТЬ ПАНЕЛИ");
        put("island_scale", "ISLAND SIZE", "РАЗМЕР ОСТРОВА");
        put("show_island", "Island", "Остров");
        put("on", "ON", "ВКЛ");
        put("off", "OFF", "ВЫКЛ");
        put("show_paused", "Show when paused", "Показывать на паузе");
        put("language", "Language", "Язык");
        put("lang_auto", "Auto", "Авто");
        put("position", "ISLAND POSITION", "ПОЗИЦИЯ ОСТРОВА");
        put("custom_hint", "Or click the map", "Или кликни по карте");
        put("pos_top_left", "Top left", "Сверху слева");
        put("pos_top_center", "Top center", "Сверху по центру");
        put("pos_top_right", "Top right", "Сверху справа");
        put("pos_bottom_left", "Bottom left", "Снизу слева");
        put("pos_bottom_center", "Bottom center", "Снизу по центру");
        put("pos_bottom_right", "Bottom right", "Снизу справа");
        put("cannot_play", "Cannot play: ", "Не удалось воспроизвести: ");
        put("default_title", "Pixie Visual", "Pixie Visual");

        // tabs
        put("tab_visual", "VISUAL", "ВИЗУАЛ");
        put("tab_binds", "BINDS", "БИНДЫ");
        put("tab_profile", "PROFILE", "ПРОФИЛЬ");
        // visual tab
        put("w_visualizer", "Sound visualizer", "Визуализатор звука");
        put("w_keys", "Keystrokes", "Клавиши (WASD)");
        put("w_info", "Info (FPS, coords...)", "Инфо (FPS, коорд.)");
        put("w_potions", "Potion effects", "Эффекты зелий");
        put("w_armor", "Armor & durability", "Броня и прочность");
        put("custom_crosshair", "Custom crosshair", "Свой прицел");
        put("custom_hotbar", "Custom hotbar", "Свой хотбар");
        put("beat_glow", "Beat glow", "Свечение на бит");
        put("edit_hud", "Edit HUD layout...", "Расставить виджеты...");
        put("damage_numbers", "Damage numbers", "Числа урона");
        put("hit_particles", "Hit particles", "Частицы при ударе");
        put("jump_particles", "Jump particles", "Частицы прыжка");
        put("no_rain", "No rain", "Без дождя");
        put("zoom", "Zoom", "Зум");
        put("theme", "Theme", "Тема");
        put("crosshair_style", "Crosshair", "Прицел");
        put("vis_style", "Visualizer", "Визуализатор");
        put("vis_bars", "Bars", "Столбики");
        put("vis_mirror", "Mirror", "Зеркало");
        put("vis_dots", "Dots", "Точки");
        put("zoom_fov", "ZOOM FOV", "FOV ЗУМА");
        put("zoom_hint", "Zoom key: Controls > Pixie Visual", "Клавиша зума: Управление > Pixie Visual");
        // editor
        put("editor_hint", "Drag - move   Wheel - size   Right click - on/off   ESC - back",
                "ЛКМ тянуть - двигать   Колесо - размер   ПКМ - вкл/выкл   ESC - назад");
        // binds tab
        put("bind_slot", "Bind", "Бинд");
        put("bind_key", "Key", "Клавиша");
        put("bind_press", "press key / mouse button", "нажми клавишу / кнопку мыши");
        put("bind_none", "none", "нет");
        put("bind_enabled", "Enabled", "Включён");
        put("bind_script", "ACTIONS (separated by ;)", "ДЕЙСТВИЯ (через ;)");
        put("bind_add", "ADD ACTION", "ДОБАВИТЬ ДЕЙСТВИЕ");
        put("bind_new", "+ Add bind", "+ Добавить бинд");
        put("bind_delete", "Delete", "Удалить");
        put("bind_none_yet", "No binds yet. Press \"+ Add bind\".", "Биндов пока нет. Нажми «+ Добавить бинд».");
        put("bind_clear", "Clear", "Очистить");
        put("bind_item", "Find item", "Найти предмет");
        put("bind_slotn", "Slot", "Слот");
        put("bind_use", "RMB", "ПКМ");
        put("bind_wait", "Wait", "Пауза");
        put("bind_restore", "Back", "Вернуть слот");
        put("bind_music", "Music", "Музыка");
        put("bind_island", "Island", "Остров");
        put("bind_ok", "OK: %d action(s)", "ОК: действий - %d");
        put("bind_empty", "No actions yet", "Действий пока нет");
        put("bind_help1", "item:a|b - find in hotbar (a, then b)", "item:a|b - найти в хотбаре и выбрать");
        put("bind_help2", "slot:3  use  wait:5  restore  island", "slot:3  use  wait:5  restore  island");
        put("bind_help3", "music:next  widget:keys  timer:60", "music:next  widget:keys  timer:60");
        put("bind_help4", "ifworn:x  ifnotworn:x - if x is (not) worn", "ifworn:x  ifnotworn:x - если надето / нет");
        put("err_unknown", "Unknown action: ", "Неизвестное действие: ");
        put("err_arg", "Bad value in: ", "Неверное значение в: ");
        // profile tab
        put("profile_title", "MOVE EVERYTHING TO ANOTHER PC", "ПЕРЕНОС НА ДРУГОЙ КОМПЬЮТЕР");
        put("profile_help1", "Export packs settings, binds, song order and your songs into one file:",
                "Экспорт упаковывает настройки, бинды, порядок и песни в один файл:");
        put("profile_help2", ".minecraft/custom_music_profile.zip", ".minecraft/custom_music_profile.zip");
        put("profile_help3", "Copy it to the other .minecraft folder and press Import.",
                "Скопируй его в другую папку .minecraft и нажми «Импорт».");
        put("export_all", "Export all (settings + songs)", "Экспорт всего (настройки + песни)");
        put("export_settings", "Export settings only", "Экспорт только настроек");
        put("import", "Import profile", "Импорт профиля");
        put("open_game_dir", "Open .minecraft folder", "Открыть папку .minecraft");
        put("st_exported", "Exported: %d song(s)", "Экспортировано, песен: %d");
        put("st_imported", "Imported: %d song(s)", "Импортировано, песен: %d");
        put("st_missing", "File custom_music_profile.zip not found in .minecraft", "Файл custom_music_profile.zip не найден в .minecraft");
        put("st_error", "Error: ", "Ошибка: ");
        put("st_working", "Working...", "Работаю...");
        put("tab_widgets", "WIDGETS", "ВИДЖЕТЫ");
        put("widget_size", "Size", "Размер");
        put("widget_opacity", "Opacity", "Прозрачн.");
        put("widget_bg", "Background", "Фон");
        put("widget_reset", "Reset this", "Сбросить");
        put("widget_reset_all", "Reset all widgets", "Сбросить все виджеты");
        put("info_lines", "INFO LINES", "СТРОКИ ИНФО");
        put("info_xyz", "Coordinates", "Координаты");
        put("speed", "Speed", "Скорость");
        put("ram", "RAM", "Память");
        put("cps", "CPS", "CPS");
        put("clock", "Clock", "Часы");
        put("w_watermark", "Watermark", "Водяной знак");
        put("w_compass", "Compass", "Компас");
        put("w_target", "Target HUD", "Инфо о цели");
        put("w_vitals", "Vitals bars", "Шкалы здоровья");
        put("w_counters", "Item counters", "Счётчик предметов");
        put("w_session", "Session stats", "Статистика сессии");
        put("w_graph", "FPS graph", "График FPS");
        // widgets
        put("fps", "FPS", "FPS");
        put("ping", "Ping", "Пинг");
        put("biome", "Biome", "Биом");
        put("dir", "Dir", "Напр.");
        put("time", "Time", "Время");
        put("n", "N", "С");
        put("e", "E", "В");
        put("s", "S", "Ю");
        put("w", "W", "З");
    }

    public static boolean isRu() {
        String mode = ModConfig.get().language;
        if ("ru".equals(mode)) return true;
        if ("en".equals(mode)) return false;
        try {
            String l = MinecraftClient.getInstance().options.language;
            return l != null && l.toLowerCase().startsWith("ru");
        } catch (Exception e) {
            return false;
        }
    }

    public static String tr(String key) {
        String[] v = T.get(key);
        if (v == null) return key;
        return v[isRu() ? 1 : 0];
    }
}
