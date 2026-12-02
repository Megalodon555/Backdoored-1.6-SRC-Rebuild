package com.backdoored.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

public final class OriginalHud {
    private static final ResourceLocation LOGO = new ResourceLocation(Backdoored.ID, "textures/backdoored-standard-client.png");
    private static final int PANEL_BACKGROUND = 0xAF000000;
    private static final int PANEL_BORDER = 0xFF000000;
    private static final int SELECTED = 0xC826A44E;
    private static final int ENABLED = 0xC8A43837;
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final List<String> categories;
    private int category;
    private int module;
    private boolean open;

    OriginalHud(ClientSettings settings) {
        this.settings = settings;
        categories = new ArrayList<>(Arrays.asList(Module.CATEGORIES));
        categories.removeIf(name -> Module.inCategory(name).isEmpty());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void draw(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.EXPERIENCE || mc.player == null
                || mc.gameSettings.hideGUI) {
            return;
        }
        if (settings.enabled(Module.HUD)) {
            drawHud(event.getResolution());
        }
        if (settings.enabled(Module.TAB_GUI)) {
            drawTab();
        }
    }

    private void drawHud(ScaledResolution resolution) {
        boolean icon = settings.flag(Option.HUD_ICON);
        int color = settings.flag(Option.HUD_RAINBOW)
                ? VisualHooks.rainbowColor() : 0xFFFF0000;
        if (icon) {
            mc.getTextureManager().bindTexture(LOGO);
            GlStateManager.color(1, 1, 1, 1);
            Gui.drawScaledCustomSizeModalRect(1, 1, 0, 0, 208, 208, 30, 30, 208, 208);
        }
        if (settings.flag(Option.HUD_WATERMARK)) {
            mc.fontRenderer.drawStringWithShadow("Backdoored 1.6 Keplerqq", icon ? 32 : 2, 2, color);
        }
        if (!settings.flag(Option.HUD_LIST)) {
            return;
        }
        List<Module> drawn = new ArrayList<>();
        for (Module candidate : Module.STARTUP_ORDER) {
            if (settings.enabled(candidate) && settings.visible(candidate)) {
                drawn.add(candidate);
            }
        }
        if ("Length".equals(settings.value(Option.HUD_ORDER))) {
            drawn.sort(Comparator.<Module>comparingInt(m -> mc.fontRenderer.getStringWidth(m.label)).reversed());
        } else {
            drawn.sort(Comparator.comparing(candidate -> candidate.label));
        }
        String align = settings.value(Option.HUD_ALIGN);
        boolean bottom = align.startsWith("Bot");
        boolean right = align.endsWith("right");
        boolean custom = "Custom".equals(align);
        int y = custom ? settings.integer(Option.HUD_Y) + 2
                : bottom ? resolution.getScaledHeight() - mc.fontRenderer.FONT_HEIGHT - 2 : 2;
        for (Module candidate : drawn) {
            int x = custom ? settings.integer(Option.HUD_X)
                    : right ? resolution.getScaledWidth() - mc.fontRenderer.getStringWidth(candidate.label) : 2;
            mc.fontRenderer.drawStringWithShadow(candidate.label, x, y, color);
            y += bottom ? -10 : 10;
        }
    }

    private void drawTab() {
        int x = settings.integer(Option.TAB_X);
        int y = settings.integer(Option.TAB_Y);
        int rowHeight = mc.fontRenderer.FONT_HEIGHT + 3;
        int width = categories.stream().mapToInt(mc.fontRenderer::getStringWidth).max().orElse(0) + 4;
        drawPanel(x, y, width, rowHeight * categories.size());
        for (int i = 0; i < categories.size(); i++) {
            int top = y + i * rowHeight;
            if (i == category) {
                Gui.drawRect(x - 1, top, x + width, top + rowHeight - 1, SELECTED);
                if (open) {
                    drawModules(x + width, top, rowHeight, Module.inCategory(categories.get(i)));
                }
            }
            mc.fontRenderer.drawString(categories.get(i), x + 2, top + 2, 0xFFFFFF);
        }
    }

    private void drawModules(int x, int y, int rowHeight, List<Module> modules) {
        int width = modules.stream().mapToInt(entry -> mc.fontRenderer.getStringWidth(entry.label)).max().orElse(0) + 4;
        drawPanel(x, y, width, rowHeight * modules.size());
        for (int i = 0; i < modules.size(); i++) {
            Module entry = modules.get(i);
            int top = y + i * rowHeight;
            if (settings.enabled(entry) || i == module) {
                Gui.drawRect(x, top, x + width, top + rowHeight - 1, settings.enabled(entry) ? ENABLED : SELECTED);
            }
            mc.fontRenderer.drawString(entry.label, x + 2, top + 2, 0xFFFFFF);
        }
    }

    private static void drawPanel(int x, int y, int width, int height) {
        Gui.drawRect(x, y, x + width, y + height, PANEL_BACKGROUND);
        Gui.drawRect(x, y, x + width + 1, y + 1, PANEL_BORDER);
        Gui.drawRect(x, y + height, x + width + 1, y + height + 1, PANEL_BORDER);
        Gui.drawRect(x, y + 1, x + 1, y + height, PANEL_BORDER);
        Gui.drawRect(x + width, y + 1, x + width + 1, y + height, PANEL_BORDER);
    }

    @SubscribeEvent
    public void keyInput(InputEvent.KeyInputEvent event) {
        if (!settings.enabled(Module.TAB_GUI) || mc.player == null || mc.currentScreen != null || !Keyboard.getEventKeyState()) {
            return;
        }
        navigate(Keyboard.getEventKey());
    }

    void navigate(int key) {
        List<Module> modules = Module.inCategory(categories.get(category));
        switch (key) {
            case Keyboard.KEY_UP:
            case Keyboard.KEY_DOWN:
                int delta = key == Keyboard.KEY_UP ? -1 : 1;
                if (open) {
                    module = Math.floorMod(module + delta, modules.size());
                } else {
                    category = Math.floorMod(category + delta, categories.size());
                }
                break;
            case Keyboard.KEY_LEFT:
                open = false;
                break;
            case Keyboard.KEY_RIGHT:
            case Keyboard.KEY_RETURN:
                if (open) {
                    settings.toggle(modules.get(module));
                } else {
                    module = 0;
                    open = true;
                }
                break;
            default:
                break;
        }
    }
}
