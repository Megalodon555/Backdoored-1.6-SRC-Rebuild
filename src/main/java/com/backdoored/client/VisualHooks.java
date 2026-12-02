package com.backdoored.client;

import java.awt.Color;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleExplosion;
import net.minecraft.client.particle.ParticleExplosionLarge;
import net.minecraft.client.particle.ParticleExplosionHuge;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

public final class VisualHooks {
    private static volatile ClientSettings settings;
    private static final Map<RenderChunk, Long> CHUNKS = new WeakHashMap<>();
    private static final ResourceLocation POPBOB = new ResourceLocation(Backdoored.ID, "textures/popbob.png");

    private VisualHooks() {}

    static void initialize(ClientSettings clientSettings) {
        settings = clientSettings;
    }

    private static boolean on(Module module) {
        ClientSettings current = settings;
        return current != null && current.enabled(module);
    }

    public static RayTraceResult cameraRay(WorldClient world, Vec3d start, Vec3d end) {
        return on(Module.CAMERA_CLIP) ? null : world.rayTraceBlocks(start, end);
    }

    public static float cameraDepth(float z) {
        return on(Module.CAMERA_CLIP) ? z - (float) settings.decimal(Option.CAMERA_DISTANCE) : z;
    }

    public static int glint(int color) {
        return on(Module.RAINBOW_ENCHANT) ? rainbowColor() : color;
    }

    static int rainbowColor() {
        return Color.HSBtoRGB((System.nanoTime() + 10L) / 1.0E10F % 1.0F, 1, 1);
    }

    public static ResourceLocation skin(ResourceLocation original, AbstractClientPlayer player) {
        return on(Module.POPBOB) && player == Minecraft.getMinecraft().player ? POPBOB : original;
    }

    public static void fireworks(ParticleManager manager, Particle effect) {
        if (!on(Module.NO_FIREWORKS)) {
            manager.addEffect(effect);
        }
    }

    public static boolean hideParticle(Particle particle) {
        return on(Module.NO_RENDER) && (settings.flag(Option.STOP_PARTICLES)
                || settings.flag(Option.STOP_EXPLOSIONS) && (particle instanceof ParticleExplosion
                || particle instanceof ParticleExplosionLarge || particle instanceof ParticleExplosionHuge));
    }

    public static void hand(ItemRenderer renderer, AbstractClientPlayer player, float partial, float pitch,
                            EnumHand hand, float swing, ItemStack stack, float progress) {
        if (on(Module.NO_SWING)) {
            swing = 0;
        }
        if (on(Module.NO_HANDS)) {
            progress = (float) settings.decimal(hand == EnumHand.MAIN_HAND ? Option.HAND_MAIN_OFFSET : Option.HAND_OFF_OFFSET) - 1;
        }
        renderer.renderItemInFirstPerson(player, partial, pitch, hand, swing, stack, progress);
    }

    public static void chunkPosition(RenderChunk chunk) {
        if (on(Module.CHUNK_ANIM)) {
            synchronized (CHUNKS) {
                CHUNKS.put(chunk, -1L);
            }
        }
    }

    public static void chunkDraw(RenderChunk chunk) {
        if (!on(Module.CHUNK_ANIM) || Minecraft.getMinecraft().player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        int duration = settings.integer(Option.CHUNK_DURATION);
        long age;
        synchronized (CHUNKS) {
            Long started = CHUNKS.get(chunk);
            if (started == null) {
                return;
            }
            if (started < 0) {
                CHUNKS.put(chunk, now);
                started = now;
            }
            age = now - started;
            if (age >= duration) {
                CHUNKS.remove(chunk);
                return;
            }
        }
        BlockPos at = Minecraft.getMinecraft().player.getPosition();
        BlockPos origin = chunk.getPosition().add(8, 0, 8);
        int x = at.getX() - origin.getX();
        int z = at.getZ() - origin.getZ();
        double distance = -200.0 * (1.0 - age / (double) duration);
        if (Math.abs(x) > Math.abs(z)) {
            GlStateManager.translate(Integer.signum(x) * distance, 0, 0);
        } else {
            GlStateManager.translate(0, 0, Integer.signum(z) * distance);
        }
    }
}
