package com.backdoored.client;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

public final class ProjectedEsp {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final FloatBuffer model = BufferUtils.createFloatBuffer(16);
    private final FloatBuffer projection = BufferUtils.createFloatBuffer(16);
    private final IntBuffer viewport = BufferUtils.createIntBuffer(16);
    private final FloatBuffer position = BufferUtils.createFloatBuffer(4);
    private final List<Rect> rectangles = new ArrayList<>();

    ProjectedEsp(ClientSettings settings) {
        this.settings = settings;
    }

    @SubscribeEvent
    public void project(RenderWorldLastEvent event) {
        rectangles.clear();
        if (!settings.enabled(Module.CSGO_ESP) || mc.world == null) {
            return;
        }
        model.clear();
        projection.clear();
        viewport.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, model);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
        RenderManager camera = mc.getRenderManager();
        double back = 1 - event.getPartialTicks();
        for (EntityPlayer player : mc.world.playerEntities) {
            if (player == mc.player || !player.isEntityAlive() || player.isInvisible()) {
                continue;
            }
            AxisAlignedBB box = player.getEntityBoundingBox().grow(0.1).offset(
                    -camera.viewerPosX - (player.posX - player.lastTickPosX) * back,
                    -camera.viewerPosY - (player.posY - player.lastTickPosY) * back,
                    -camera.viewerPosZ - (player.posZ - player.lastTickPosZ) * back);
            Rect projected = new Rect();
            for (int corner = 0; corner < 8; corner++) {
                float x = (float) ((corner & 1) == 0 ? box.minX : box.maxX);
                float y = (float) ((corner & 2) == 0 ? box.minY : box.maxY);
                float z = (float) ((corner & 4) == 0 ? box.minZ : box.maxZ);
                position.clear();
                if (GLU.gluProject(x, y, z, model, projection, viewport, position)
                        && position.get(2) >= 0 && position.get(2) < 1) {
                    projected.include(position.get(0), mc.displayHeight - position.get(1));
                }
            }
            if (projected.left < projected.right && projected.top < projected.bottom) {
                rectangles.add(projected);
            }
        }
    }

    @SubscribeEvent
    public void draw(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL
                || !settings.enabled(Module.CSGO_ESP) || rectangles.isEmpty()) {
            return;
        }
        float scale = event.getResolution().getScaleFactor();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.color((float) settings.decimal(Option.CSGO_RED), (float) settings.decimal(Option.CSGO_GREEN),
                (float) settings.decimal(Option.CSGO_BLUE), (float) settings.decimal(Option.CSGO_ALPHA));
        GlStateManager.glLineWidth((float) settings.decimal(Option.CSGO_WIDTH));
        for (Rect rect : rectangles) {
            GL11.glBegin(GL11.GL_LINE_LOOP);
            GL11.glVertex2f(rect.left / scale, rect.top / scale);
            GL11.glVertex2f(rect.right / scale, rect.top / scale);
            GL11.glVertex2f(rect.right / scale, rect.bottom / scale);
            GL11.glVertex2f(rect.left / scale, rect.bottom / scale);
            GL11.glEnd();
        }
        GlStateManager.glLineWidth(1);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    private static final class Rect {
        float left = Float.POSITIVE_INFINITY;
        float top = Float.POSITIVE_INFINITY;
        float right = Float.NEGATIVE_INFINITY;
        float bottom = Float.NEGATIVE_INFINITY;

        void include(float x, float y) {
            left = Math.min(left, x);
            right = Math.max(right, x);
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
    }
}
