package com.custommusic.waypoint;

import com.custommusic.Lang;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;

import java.util.function.BiConsumer;
import java.util.function.Function;


/** The /pm commands. They work only on your side and are never sent to the server. */
public final class WaypointCommands {
    private WaypointCommands() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    /** The /pm command tree. {@code out} shows a line of text to whoever ran the command. */
    public static <S> LiteralArgumentBuilder<S> tree(BiConsumer<S, String> out) {
        return LiteralArgumentBuilder.<S>literal("pm")
                .executes(c -> say(out, c.getSource(), help()))
                .then(LiteralArgumentBuilder.<S>literal("add")
                        .executes(c -> say(out, c.getSource(), added(Waypoints.addLooking(""))))
                        .then(RequiredArgumentBuilder.<S, String>argument("name", StringArgumentType.greedyString())
                                .executes(c -> say(out, c.getSource(), added(Waypoints.addLooking(StringArgumentType.getString(c, "name")))))))
                .then(LiteralArgumentBuilder.<S>literal("here")
                        .executes(c -> say(out, c.getSource(), added(Waypoints.addHere(""))))
                        .then(RequiredArgumentBuilder.<S, String>argument("name", StringArgumentType.greedyString())
                                .executes(c -> say(out, c.getSource(), added(Waypoints.addHere(StringArgumentType.getString(c, "name")))))))
                .then(LiteralArgumentBuilder.<S>literal("area")
                        .executes(c -> say(out, c.getSource(), Waypoints.corner("")))
                        .then(RequiredArgumentBuilder.<S, String>argument("name", StringArgumentType.greedyString())
                                .executes(c -> say(out, c.getSource(), Waypoints.corner(StringArgumentType.getString(c, "name"))))))
                .then(LiteralArgumentBuilder.<S>literal("block").executes(c -> say(out, c.getSource(), Waypoints.paint())))
                .then(LiteralArgumentBuilder.<S>literal("del")
                        .executes(c -> say(out, c.getSource(), deleted(Waypoints.aimed())))
                        .then(RequiredArgumentBuilder.<S, String>argument("name", StringArgumentType.greedyString())
                                .executes(c -> say(out, c.getSource(), deleted(Waypoints.byName(StringArgumentType.getString(c, "name")))))))
                .then(LiteralArgumentBuilder.<S>literal("move")
                        .then(RequiredArgumentBuilder.<S, String>argument("name", StringArgumentType.greedyString())
                                .executes(c -> say(out, c.getSource(), named(StringArgumentType.getString(c, "name"), m -> {
                                    Waypoints.moveToLooking(m);
                                    return l("Moved: ", "Перенесена: ") + m.name;
                                })))))
                .then(LiteralArgumentBuilder.<S>literal("hide")
                        .then(RequiredArgumentBuilder.<S, String>argument("name", StringArgumentType.greedyString())
                                .executes(c -> say(out, c.getSource(), named(StringArgumentType.getString(c, "name"), m -> {
                                    m.visible = !m.visible;
                                    Waypoints.save();
                                    return m.name + (m.visible ? l(": shown", ": показана") : l(": hidden", ": скрыта"));
                                })))))
                .then(LiteralArgumentBuilder.<S>literal("list").executes(c -> {
                    if (Waypoints.here().isEmpty()) return say(out, c.getSource(), l("No marks yet", "Меток пока нет"));
                    for (Waypoints.Mark m : Waypoints.here()) {
                        say(out, c.getSource(), m.name + " — " + Waypoints.size(m) + " (" + m.x + " " + m.y + " " + m.z + ", " + m.dim + ")");
                    }
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<S>literal("clear").executes(c -> say(out, c.getSource(), l("Deleted: ", "Удалено: ") + Waypoints.clear())));
    }

    private static <S> int say(BiConsumer<S, String> out, S source, String text) {
        out.accept(source, "[Pixie] " + text);
        return 1;
    }

    private static String added(Waypoints.Mark m) {
        return m == null ? l("Look at a block", "Наведись на блок")
                : l("Created: ", "Создана: ") + m.name + " (" + m.x + " " + m.y + " " + m.z + ")";
    }

    private static String deleted(Waypoints.Mark m) {
        if (m == null) return l("No such mark (look at it or give its name)", "Такой метки нет (наведись на неё или напиши имя)");
        Waypoints.delete(m);
        return l("Deleted: ", "Удалена: ") + m.name;
    }

    private static String named(String name, Function<Waypoints.Mark, String> action) {
        Waypoints.Mark m = Waypoints.byName(name);
        return m == null ? l("No mark with this name", "Нет метки с таким именем") : action.apply(m);
    }

    private static String help() {
        return l("/pm add, here, area, block, del, move, hide, list, clear", "/pm add — куда смотришь, here — где стоишь, area — область (2 раза), block — отметить блок, del — удалить, move — перенести, hide — скрыть, list — список, clear — удалить всё");
    }
}
