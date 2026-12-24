package com.custommusic.cosmetic;

import com.custommusic.platform.Platform;
import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Draws the cosmetics on your own player (in third person, F5, and in the menu preview). */
public final class CosmeticFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Map<String, Identifier> TEXTURES = new HashMap<>();
    private static final long START = System.currentTimeMillis();
    /** Colour choices for tinting; 0 keeps the model's own colours. */
    public static final int[] TINTS = {0xFFFFFFFF, 0xFFFF6B6B, 0xFFFFB347, 0xFFFFE066, 0xFF7CFF9B, 0xFF6FD8FF, 0xFF8C9BFF, 0xFFD48CFF, 0xFF555566};

    private static float air;
    private static long last = System.nanoTime();

    private CosmeticFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    public static void register() {
        Platform.playerLayer(CosmeticFeature::new);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || state.id != mc.player.getId() || state.invisible || state.spectator) return;
        ModConfig cfg = ModConfig.get();
        boolean elytra = mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
        float t = (System.currentTimeMillis() - START) / 1000f;
        float move = Math.max(0, Math.min(1, state.limbSwingAmplitude));

        // Wings open smoothly when you leave the ground.
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        boolean flying = !mc.player.isOnGround() && !mc.player.isTouchingWater() && !mc.player.isClimbing();
        air += ((flying ? 1f : 0f) - air) * Math.min(1, dt * 7);

        int accent = cfg.accent();
        PlayerEntityModel model = getContextModel();

        for (Models.Slot slot : Models.Slot.values()) {
            int style = cfg.cosmetic(slot);
            if (style == 0 || (elytra && (slot == Models.Slot.WINGS || slot == Models.Slot.CAPE))) continue;
            int i = slot.ordinal();
            Pose.CapeLook look = slot == Models.Slot.CAPE && style == Models.OWN_CAPE ? CapeStore.look() : null;
            Pose pose = new Pose(move, air, look);
            int tint = TINTS[Math.floorMod(cfg.cosTint[i], TINTS.length)];
            float[] pivot = pivot(slot);
            float scale = cfg.cosScale[i];
            for (Mesh mesh : Models.build(slot, style, t * cfg.cosSpeed[i], pose, accent)) {
                if (mesh.quads.isEmpty()) continue;
                matrices.push();
                if (mesh.anchor == Mesh.Anchor.HEAD) model.head.applyTransform(matrices);
                else if (mesh.anchor == Mesh.Anchor.BODY) model.body.applyTransform(matrices);
                matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
                matrices.translate(pivot[0], pivot[1] - cfg.cosHeight[i], pivot[2]);
                matrices.scale(scale, scale, scale);
                matrices.translate(-pivot[0], -pivot[1], -pivot[2]);
                submit(queue, matrices, mesh, tint, mesh.glow ? 0xF000F0 : light);
                matrices.pop();
            }
        }
    }

    /** The point a slot grows from when resized. */
    private static float[] pivot(Models.Slot slot) {
        return switch (slot) {
            case HALO -> new float[]{0, -12, 0};
            case HAT -> new float[]{0, -8, 0};
            case FACE -> new float[]{0, -4, -4};
            case WINGS -> new float[]{0, 3, 2.5f};
            case CAPE -> new float[]{0, 0, 2.3f};
            case BACK -> new float[]{0, 6, 2};
            case AURA -> new float[]{0, 23.8f, 0};
            case PET -> new float[]{0, 0, 0};
        };
    }

    private static int multiply(int a, int b) {
        int r = ((a >> 16) & 255) * ((b >> 16) & 255) / 255;
        int g = ((a >> 8) & 255) * ((b >> 8) & 255) / 255;
        int bl = (a & 255) * (b & 255) / 255;
        return (a & 0xFF000000) | (r << 16) | (g << 8) | bl;
    }

    private static void submit(OrderedRenderCommandQueue queue, MatrixStack matrices, Mesh mesh, int tint, int light) {
        // names starting with @ are pictures loaded while the game runs
        Identifier texture = TEXTURES.computeIfAbsent(mesh.texture, n -> Identifier.of("custom_music_player",
                n.startsWith("@") ? n.substring(1) : "textures/cosmetic/" + n + ".png"));
        RenderLayer layer = mesh.glow ? RenderLayers.entityTranslucentEmissive(texture)
                : RenderLayers.entityTranslucent(texture);
        queue.submitCustom(matrices, layer, (entry, buffer) -> {
            for (Mesh.Quad q : mesh.quads) {
                float[] v = q.v();
                // flat shading: normal of the face
                float ax = v[10] - v[0], ay = v[11] - v[1], az = v[12] - v[2];
                float bx = v[15] - v[5], by = v[16] - v[6], bz = v[17] - v[7];
                float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (len < 1e-5f) {
                    ny = -1;
                    len = 1;
                }
                int color = tint == 0xFFFFFFFF ? q.color() : multiply(q.color(), tint);
                for (int i = 0; i < 4; i++) {
                    buffer.vertex(entry, v[i * 5], v[i * 5 + 1], v[i * 5 + 2])
                            .color(color)
                            .texture(v[i * 5 + 3], v[i * 5 + 4])
                            .overlay(OverlayTexture.DEFAULT_UV)
                            .light(light)
                            .normal(entry, nx / len, ny / len, nz / len);
                }
            }
        });
    }
}
