package com.custommusic.screen;

import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.config.Theme;
import com.custommusic.hud.HudWidgets;
import com.custommusic.visual.Cosmetics;
import com.custommusic.visual.Effects;
import com.custommusic.visual.Optimizer;
import com.custommusic.visual.Presets;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/** Contents of the option pages. Adding a feature to the menu is one line here. */
final class Pages {
    /** A button (click != null) or a slider (slide != null, value 0..1). */
    record Opt(String label, String hint, boolean on, Runnable click, float value, DoubleConsumer slide) {}

    private Pages() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    private static Opt toggle(String name, String hint, boolean on, Runnable flip) {
        return new Opt(name + ": " + Lang.tr(on ? "on" : "off"), hint, on, saving(flip), 0, null);
    }

    private static Opt button(String name, String hint, boolean on, Runnable click) {
        return new Opt(name, hint, on, saving(click), 0, null);
    }

    private static Opt cycle(String name, String[] values, int current, String hint, Runnable next) {
        return new Opt(name + ": " + values[Math.floorMod(current, values.length)], hint, false, saving(next), 0, null);
    }

    private static Opt slider(String label, String hint, float value, DoubleConsumer set) {
        return new Opt(label, hint, false, null, value, v -> {
            set.accept(Math.max(0, Math.min(1, v)));
            ModConfig.save();
        });
    }

    private static Runnable saving(Runnable r) {
        return () -> {
            r.run();
            ModConfig.save();
        };
    }

    private static Opt widget(String id, String hint) {
        HudWidgets.Widget w = HudWidgets.byId(id);
        var st = w.state();
        return toggle(Lang.tr(w.nameKey), hint, st.enabled, () -> st.enabled = !st.enabled);
    }

    static List<Opt> hud(ModConfig cfg, Runnable editHud) {
        List<Opt> o = new ArrayList<>();
        o.add(widget("watermark", l("Animated Pixie Visual label with FPS", "Анимированная надпись Pixie Visual с FPS")));
        o.add(widget("info", l("FPS, ping, coordinates and more", "FPS, пинг, координаты и другое")));
        o.add(widget("keys", l("Shows pressed keys and mouse buttons", "Показывает нажатые клавиши и кнопки мыши")));
        o.add(widget("compass", l("Heading strip at the top of the screen", "Полоса направления вверху экрана")));
        o.add(widget("target", l("Health of the one under your crosshair", "Здоровье того, на кого наведён прицел")));
        o.add(widget("vitals", l("Health, food, armor and XP bars", "Шкалы здоровья, еды, брони и опыта")));
        o.add(widget("armor", l("Armor and held item durability", "Прочность брони и предмета в руке")));
        o.add(widget("potions", l("Active effects with timers", "Активные эффекты с таймерами")));
        o.add(widget("counters", l("Totems, golden apples, pearls, arrows", "Тотемы, золотые яблоки, жемчуг, стрелы")));
        o.add(widget("session", l("Play time, distance, hits, damage", "Время игры, путь, удары, урон")));
        o.add(widget("graph", l("FPS over the last 15 seconds", "График FPS за последние 15 секунд")));
        o.add(widget("visualizer", l("Spectrum of the playing track", "Спектр играющего трека")));
        o.add(toggle(Lang.tr("custom_hotbar"), l("Rounded hotbar with a smooth selector", "Скруглённый хотбар с плавным выделением"),
                cfg.customHotbar, () -> cfg.customHotbar = !cfg.customHotbar));
        o.add(button(Lang.tr("edit_hud"), l("Drag widgets, resize with the wheel", "Тяни виджеты мышью, размер колесом"), false, editHud));
        o.add(button(l("Preset: Minimal", "Пресет: Минимал"), l("Only the info block", "Только блок с информацией"), false, () -> Presets.apply(0)));
        o.add(button(l("Preset: PvP", "Пресет: PvP"), l("Combat HUD and crosshair", "Боевой интерфейс и прицел"), false, () -> Presets.apply(1)));
        o.add(button(l("Preset: Cinematic", "Пресет: Кино"), l("Clean screen with stars and music", "Чистый экран, звёзды и музыка"), false, () -> Presets.apply(2)));
        o.add(button(l("Preset: Everything", "Пресет: Всё сразу"), l("Turns on almost everything", "Включает почти всё"), false, () -> Presets.apply(3)));
        return o;
    }

    static List<Opt> crosshair(ModConfig cfg) {
        List<Opt> o = new ArrayList<>();
        o.add(toggle(Lang.tr("custom_crosshair"), l("Replaces the normal crosshair", "Заменяет обычный прицел"),
                cfg.customCrosshair, () -> cfg.customCrosshair = !cfg.customCrosshair));
        o.add(cycle(Lang.tr("crosshair_style"), Lang.isRu()
                        ? new String[]{"Точка", "Крест", "Кольцо", "Плюс", "Шеврон", "Уголки"}
                        : new String[]{"Dot", "Cross", "Ring", "Plus", "Chevron", "Corners"},
                cfg.crosshairStyle, "", () -> cfg.crosshairStyle = (cfg.crosshairStyle + 1) % Effects.CROSSHAIRS));
        o.add(cycle(l("Color", "Цвет"), Lang.isRu()
                        ? new String[]{"Акцент", "Белый", "Красный", "Зелёный", "Голубой", "Жёлтый"}
                        : new String[]{"Accent", "White", "Red", "Green", "Cyan", "Yellow"},
                cfg.crosshairColor, "", () -> cfg.crosshairColor = (cfg.crosshairColor + 1) % 6));
        o.add(slider(l("Size ", "Размер ") + String.format(java.util.Locale.ROOT, "%.1fx", cfg.crosshairSize), "",
                (cfg.crosshairSize - 0.5f) / 2.5f, v -> cfg.crosshairSize = Math.round((0.5 + v * 2.5) * 10) / 10f));
        o.add(toggle(l("Spread on move", "Разброс при беге"), l("Crosshair widens while you move", "Прицел расширяется при движении"),
                cfg.crosshairDynamic, () -> cfg.crosshairDynamic = !cfg.crosshairDynamic));
        o.add(toggle(l("Hit marker", "Маркер попадания"), l("Red X on hit (custom crosshair)", "Красный крестик при ударе (со своим прицелом)"),
                cfg.hitMarker, () -> cfg.hitMarker = !cfg.hitMarker));
        o.add(toggle(Lang.tr("damage_numbers"), l("Damage floats up after a hit", "Урон всплывает после удара"),
                cfg.damageNumbers, () -> cfg.damageNumbers = !cfg.damageNumbers));
        o.add(toggle(l("Combo counter", "Счётчик комбо"), l("Hits in a row", "Удары подряд"),
                cfg.comboCounter, () -> cfg.comboCounter = !cfg.comboCounter));
        o.add(toggle(l("Kill effect", "Эффект убийства"), l("Message and flash after a kill", "Надпись и вспышка после убийства"),
                cfg.killEffect, () -> cfg.killEffect = !cfg.killEffect));
        o.add(cycle(l("Kill particles", "Добивание"), Lang.isRu()
                        ? new String[]{"Нет", "Молния", "Сердца", "Салют", "Души"}
                        : new String[]{"Off", "Lightning", "Hearts", "Fireworks", "Souls"},
                cfg.killFx, l("Particles where the opponent fell", "Частицы там, где упал противник"),
                () -> cfg.killFx = (cfg.killFx + 1) % 5));
        o.add(toggle(l("Kill streaks", "Серии убийств"), l("Announced on the island", "Объявляются на острове"),
                cfg.streaks, () -> cfg.streaks = !cfg.streaks));
        o.add(cycle(l("Hit sound", "Звук удара"), Lang.isRu()
                        ? new String[]{"Нет", "Опыт", "Стрела", "Хлопок"} : new String[]{"Off", "Orb", "Arrow", "Pop"},
                cfg.hitSound, l("Only you hear it", "Слышишь только ты"), () -> cfg.hitSound = (cfg.hitSound + 1) % 4));
        o.add(toggle(Lang.tr("hit_particles"), "", cfg.hitParticles, () -> cfg.hitParticles = !cfg.hitParticles));
        o.add(cycle(l("Particle type", "Вид частиц"), particleNames("Crit", "Криты"), cfg.hitParticleType, "",
                () -> cfg.hitParticleType = (cfg.hitParticleType + 1) % Cosmetics.TYPES));
        return o;
    }

    private static String[] particleNames(String firstEn, String firstRu) {
        return Lang.isRu()
                ? new String[]{firstRu, "Огонь", "Сердца", "Ноты", "Искры", "Сакура", "Зелёные", "Душа", "Руны"}
                : new String[]{firstEn, "Flame", "Hearts", "Notes", "Sparks", "Sakura", "Green", "Soul", "Runes"};
    }

    static List<Opt> effects(ModConfig cfg) {
        List<Opt> o = new ArrayList<>();
        o.add(cycle(l("Screen particles", "Частицы на экране"), Lang.isRu()
                        ? new String[]{"Нет", "Снег", "Сакура", "Звёзды", "Светлячки"}
                        : new String[]{"Off", "Snow", "Sakura", "Stars", "Fireflies"},
                cfg.ambient, l("Hidden in eco mode", "Скрыты в эко-режиме"), () -> cfg.ambient = (cfg.ambient + 1) % 5));
        o.add(slider(l("Amount ", "Количество ") + Math.round(cfg.ambientAmount * 100) + "%", "",
                cfg.ambientAmount, v -> cfg.ambientAmount = (float) v));
        o.add(toggle(l("Vignette", "Виньетка"), l("Darkened screen edges", "Затемнённые края экрана"),
                cfg.vignette, () -> cfg.vignette = !cfg.vignette));
        o.add(toggle(Lang.tr("beat_glow"), l("Edges pulse with the music", "Края пульсируют под музыку"),
                cfg.beatGlow, () -> cfg.beatGlow = !cfg.beatGlow));
        o.add(toggle(l("Damage flash", "Вспышка урона"), l("Red edges when you are hurt", "Красные края, когда тебя бьют"),
                cfg.damageFlash, () -> cfg.damageFlash = !cfg.damageFlash));
        o.add(toggle(l("Low health alert", "Мало здоровья"), l("Warns at 3 hearts or less", "Предупреждает при 3 сердцах и меньше"),
                cfg.lowHpWarn, () -> cfg.lowHpWarn = !cfg.lowHpWarn));
        o.add(toggle(l("Durability alert", "Прочность на исходе"), l("Warns under 10% durability", "Предупреждает, когда прочности меньше 10%"),
                cfg.durabilityWarn, () -> cfg.durabilityWarn = !cfg.durabilityWarn));
        o.add(toggle(l("Hunger alert", "Напоминание о еде"), "", cfg.foodWarn, () -> cfg.foodWarn = !cfg.foodWarn));
        o.add(toggle(l("Potion ending", "Зелье кончается"), l("Big blinking timer for the last 10 seconds", "Крупный мигающий таймер за 10 секунд"),
                cfg.potionAlert, () -> cfg.potionAlert = !cfg.potionAlert));
        o.add(toggle(l("Totem warning", "Мало тотемов"), l("Blinks on the last totem and when none are left", "Мигает на последнем тотеме и когда их нет"),
                cfg.totemAlert, () -> cfg.totemAlert = !cfg.totemAlert));
        return o;
    }

    static List<Opt> cosmetics(ModConfig cfg) {
        String[] names = particleNames(Lang.isRu() ? "Нет" : "Off", "Нет");
        List<Opt> o = new ArrayList<>();
        String seen = l("Only you see it (press F5)", "Видишь только ты (нажми F5)");
        o.add(cycle(l("Trail", "След"), names, cfg.trail, seen, () -> cfg.trail = (cfg.trail + 1) % Cosmetics.TYPES));
        o.add(cycle(l("Particle halo", "Нимб из частиц"), names, cfg.halo, seen, () -> cfg.halo = (cfg.halo + 1) % Cosmetics.TYPES));
        o.add(toggle(Lang.tr("jump_particles"), seen, cfg.jumpParticles, () -> cfg.jumpParticles = !cfg.jumpParticles));
        o.add(toggle(l("Landing ring", "Кольцо приземления"), seen, cfg.landParticles, () -> cfg.landParticles = !cfg.landParticles));
        return o;
    }

    static List<Opt> world(ModConfig cfg) {
        List<Opt> o = new ArrayList<>();
        o.add(toggle(Lang.tr("no_rain"), l("Hides rain and thunder for you", "Убирает дождь и грозу у тебя"),
                cfg.noRain, () -> cfg.noRain = !cfg.noRain));
        o.add(toggle(Lang.tr("zoom"), Lang.tr("zoom_hint"), cfg.zoomEnabled, () -> cfg.zoomEnabled = !cfg.zoomEnabled));
        o.add(slider(Lang.tr("zoom_fov") + " " + cfg.zoomFov, "", (cfg.zoomFov - 30) / 40f,
                v -> cfg.zoomFov = 30 + (int) Math.round(v * 40)));
        o.add(toggle(l("Arrow trails", "След стрел"), l("Glowing line behind your arrows", "Светящаяся линия за твоими стрелами"),
                cfg.trailArrows, () -> cfg.trailArrows = !cfg.trailArrows));
        o.add(toggle(l("Pearl trails", "След жемчуга"), l("Glowing line behind your ender pearls", "Светящаяся линия за твоим эндер-жемчугом"),
                cfg.trailPearls, () -> cfg.trailPearls = !cfg.trailPearls));
        o.add(toggle(l("Sword arc", "След меча"), l("An arc of light when you swing", "Дуга света при взмахе"),
                cfg.trailSword, () -> cfg.trailSword = !cfg.trailSword));
        o.add(cycle(l("Trail colour", "Цвет следов"), Lang.isRu()
                        ? new String[]{"Акцент", "Белый", "Розовый", "Голубой", "Золотой", "Радуга"}
                        : new String[]{"Accent", "White", "Pink", "Blue", "Gold", "Rainbow"},
                cfg.trailColor, "", () -> cfg.trailColor = (cfg.trailColor + 1) % 6));
        return o;
    }

    static List<Opt> themes(ModConfig cfg) {
        List<Opt> o = new ArrayList<>();
        for (int i = 0; i < Theme.ALL.length; i++) {
            final int idx = i;
            o.add(button(Theme.ALL[i].name(), "", cfg.themeIndex == i && !cfg.rainbow, () -> cfg.applyTheme(idx)));
        }
        o.add(toggle(l("Rainbow accent", "Радужный акцент"), l("Accent colour keeps changing", "Цвет акцента плавно переливается"),
                cfg.rainbow, () -> cfg.rainbow = !cfg.rainbow));
        o.add(toggle(l("Widget border", "Обводка виджетов"), "", cfg.hudBorder, () -> cfg.hudBorder = !cfg.hudBorder));
        o.add(toggle(l("Pixie main menu", "Своё главное меню"), l("Replaces the game's title screen", "Заменяет стартовый экран игры"),
                cfg.customTitle, () -> cfg.customTitle = !cfg.customTitle));
        o.add(toggle(l("Menu sounds", "Звуки меню"), l("Soft clicks under the mouse", "Тихие щелчки при наведении"),
                cfg.menuSounds, () -> cfg.menuSounds = !cfg.menuSounds));
        o.add(slider(l("Corner radius ", "Скругление ") + cfg.hudRadius, "", cfg.hudRadius / 10f,
                v -> cfg.hudRadius = (int) Math.round(v * 10)));
        return o;
    }

    static List<Opt> optimize(ModConfig cfg) {
        List<Opt> o = new ArrayList<>();
        o.add(button(l("Boost FPS", "Ускорить FPS"),
                l("Lower view distance, no entity shadows, no VSync", "Меньше прорисовка, без теней существ и VSync"),
                cfg.boosted, Optimizer::boost));
        o.add(button(l("Restore my settings", "Вернуть мои настройки"),
                l("Undo the boost", "Отменяет ускорение"), false, Optimizer::restore));
        o.add(toggle(l("Eco mode", "Эко-режим"),
                l("Lighter mod effects: no screen particles or glow", "Облегчает эффекты мода: без частиц и свечения"),
                cfg.ecoMode, () -> cfg.ecoMode = !cfg.ecoMode));
        return o;
    }

    static List<Opt> notify(ModConfig cfg) {
        List<Opt> o = new ArrayList<>();
        o.add(toggle(l("Island notifications", "Уведомления на острове"), l("Main switch", "Главный выключатель"),
                cfg.islandNotify, () -> cfg.islandNotify = !cfg.islandNotify));
        o.add(toggle(l("Chat mentions", "Упоминания в чате"), l("Your nick in chat or a private message", "Твой ник в чате или личное сообщение"),
                cfg.mentionNotify, () -> cfg.mentionNotify = !cfg.mentionNotify));
        o.add(toggle(l("Mention sound", "Звук упоминания"), "", cfg.mentionSound, () -> cfg.mentionSound = !cfg.mentionSound));
        o.add(toggle(l("Low health", "Мало здоровья"), "", cfg.notifyLowHp, () -> cfg.notifyLowHp = !cfg.notifyLowHp));
        o.add(toggle(l("Death point", "Место смерти"), l("Shows the coordinates where you died", "Показывает координаты, где погиб"),
                cfg.notifyDeath, () -> cfg.notifyDeath = !cfg.notifyDeath));
        o.add(toggle(l("Totem used", "Сработал тотем"), l("How many totems are left", "Сколько тотемов осталось"),
                cfg.notifyTotem, () -> cfg.notifyTotem = !cfg.notifyTotem));
        o.add(toggle(l("New song", "Новая песня"), "", cfg.notifyTrack, () -> cfg.notifyTrack = !cfg.notifyTrack));
        o.add(button(l("Test notification", "Проверить"), "", false, () -> com.custommusic.island.Island.push(
                new com.custommusic.island.Island.Note("@", l("It works", "Всё работает"),
                        l("Close the menu to see it", "Вот так это выглядит"), 0xFF5A9BFF, 4000))));
        return o;
    }

    static List<Opt> pvp(ModConfig cfg) {
        List<Opt> o = new ArrayList<>();
        o.add(toggle(l("Low fire", "Низкий огонь"), l("Flames do not block the view", "Огонь не закрывает обзор"),
                cfg.lowFire, () -> { cfg.lowFire = !cfg.lowFire; com.custommusic.pvp.Packs.apply(); }));
        o.add(toggle(l("Small shield", "Маленький щит"), l("Smaller and lower in your hand", "Меньше и ниже в руке"),
                cfg.smallShield, () -> { cfg.smallShield = !cfg.smallShield; com.custommusic.pvp.Packs.apply(); }));
        o.add(toggle(l("Shield broken", "Щит врага сломан"), l("Sound, effect and a 5 s countdown", "Звук, эффект и отсчёт 5 секунд"),
                cfg.shieldBreakFx, () -> cfg.shieldBreakFx = !cfg.shieldBreakFx));
        o.add(toggle(l("Mace height", "Высота булавы"), l("Fall height and damage with a mace in hand", "Высота падения и урон с булавой в руке"),
                cfg.maceMeter, () -> cfg.maceMeter = !cfg.maceMeter));
        o.add(toggle(l("Cooldown rings", "Кулдауны у прицела"), l("Pearl, shield and attack charge", "Жемчуг, щит и заряд удара"),
                cfg.cooldownRings, () -> cfg.cooldownRings = !cfg.cooldownRings));
        o.add(toggle(l("Leave games on hit", "Бьют — закрыть игру"), l("Closes a mini game when you are hurt", "Закрывает мини-игру, если тебя ударили"),
                cfg.closeOnDamage, () -> cfg.closeOnDamage = !cfg.closeOnDamage));
        return o;
    }
}
