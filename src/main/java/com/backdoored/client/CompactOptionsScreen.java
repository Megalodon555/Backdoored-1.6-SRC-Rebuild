package com.backdoored.client;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraftforge.fml.client.config.GuiSlider;
import org.lwjgl.input.Keyboard;

final class CompactOptionsScreen extends GuiScreen {
    private final GuiScreen parent;
    private final ClientSettings settings;
    private final Module module;
    private Option editing;
    private GuiTextField editor;
    private int page;
    private int pageSize;

    CompactOptionsScreen(GuiScreen parent, ClientSettings settings, Module module) {
        this.parent = parent;
        this.settings = settings;
        this.module = module;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        List<Option> options = settings.options(module);
        pageSize = Math.max(1, (height - 72) / 22);
        page = Math.min(page, (options.size() - 1) / pageSize);
        int menuWidth = Math.min(width - 16, 236);
        int left = (width - menuWidth) / 2;
        int from = page * pageSize;
        for (int i = from; i < Math.min(from + pageSize, options.size()); i++) {
            Option option = options.get(i);
            int y = 35 + (i - from) * 22;
            if (option.kind == Option.Kind.INTEGER || option.kind == Option.Kind.DECIMAL) {
                GuiSlider slider = new GuiSlider(i, left, y, menuWidth, 20, option.label + ": ", "",
                        option.minimum, option.maximum, settings.decimal(option), option.kind == Option.Kind.DECIMAL, true,
                        value -> settings.set(option, String.valueOf(value.getValue())));
                slider.precision = 4;
                addButton(slider);
            } else {
                addButton(new GuiButton(i, left, y, menuWidth, 20, option.label + ": " + settings.value(option)));
            }
        }
        int part = menuWidth / 3;
        addButton(new GuiButton(-1, left, height - 31, part - 2, 20, "<")).enabled = page > 0;
        addButton(new GuiButton(-2, left + part, height - 31, part - 2, 20, "Done"));
        addButton(new GuiButton(-3, left + 2 * part, height - 31, part - 2, 20, ">"))
                .enabled = (page + 1) * pageSize < options.size();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == -2) {
            mc.displayGuiScreen(parent);
        } else if (button.id < 0) {
            page += button.id == -1 ? -1 : 1;
            initGui();
        } else if (!(button instanceof GuiSlider)) {
            Option option = settings.options(module).get(button.id);
            if (option.kind == Option.Kind.TOGGLE) {
                settings.set(option, String.valueOf(!settings.flag(option)));
            } else if (option.kind == Option.Kind.CHOICE) {
                int index = Arrays.asList(option.choices).indexOf(settings.value(option));
                settings.set(option, option.choices[(index + 1) % option.choices.length]);
            } else {
                editing = option;
                if (option.kind == Option.Kind.TEXT) {
                    editor = new GuiTextField(0, fontRenderer, button.x + 2, button.y, button.width - 4, 20);
                    editor.setMaxStringLength(256);
                    editor.setText(settings.value(option));
                    editor.setFocused(true);
                }
                return;
            }
            settings.save();
            initGui();
        }
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        if (editor != null) {
            editor.mouseClicked(x, y, button);
        } else if (editing == null) {
            super.mouseClicked(x, y, button);
        }
    }

    @Override
    protected void keyTyped(char character, int key) {
        if (editing == null) {
            if (key == Keyboard.KEY_ESCAPE) {
                mc.displayGuiScreen(parent);
            }
            return;
        }
        if (editor != null && key != Keyboard.KEY_RETURN && key != Keyboard.KEY_NUMPADENTER && key != Keyboard.KEY_ESCAPE) {
            editor.textboxKeyTyped(character, key);
            return;
        }
        if (key != Keyboard.KEY_ESCAPE) {
            String value = editor != null ? editor.getText()
                    : key == Keyboard.KEY_BACK || key == Keyboard.KEY_DELETE ? "NONE" : Keyboard.getKeyName(key);
            settings.set(editing, value);
            settings.save();
        }
        editing = null;
        editor = null;
        initGui();
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        settings.save();
    }

    @Override
    public void onGuiClosed() {
        settings.save();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, editing != null && editor == null ? "Press a key (Delete clears the bind)"
                : module.label + " settings", width / 2, 16, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (editor != null) {
            editor.drawTextBox();
        }
    }
}
