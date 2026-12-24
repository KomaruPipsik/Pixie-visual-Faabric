package com.custommusic.platform;

import com.custommusic.waypoint.WaypointCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;

import java.nio.file.Path;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Everything that depends on the mod loader. This is the Fabric version; NeoForge has its own copy
 * with the same methods in neoforge/src/main/java.
 */
public final class Platform {
    private Platform() {}

    /** Extra behaviour attached to one open screen. A "true" result means the input was used up. */
    public interface ScreenHooks {
        boolean pressKey(int code);
        boolean pressButton(int button);
        boolean dragMouse();
        boolean releaseMouse();
        void drawOver(DrawContext context);
    }

    public static Path gameDir() { return FabricLoader.getInstance().getGameDir(); }

    public static Path configDir() { return FabricLoader.getInstance().getConfigDir(); }

    public static KeyBinding.Category keyCategory(Identifier id) { return KeyBinding.Category.create(id); }

    public static KeyBinding key(KeyBinding binding) { return KeyBindingHelper.registerKeyBinding(binding); }

    public static void onTickEnd(Consumer<MinecraftClient> action) {
        ClientTickEvents.END_CLIENT_TICK.register(action::accept);
    }

    public static void onStopping(Consumer<MinecraftClient> action) {
        ClientLifecycleEvents.CLIENT_STOPPING.register(action::accept);
    }

    public static void hud(Identifier id, Consumer<DrawContext> draw) {
        HudElementRegistry.addLast(id, (context, tickCounter) -> draw.accept(context));
    }

    /** {@code custom} draws its own crosshair and returns true, or returns false to keep the game's one. */
    public static void crosshair(Predicate<DrawContext> custom) {
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (context, tickCounter) -> {
            if (!custom.test(context)) original.render(context, tickCounter);
        });
    }

    public static void hotbar(Predicate<DrawContext> custom) {
        HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, original -> (context, tickCounter) -> {
            if (!custom.test(context)) original.render(context, tickCounter);
        });
    }

    /** The flag is true for a message you sent yourself. */
    public static void onPlayerChat(BiConsumer<String, Boolean> action) {
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            var player = MinecraftClient.getInstance().player;
            action.accept(message.getString(), player != null && sender != null && sender.equals(player.getGameProfile()));
        });
    }

    public static void onGameMessage(Consumer<String> action) {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) action.accept(message.getString());
        });
    }

    public static void onAttack(BiConsumer<PlayerEntity, Entity> action) {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            action.accept(player, entity);
            return ActionResult.PASS;
        });
    }

    /** {@code factory} returns null for screens it is not interested in. */
    public static void screens(Function<Screen, ScreenHooks> factory) {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            ScreenHooks hooks = factory.apply(screen);
            if (hooks == null) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, input) -> !hooks.pressKey(input.key()));
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> !hooks.pressButton(click.button()));
            ScreenMouseEvents.allowMouseDrag(screen).register((s, click, dx, dy) -> !hooks.dragMouse());
            ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> !hooks.releaseMouse());
            ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) -> hooks.drawOver(context));
        });
    }

    /** Runs every frame at the point where world shapes (gizmos) may be drawn. */
    public static void onWorldDraw(Runnable action) {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> action.run());
    }

    public static void playerLayer(Function<FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel>,
            FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel>> factory) {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer<?> player) helper.register(factory.apply(player));
        });
    }

    public static void commands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(WaypointCommands.<FabricClientCommandSource>tree(
                        (source, text) -> source.sendFeedback(Text.literal(text)))));
    }

    public static void builtinPack(String name, Text title) {
        FabricLoader.getInstance().getModContainer("custom_music_player").ifPresent(mod ->
                ResourceManagerHelper.registerBuiltinResourcePack(Identifier.of(packId(name)), mod,
                        title, ResourcePackActivationType.NORMAL));
    }

    /** The id the game's pack list uses for a pack shipped inside the mod. */
    public static String packId(String name) { return "custom_music_player:" + name; }
}
