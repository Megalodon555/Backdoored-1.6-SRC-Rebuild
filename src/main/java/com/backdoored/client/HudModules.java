package com.backdoored.client;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

public final class HudModules {
    private static final ResourceLocation INVENTORY = new ResourceLocation(Backdoored.ID, "textures/inv_slot.png");
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;

    HudModules(ClientSettings settings) {
        this.settings = settings;
    }

    @SubscribeEvent
    public void render(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL
                || mc.player == null || mc.world == null || mc.gameSettings.showDebugInfo || mc.gameSettings.hideGUI) {
            return;
        }
        int y = 6;
        if (settings.enabled(Module.COORDINATES)) {
            draw(coordinates(), settings.integer(Option.COORD_X), settings.integer(Option.COORD_Y), 0xFFFFFF);
        }
        if (settings.enabled(Module.TIME)) {
            drawClock();
        }
        if (settings.enabled(Module.ARMOR_DURABILITY_ALERT) && hasDamagedArmor()) {
            String label = "Low Armor Durability!";
            draw(label, settings.integer(Option.ARMOR_X) - mc.fontRenderer.getStringWidth(label) / 2,
                    settings.integer(Option.ARMOR_Y) - mc.fontRenderer.FONT_HEIGHT / 2, 0xFF0000);
        }
        if (settings.enabled(Module.MOB_OWNER)) {
            String owner = targetOwner();
            if (owner != null) {
                draw("Owner: " + owner, 6, y, 0xFFFFFF);
                y += 12;
            }
        }
        if (settings.enabled(Module.INVENTORY_PREVIEW)) {
            drawInventory(settings.integer(Option.INVENTORY_X), settings.integer(Option.INVENTORY_Y));
        }
        if (settings.enabled(Module.RADAR)) {
            int color = (settings.integer(Option.RADAR_A) << 24) | (settings.integer(Option.RADAR_R) << 16)
                    | (settings.integer(Option.RADAR_G) << 8) | settings.integer(Option.RADAR_B);
            int top = settings.integer(Option.RADAR_Y);
            for (EntityPlayer player : mc.world.playerEntities) {
                if (top >= event.getResolution().getScaledHeight() || (color >>> 24) == 0) {
                    break;
                }
                if (player != mc.player) {
                    draw(player.getDisplayNameString(), settings.integer(Option.RADAR_X), top, color);
                    top += settings.integer(Option.RADAR_HEIGHT) + 2;
                }
            }
        }
    }

    @SubscribeEvent
    public void playerList(RenderGameOverlayEvent.Pre event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.PLAYER_LIST
                || !settings.enabled(Module.EXTRA_TAB) || mc.getConnection() == null
                || mc.getConnection().getPlayerInfoMap().size() <= 80) {
            return;
        }
        List<NetworkPlayerInfo> players = new ArrayList<>(mc.getConnection().getPlayerInfoMap());
        players.sort(Comparator.comparing(info -> info.getGameProfile().getName(), String.CASE_INSENSITIVE_ORDER));
        int width = event.getResolution().getScaledWidth();
        int rowHeight = mc.fontRenderer.FONT_HEIGHT + 2;
        int rows = Math.max(1, (event.getResolution().getScaledHeight() - 34) / rowHeight);
        int columns = Math.min((players.size() + rows - 1) / rows, Math.max(1, (width - 10) / 57));
        int columnWidth = Math.min((width - 10) / columns, 150);
        int left = (width - columnWidth * columns) / 2;
        int count = Math.min(rows * columns, players.size());
        String title = count < players.size() ? count + " of " + players.size() + " players" : count + " players";
        Gui.drawRect(left, 9, left + columnWidth * columns, 22 + Math.min(rows, count) * rowHeight, 0xC0101010);
        draw(title, width / 2 - mc.fontRenderer.getStringWidth(title) / 2, 11, 0xFFFFFF);
        for (int i = 0; i < count; i++) {
            NetworkPlayerInfo info = players.get(i);
            String name = mc.ingameGUI.getTabList().getPlayerName(info);
            draw(mc.fontRenderer.trimStringToWidth(name, columnWidth - 8), left + i / rows * columnWidth + 4,
                    23 + i % rows * rowHeight, 0xFFFFFF);
        }
        event.setCanceled(true);
    }

    private String targetOwner() {
        RayTraceResult target = mc.objectMouseOver;
        if (target == null || target.typeOfHit != RayTraceResult.Type.ENTITY) {
            return null;
        }
        Entity entity = target.entityHit;
        UUID owner;
        if (entity instanceof EntityTameable && ((EntityTameable) entity).isTamed()) {
            owner = ((EntityTameable) entity).getOwnerId();
        } else if (entity instanceof AbstractHorse && ((AbstractHorse) entity).isTame()) {
            owner = ((AbstractHorse) entity).getOwnerUniqueId();
        } else {
            return null;
        }
        if (owner == null || mc.getConnection() == null) {
            return null;
        }
        NetworkPlayerInfo player = mc.getConnection().getPlayerInfo(owner);
        return player == null ? "unknown (offline)" : player.getGameProfile().getName();
    }

    private String coordinates() {
        BlockPos pos = mc.player.getPosition();
        return String.format(Locale.ROOT, "%d, %d, %d (%d, %d)",
                pos.getX(), pos.getY(), pos.getZ(), pos.getX() / 8, pos.getZ() / 8);
    }

    private LocalTime time() {
        if (!settings.flag(Option.WORLD_TIME)) {
            return LocalTime.now();
        }
        long ticks = Math.floorMod(mc.world.getWorldTime(), 24000L);
        return LocalTime.ofSecondOfDay((ticks * 3600L / 1000L + 21600L) % 86400L);
    }

    private boolean hasDamagedArmor() {
        for (ItemStack armor : mc.player.inventory.armorInventory) {
            if (!armor.isEmpty() && armor.isItemStackDamageable()
                    && armor.getMaxDamage() - armor.getItemDamage() < settings.integer(Option.ARMOR_THRESHOLD)) {
                return true;
            }
        }
        return false;
    }

    private void drawClock() {
        LocalTime time = time();
        int radius = settings.integer(Option.CLOCK_RADIUS);
        int points = Math.max(12, (int) (Math.max(15, radius * Math.PI * 2 / 15)
                * settings.decimal(Option.CLOCK_ACCURACY)));
        double seconds = time.getSecond() + time.getNano() / 1e9;
        double minutes = time.getMinute() + seconds / 60;
        double hours = time.getHour() % 12 + minutes / 60;
        GlStateManager.pushMatrix();
        GlStateManager.translate(settings.integer(Option.CLOCK_X), settings.integer(Option.CLOCK_Y), 0);
        GlStateManager.disableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
        if (!settings.flag(Option.WORLD_TIME)) {
            hand(seconds / 60, radius, 1);
        }
        hand(minutes / 60, radius * 0.75, 4);
        hand(hours / 12, radius * 0.5, 6);
        GlStateManager.glLineWidth(1);
        GlStateManager.color(0, 0, 0, 1);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            GL11.glVertex2d(Math.cos(angle) * radius, Math.sin(angle) * radius);
        }
        GL11.glEnd();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private void hand(double time, double radius, float width) {
        double angle = 2 * Math.PI * time;
        GlStateManager.glLineWidth(width);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2d(0, 0);
        GL11.glVertex2d(Math.sin(angle) * radius, -Math.cos(angle) * radius);
        GL11.glEnd();
    }

    private void draw(String text, int x, int y, int color) {
        mc.fontRenderer.drawStringWithShadow(text, x, y, color);
    }

    private void drawInventory(int x, int y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 700);
        GlStateManager.enableRescaleNormal();
        mc.getTextureManager().bindTexture(INVENTORY);
        GlStateManager.color(30 / 255F, 27 / 255F, 27 / 255F, 1);
        slotPiece(x, y, 0, 0, 5, 5);
        slotPiece(x + 167, y, 25, 0, 5, 5);
        slotPiece(x, y + 59, 0, 25, 5, 5);
        slotPiece(x + 167, y + 59, 25, 25, 5, 5);
        for (int row = 0; row < 3; row++) {
            int top = y + 5 + row * 18;
            slotPiece(x, top, 0, 6, 5, 18);
            slotPiece(x + 167, top, 25, 6, 5, 18);
            for (int column = 0; column < 9; column++) {
                int left = x + 5 + column * 18;
                if (row == 0) {
                    slotPiece(left, y, 6, 0, 18, 5);
                    slotPiece(left, y + 59, 6, 25, 18, 5);
                }
                slotPiece(left, top, 6, 6, 18, 18);
            }
        }
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        for (int slot = 9; slot < 36; slot++) {
            ItemStack stack = mc.player.inventory.mainInventory.get(slot);
            if (!stack.isEmpty()) {
                int left = x + 6 + slot % 9 * 18;
                int top = y + 6 + (slot / 9 - 1) * 18;
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, left, top);
                mc.getRenderItem().renderItemOverlays(mc.fontRenderer, stack, left, top);
            }
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    private void slotPiece(int x, int y, int u, int v, int width, int height) {
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, width, height, 256, 256);
    }
}
