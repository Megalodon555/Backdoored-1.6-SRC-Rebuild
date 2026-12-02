package com.backdoored.client;

import net.minecraft.block.BlockShulkerBox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.MapData;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class ItemPreviews {
    private static final ResourceLocation MAP_BACKGROUND = new ResourceLocation("textures/map/map_background.png");
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;

    ItemPreviews(ClientSettings settings) {
        this.settings = settings;
    }

    @SubscribeEvent
    public void tooltip(RenderTooltipEvent.PostText event) {
        ItemStack stack = event.getStack();
        if (settings.enabled(Module.MAP_TOOLTIP) && stack.getItem() == Items.FILLED_MAP && mc.world != null) {
            MapData map = Items.FILLED_MAP.getMapData(stack, mc.world);
            if (map != null) {
                drawMap(event, map);
            }
        } else if ((settings.enabled(Module.SHULKER_PREVIEW) || settings.enabled(Module.SHULKER_FAKER)) && stack.getItem() instanceof ItemBlock
                && ((ItemBlock) stack.getItem()).getBlock() instanceof BlockShulkerBox) {
            NBTTagCompound tag = stack.getSubCompound("BlockEntityTag");
            boolean fake = settings.enabled(Module.SHULKER_FAKER);
            if (fake || tag != null && tag.hasKey("Items", Constants.NBT.TAG_LIST)) {
                NonNullList<ItemStack> contents = NonNullList.withSize(27, fake ? new ItemStack(Blocks.BEDROCK) : ItemStack.EMPTY);
                if (!fake) {
                    ItemStackHelper.loadAllItems(tag, contents);
                }
                drawShulker(event, contents);
            }
        }
    }

    private void drawMap(RenderTooltipEvent.PostText event, MapData map) {
        ScaledResolution screen = new ScaledResolution(mc);
        int x = Math.max(0, Math.min(event.getX(), screen.getScaledWidth() - 72));
        int y = previewY(event, screen, 72);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 4F, y + 4F, 450F);
        GlStateManager.scale(0.5F, 0.5F, 1F);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);
        mc.getTextureManager().bindTexture(MAP_BACKGROUND);
        Gui.drawModalRectWithCustomSizedTexture(-8, -8, 0, 0, 144, 144, 144, 144);
        mc.entityRenderer.getMapItemRenderer().renderMap(map, false);
        GlStateManager.popMatrix();
    }

    private void drawShulker(RenderTooltipEvent.PostText event, NonNullList<ItemStack> contents) {
        ScaledResolution screen = new ScaledResolution(mc);
        int x = Math.max(0, Math.min(event.getX(), screen.getScaledWidth() - 166));
        int y = previewY(event, screen, 58);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 440F);
        Gui.drawRect(0, 0, 166, 58, 0xF0100010);
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < contents.size(); i++) {
            int left = 2 + i % 9 * 18;
            int top = 2 + i / 9 * 18;
            ItemStack item = contents.get(i);
            if (!item.isEmpty()) {
                mc.getRenderItem().renderItemAndEffectIntoGUI(item, left, top);
                mc.getRenderItem().renderItemOverlays(mc.fontRenderer, item, left, top);
            }
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
        GlStateManager.popMatrix();
    }

    private int previewY(RenderTooltipEvent.PostText event, ScaledResolution screen, int height) {
        int above = event.getY() - height - 5;
        if (above >= 0) {
            return above;
        }
        return Math.max(0, Math.min(event.getY() + event.getHeight() + 5, screen.getScaledHeight() - height));
    }
}
