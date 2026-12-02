package com.backdoored.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

final class ClickGuiScreen extends ModuleMenu {
    private static final int WIDTH = 100;
    private static final int HEADER = 20;
    private static final int RED = 0xFFFF0000;
    private static final int VIOLET = 0xFF3300E5;
    private static final int ORANGE = 0xFFFF6600;
    private static final int WHITE = 0xFFFFFFFF;

    private final ClientSettings settings;
    private final List<String> panels;
    private final List<Row> rows = new ArrayList<>();
    private String draggingPanel;
    private int grabX;
    private int grabY;
    private Row slider;
    private Option editing;
    private GuiTextField editor;
    private int scroll;

    ClickGuiScreen(GuiScreen parent, ClientSettings settings) {
        super(parent);
        this.settings = settings;
        panels = settings.panelOrder();
    }

    @Override
    public void initGui() {
        allowUserInput = true;
        for (String category : panels) {
            ClientSettings.Panel panel = settings.panel(category);
            panel.move(clamp(panel.x(), width - 18), clamp(panel.y(), height - HEADER));
        }
    }

    private static int clamp(int value, int maximum) {
        return Math.max(0, Math.min(value, maximum));
    }

    private void layout() {
        rows.clear();
        for (String category : panels) {
            ClientSettings.Panel panel = settings.panel(category);
            rows.add(new Row(category, null, null, category, panel.x(), panel.y(), HEADER, RED, WHITE));
            if (!panel.open()) {
                continue;
            }
            int y = panel.y() + HEADER - scroll;
            for (Module module : Module.inCategory(category)) {
                int rowHeight = rowHeight(module.label, HEADER);
                if (y >= panel.y() + HEADER) {
                    rows.add(new Row(category, module, null, module.label, panel.x(), y, rowHeight, VIOLET,
                            settings.enabled(module) ? RED : WHITE));
                    if (module == settings.expandedModule()) {
                        addOptions(category, module, panel.x(), y);
                    }
                }
                y += rowHeight;
            }
        }
    }

    private void addOptions(String category, Module module, int panelX, int y) {
        int x = panelX + 2 * WIDTH <= width ? panelX + WIDTH : Math.max(0, panelX - WIDTH);
        for (Option option : settings.options(module)) {
            String label = option.label + ": " + (option == editing && editor == null ? "..." : settings.value(option));
            int height = rowHeight(label, 12);
            rows.add(new Row(category, module, option, label, x, y, height, ORANGE, WHITE));
            y += height;
        }
    }

    private int rowHeight(String text, int base) {
        int lines = fontRenderer.listFormattedStringToWidth(text, WIDTH - 2).size();
        return lines > 1 ? lines * fontRenderer.FONT_HEIGHT + 15 : base;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.world == null) {
            drawBackground(0);
        }
        if (draggingPanel != null) {
            settings.panel(draggingPanel).move(clamp(mouseX - grabX, width - 18), clamp(mouseY - grabY, height - HEADER));
        }
        if (slider != null) {
            setSlider(slider, mouseX);
        }
        layout();
        for (Row row : rows) {
            if (row.y >= height) {
                continue;
            }
            drawRect(row.x, row.y, row.x + WIDTH, row.y + row.height, row.border);
            drawRect(row.x + 1, row.y + 1, row.x + WIDTH - 1, row.y + row.height - 1, 0xFF000000);
            List<String> lines = fontRenderer.listFormattedStringToWidth(row.label, WIDTH - 2);
            int textY = row.y + (row.height - lines.size() * fontRenderer.FONT_HEIGHT) / 2;
            for (String line : lines) {
                fontRenderer.drawString(line, row.x + (WIDTH - fontRenderer.getStringWidth(line)) / 2, textY, row.textColor);
                textY += fontRenderer.FONT_HEIGHT;
            }
            if (row.option != null && isSlider(row.option)) {
                Option option = row.option;
                double fraction = (settings.decimal(option) - option.minimum) / (option.maximum - option.minimum);
                int fill = (int) Math.round((WIDTH - 2) * fraction);
                drawRect(row.x + 1, row.y + row.height - 2, row.x + 1 + fill, row.y + row.height - 1, WHITE);
            }
        }
        Row hover = hit(mouseX, mouseY);
        if (hover != null && hover.module != null && hover.option == null && editor == null) {
            int x = Math.min(mouseX + 5, width - fontRenderer.getStringWidth(hover.module.description) - 2);
            int y = Math.min(mouseY + 5, height - fontRenderer.FONT_HEIGHT - 2);
            drawRect(x, y, x + fontRenderer.getStringWidth(hover.module.description) + 2, y + fontRenderer.FONT_HEIGHT + 2, WHITE);
            fontRenderer.drawString(hover.module.description, x + 1, y + 1, 0xFF000000);
        }
        if (editor != null) {
            editor.drawTextBox();
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private Row hit(int x, int y) {
        for (int i = rows.size() - 1; i >= 0; i--) {
            Row row = rows.get(i);
            if (x >= row.x && x < row.x + WIDTH && y >= row.y && y < row.y + row.height) {
                return row;
            }
        }
        return null;
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        if (editor != null) {
            editor.mouseClicked(x, y, button);
            return;
        }
        layout();
        Row row = hit(x, y);
        if (row == null) {
            return;
        }
        settings.raisePanel(row.category);
        if (row.option != null) {
            edit(row, x, button);
        } else if (row.module != null) {
            if (button == 0) {
                settings.toggle(row.module);
            } else if (button == 1) {
                settings.expandModule(settings.expandedModule() == row.module ? null : row.module);
            }
        } else {
            ClientSettings.Panel panel = settings.panel(row.category);
            if (button == 0) {
                draggingPanel = row.category;
                grabX = x - panel.x();
                grabY = y - panel.y();
            } else if (button == 1) {
                panel.toggle();
                if (!panel.open() && settings.expandedModule() != null
                        && settings.expandedModule().category.equals(row.category)) {
                    settings.expandModule(null);
                }
                scroll = 0;
                settings.save();
            }
        }
    }

    private void edit(Row row, int x, int button) {
        Option option = row.option;
        if (option.kind == Option.Kind.BIND) {
            if (button == 1) {
                settings.set(option, "NONE");
                settings.save();
                editing = null;
            } else if (button == 0) {
                editing = option;
            }
            return;
        }
        if (button != 0) {
            return;
        }
        if (isSlider(option)) {
            slider = row;
            setSlider(row, x);
        } else if (option.kind == Option.Kind.TOGGLE) {
            settings.set(option, String.valueOf(!settings.flag(option)));
            settings.save();
        } else if (option.kind == Option.Kind.CHOICE) {
            int previous = Arrays.asList(option.choices).indexOf(settings.value(option)) - 1;
            settings.set(option, option.choices[Math.floorMod(previous, option.choices.length)]);
            settings.save();
        } else if (option.kind == Option.Kind.TEXT) {
            editing = option;
            editor = new GuiTextField(0, fontRenderer, row.x + 1, row.y, WIDTH - 2, 14);
            editor.setMaxStringLength(256);
            editor.setText(settings.value(option));
            editor.setFocused(true);
        }
    }

    private static boolean isSlider(Option option) {
        return option.kind == Option.Kind.INTEGER || option.kind == Option.Kind.DECIMAL;
    }

    private void setSlider(Row row, int mouseX) {
        double fraction = clamp(mouseX - row.x, WIDTH - 1) / (double) (WIDTH - 1);
        Option option = row.option;
        settings.set(option, String.valueOf(option.minimum + fraction * (option.maximum - option.minimum)));
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        draggingPanel = null;
        slider = null;
        settings.save();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && editor == null) {
            int maxScroll = 0;
            for (String category : panels) {
                ClientSettings.Panel panel = settings.panel(category);
                if (panel.open()) {
                    int end = panel.y() + HEADER;
                    for (Module module : Module.inCategory(category)) {
                        end += rowHeight(module.label, HEADER);
                    }
                    maxScroll = Math.max(maxScroll, end - height + HEADER);
                }
            }
            scroll = clamp(scroll - Integer.signum(wheel) * HEADER, maxScroll);
        }
    }

    @Override
    protected void keyTyped(char character, int key) {
        if (editing != null) {
            if (editor == null) {
                if (key != Keyboard.KEY_ESCAPE) {
                    settings.set(editing, Keyboard.getKeyName(key));
                }
                editing = null;
            } else if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
                if (key != Keyboard.KEY_ESCAPE) {
                    settings.set(editing, editor.getText());
                }
                editing = null;
                editor = null;
            } else {
                editor.textboxKeyTyped(character, key);
            }
            settings.save();
        } else if (key == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        settings.save();
    }

    private static final class Row {
        final String category;
        final Module module;
        final Option option;
        final String label;
        final int x;
        final int y;
        final int height;
        final int border;
        final int textColor;

        Row(String category, Module module, Option option, String label, int x, int y, int height, int border, int textColor) {
            this.category = category;
            this.module = module;
            this.option = option;
            this.label = label;
            this.x = x;
            this.y = y;
            this.height = height;
            this.border = border;
            this.textColor = textColor;
        }
    }
}
