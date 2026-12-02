package com.backdoored.client;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;

final class ModuleScreen extends ModuleMenu {
    private static final ResourceLocation LOGO = new ResourceLocation(Backdoored.ID, "textures/backdoored-standard-client.png");
    private static final int PREVIOUS = -1;
    private static final int NEXT = -2;
    private static final int CLOSE = -3;

    private final ClientSettings settings;
    private int page;
    private int rows;

    ModuleScreen(GuiScreen parent, ClientSettings settings) {
        super(parent);
        this.settings = settings;
    }

    @Override
    public void initGui() {
        rows = Math.max(1, (height - 88) / 22);
        page = Math.min(page, (Module.ALL.length - 1) / rows);
        updateButtons();
    }

    private void updateButtons() {
        buttonList.clear();
        int menuWidth = Math.min(width - 16, 236);
        int left = (width - menuWidth) / 2;
        int first = page * rows;
        int limit = Math.min(first + rows, Module.ALL.length);
        for (int i = first; i < limit; i++) {
            Module module = Module.ALL[i];
            String state = settings.enabled(module) ? "ON" : "OFF";
            addButton(new GuiButton(i, left, 42 + (i - first) * 22, menuWidth, 20,
                    module.label + ": " + state));
        }
        int buttonWidth = menuWidth / 3;
        addButton(new GuiButton(PREVIOUS, left, height - 31, buttonWidth - 2, 20, "<")).enabled = page > 0;
        addButton(new GuiButton(CLOSE, left + buttonWidth, height - 31, buttonWidth - 2, 20, "Done"));
        addButton(new GuiButton(NEXT, left + buttonWidth * 2, height - 31, buttonWidth - 2, 20, ">"))
                .enabled = limit < Module.ALL.length;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == CLOSE) {
            mc.displayGuiScreen(parent);
            return;
        }
        if (button.id == PREVIOUS) {
            page--;
        } else if (button.id == NEXT) {
            page++;
        } else {
            settings.toggle(Module.ALL[button.id]);
        }
        updateButtons();
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        if (button == 1) {
            for (GuiButton row : buttonList) {
                if (row.id >= 0 && row.mousePressed(mc, x, y)) {
                    mc.displayGuiScreen(new CompactOptionsScreen(this, settings, Module.ALL[row.id]));
                    return;
                }
            }
        }
        super.mouseClicked(x, y, button);
    }

    @Override
    protected void keyTyped(char character, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        } else {
            super.keyTyped(character, key);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        mc.getTextureManager().bindTexture(LOGO);
        GlStateManager.color(1, 1, 1, 1);
        drawModalRectWithCustomSizedTexture(width / 2 - 75, 8, 0, 0, 24, 24, 24, 24);
        drawCenteredString(fontRenderer, "Backdoored " + Backdoored.VERSION, width / 2 + 14, 16, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
        for (GuiButton button : buttonList) {
            if (button.id >= 0 && button.isMouseOver()) {
                Module module = Module.ALL[button.id];
                drawHoveringText(fontRenderer.listFormattedStringToWidth(
                        module.category + ": " + module.description, Math.min(196, width - 16)), mouseX, mouseY);
                break;
            }
        }
    }
}
