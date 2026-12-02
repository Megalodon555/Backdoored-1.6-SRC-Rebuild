package com.backdoored.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;

final class AlternateScreen extends ModuleMenu {
    private final ClientSettings settings;
    private final boolean second;
    private final List<Row> modules = new ArrayList<>();
    private final List<String> categories = new ArrayList<>();
    private final List<String> open = new ArrayList<>();

    AlternateScreen(GuiScreen parent, ClientSettings settings, boolean second) {
        super(parent);
        this.settings = settings;
        this.second = second;
        for (String category : Module.CATEGORIES) {
            if (!Module.inCategory(category).isEmpty()) {
                categories.add(category);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        modules.clear();
        int columnWidth = second ? 110 : 100;
        int columns = Math.max(1, width / (columnWidth + 2));
        int heightPerColumn = Math.max(46, (height - 10) / ((categories.size() + columns - 1) / columns));
        for (int i = 0; i < categories.size(); i++) {
            String category = categories.get(i);
            int x = 4 + i % columns * (columnWidth + 2);
            int y = 4 + i / columns * heightPerColumn;
            drawRect(x, y, x + columnWidth, y + 14, second ? 0xFFA43837 : 0x55000000);
            drawCenteredString(fontRenderer, category, x + columnWidth / 2, y + 3, 0xFFFFFF);
            if (open.contains(category)) {
                int top = y + 16;
                for (Module module : Module.inCategory(category)) {
                    if (top + 12 > Math.min(height - 2, y + heightPerColumn)) {
                        break;
                    }
                    int color = second ? settings.enabled(module) ? 0xFF26A44E : 0x7F808080
                            : settings.enabled(module) ? 0x9900B300 : 0x33000000;
                    drawRect(x + 2, top, x + columnWidth - 2, top + 12, color);
                    drawCenteredString(fontRenderer, module.label, x + columnWidth / 2, top + 2, 0xFFFFFF);
                    modules.add(new Row(module, x, top, columnWidth));
                    top += 13;
                }
            }
        }
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        for (Row row : modules) {
            if (x >= row.x && x < row.x + row.width && y >= row.y && y < row.y + 12 && button == 0) {
                settings.toggle(row.module);
                return;
            }
        }
        int columnWidth = second ? 110 : 100;
        int columns = Math.max(1, width / (columnWidth + 2));
        int heightPerColumn = Math.max(46, (height - 10) / ((categories.size() + columns - 1) / columns));
        for (int i = 0; i < categories.size(); i++) {
            int left = 4 + i % columns * (columnWidth + 2);
            int top = 4 + i / columns * heightPerColumn;
            if (x >= left && x < left + columnWidth && y >= top && y < top + 14) {
                String category = categories.get(i);
                if (!open.remove(category)) {
                    open.add(category);
                }
                return;
            }
        }
    }

    @Override
    protected void keyTyped(char character, int key) {
        if (key == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static final class Row {
        final Module module;
        final int x;
        final int y;
        final int width;

        Row(Module module, int x, int y, int width) {
            this.module = module;
            this.x = x;
            this.y = y;
            this.width = width;
        }
    }
}
