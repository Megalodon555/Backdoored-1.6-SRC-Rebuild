package com.backdoored.client;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityEnderChest;
import net.minecraft.tileentity.TileEntityBed;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class RenderModules {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final UtilityModules utilities;
    private Float previousGamma;
    private final Friends friends;

    RenderModules(ClientSettings settings, UtilityModules utilities, Friends friends) {
        this.settings = settings;
        this.utilities = utilities;
        this.friends = friends;
    }

    @SubscribeEvent
    public void renderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            if (mc.world != null && settings.enabled(Module.FULL_BRIGHT)) {
                previousGamma = mc.gameSettings.gammaSetting;
                mc.gameSettings.gammaSetting = 16.0F;
            }
        } else {
            if (previousGamma != null) {
                mc.gameSettings.gammaSetting = previousGamma;
                previousGamma = null;
            }
        }
    }

    @SubscribeEvent
    public void fieldOfView(EntityViewRenderEvent.FOVModifier event) {
        if (settings.enabled(Module.ANTI_FOV)) {
            event.setFOV(Math.min(event.getFOV(), settings.integer(Option.MAX_FOV)));
        }
    }

    @SubscribeEvent
    public void fog(EntityViewRenderEvent.FogDensity event) {
        if (settings.enabled(Module.NO_FOG)) {
            event.setDensity(0.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void blockOverlay(RenderBlockOverlayEvent event) {
        if (settings.enabled(Module.ANTI_OVERLAY)) {
            switch (event.getOverlayType()) {
                case FIRE:
                    event.setCanceled(settings.flag(Option.OVERLAY_FIRE));
                    break;
                case BLOCK:
                    event.setCanceled(settings.flag(Option.OVERLAY_BLOCKS));
                    break;
                case WATER:
                    event.setCanceled(settings.flag(Option.OVERLAY_WATER));
                    break;
                default:
                    break;
            }
        }
    }

    @SubscribeEvent
    public void hand(RenderSpecificHandEvent event) {
        if (settings.enabled(Module.NO_HANDS)) {
            String mode = settings.value(Option.HAND_BLACKLIST);
            if ("No Hands".equals(mode) || "No Left".equals(mode) && event.getHand() == EnumHand.OFF_HAND
                    || "No Right".equals(mode) && event.getHand() == EnumHand.MAIN_HAND) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void worldOutlines(RenderWorldLastEvent event) {
        boolean chests = settings.enabled(Module.CHEST_ESP)
                && !(settings.flag(Option.CHEST_NETHER) && mc.player != null && mc.player.dimension == -1);
        boolean logoutSpots = settings.enabled(Module.LOGOUT_SPOTS) && !utilities.logoutSpots().isEmpty();
        boolean hitboxes = settings.enabled(Module.HITBOX_ESP);
        boolean holes = settings.enabled(Module.HOLE_ESP);
        if (mc.world == null || (!chests && !logoutSpots && !hitboxes && !holes)) {
            return;
        }
        RenderManager camera = mc.getRenderManager();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        GlStateManager.glLineWidth(2.0F);
        if (chests) {
            drawChests(camera);
        }
        if (logoutSpots) {
            for (AxisAlignedBB spot : utilities.logoutSpots()) {
                RenderGlobal.drawSelectionBoundingBox(spot.offset(-camera.viewerPosX, -camera.viewerPosY,
                        -camera.viewerPosZ), settings.integer(Option.LOGOUT_RED) / 255F,
                        settings.integer(Option.LOGOUT_GREEN) / 255F, settings.integer(Option.LOGOUT_BLUE) / 255F,
                        (float) settings.decimal(Option.LOGOUT_ALPHA));
            }
        }
        if (hitboxes) {
            GlStateManager.disableDepth();
            for (EntityPlayer player : mc.world.playerEntities) {
                boolean friend = friends.contains(player);
                if (player != mc.player && settings.flag(friend ? Option.HITBOX_FRIENDS : Option.HITBOX_OTHERS)) {
                    RenderGlobal.drawSelectionBoundingBox(player.getEntityBoundingBox().offset(-camera.viewerPosX,
                            -camera.viewerPosY, -camera.viewerPosZ), 0F, friend ? 1F : 0F, 0F, 1F);
                }
            }
            GlStateManager.enableDepth();
        }
        if (holes && mc.player != null) {
            drawHoles(camera);
        }
        GlStateManager.glLineWidth(1.0F);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    private void drawChests(RenderManager camera) {
        GlStateManager.disableDepth();
        for (TileEntity tile : mc.world.loadedTileEntityList) {
            Option[] palette;
            AxisAlignedBB box = new AxisAlignedBB(tile.getPos());
            if (tile instanceof TileEntityChest && settings.flag(Option.CHEST_NORMAL)) {
                palette = Option.CHEST_NORMAL_COLOR;
                TileEntityChest chest = (TileEntityChest) tile;
                if (chest.adjacentChestXPos != null || chest.adjacentChestZPos != null) {
                    continue;
                }
                TileEntityChest adjacent = chest.adjacentChestXNeg != null ? chest.adjacentChestXNeg : chest.adjacentChestZNeg;
                if (adjacent != null) {
                    box = box.union(new AxisAlignedBB(adjacent.getPos()));
                }
            } else if (tile instanceof TileEntityEnderChest && settings.flag(Option.CHEST_ENDER)) {
                palette = Option.CHEST_ENDER_COLOR;
            } else if (tile instanceof TileEntityBed && settings.flag(Option.CHEST_BED)) {
                palette = Option.CHEST_BED_COLOR;
            } else {
                continue;
            }
            float red = (float) settings.decimal(palette[0]);
            float green = (float) settings.decimal(palette[1]);
            float blue = (float) settings.decimal(palette[2]);
            float alpha = (float) settings.decimal(palette[3]);
            box = box.offset(-camera.viewerPosX, -camera.viewerPosY, -camera.viewerPosZ);
            if (settings.flag(Option.CHEST_FILL)) {
                RenderGlobal.renderFilledBox(box, red, green, blue, alpha);
            }
            if (settings.flag(Option.CHEST_OUTLINE)) {
                RenderGlobal.drawSelectionBoundingBox(box, red, green, blue, alpha);
            }
        }
        GlStateManager.enableDepth();
    }

    private void drawHoles(RenderManager camera) {
        int radius = settings.integer(Option.HOLE_RADIUS);
        int maxY = settings.integer(Option.HOLE_Y);
        String filter = settings.value(Option.HOLE_BLOCKS);
        boolean high = settings.flag(Option.HOLE_HEIGHT);
        BlockPos at = mc.player.getPosition();
        int low = Math.max(1, at.getY() - Math.min(7, radius));
        int top = Math.min(maxY, at.getY() + Math.min(7, radius));
        if (top < low) {
            return;
        }
        for (BlockPos pos : BlockPos.getAllInBoxMutable(new BlockPos(at.getX() - radius, low, at.getZ() - radius),
                new BlockPos(at.getX() + radius, top, at.getZ() + radius))) {
            if (pos.distanceSq(at) <= radius * radius && Holes.check(mc.world, pos, high, filter)) {
                RenderGlobal.drawSelectionBoundingBox(new AxisAlignedBB(pos).offset(-camera.viewerPosX,
                        -camera.viewerPosY, -camera.viewerPosZ), 0.15F, 0.85F, 0.4F, 0.8F);
            }
        }
    }

    @SubscribeEvent
    public void highlight(DrawBlockHighlightEvent event) {
        RayTraceResult target = event.getTarget();
        if (!settings.enabled(Module.BETTER_HIGHLIGHT_BOX) || target == null
                || target.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        EntityPlayer player = event.getPlayer();
        BlockPos pos = target.getBlockPos();
        IBlockState state = player.world.getBlockState(pos);
        if (state.getMaterial() == Material.AIR || !player.world.getWorldBorder().contains(pos)) {
            return;
        }
        float partial = event.getPartialTicks();
        double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * partial;
        double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * partial;
        double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partial;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.glLineWidth(Math.max(1, (float) settings.decimal(Option.HIGHLIGHT_WIDTH)));
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        RenderGlobal.drawSelectionBoundingBox(state.getSelectedBoundingBox(player.world, pos)
                .grow(0.002).offset(-x, -y, -z), settings.integer(Option.HIGHLIGHT_RED) / 255F,
                settings.integer(Option.HIGHLIGHT_GREEN) / 255F, settings.integer(Option.HIGHLIGHT_BLUE) / 255F,
                (float) settings.decimal(Option.HIGHLIGHT_ALPHA));
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.glLineWidth(1.0F);
        GlStateManager.disableBlend();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Pre event) {
        RenderGameOverlayEvent.ElementType type = event.getType();
        Option overlay = Option.NO_RENDER_ELEMENTS.get(Module.normalize(type.name()));
        if (settings.enabled(Module.NO_RENDER) && overlay != null && settings.flag(overlay)) {
            event.setCanceled(true);
            return;
        }
        if (type != RenderGameOverlayEvent.ElementType.CROSSHAIRS || !settings.enabled(Module.DEBUG_CROSSHAIR)) {
            return;
        }
        Entity view = mc.getRenderViewEntity();
        if (view == null || mc.gameSettings.thirdPersonView != 0 || mc.playerController.isSpectator()) {
            return;
        }
        float partial = event.getPartialTicks();
        GlStateManager.pushMatrix();
        GlStateManager.translate(event.getResolution().getScaledWidth() / 2F,
                event.getResolution().getScaledHeight() / 2F, 0.0F);
        GlStateManager.rotate(view.prevRotationPitch + (view.rotationPitch - view.prevRotationPitch) * partial,
                -1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(view.prevRotationYaw + (view.rotationYaw - view.prevRotationYaw) * partial,
                0.0F, 1.0F, 0.0F);
        GlStateManager.scale(-1.0F, -1.0F, -1.0F);
        OpenGlHelper.renderDirections(10);
        GlStateManager.popMatrix();
        event.setCanceled(true);
    }
}
