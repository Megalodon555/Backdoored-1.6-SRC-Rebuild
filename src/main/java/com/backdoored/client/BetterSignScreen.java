package com.backdoored.client;

import java.io.IOException;
import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import org.lwjgl.input.Keyboard;

final class BetterSignScreen extends GuiEditSign {
    private static final int DONE = 4;
    private static final int CANCEL = 5;
    private static final int SHIFT = 6;
    private static final int CLEAR = 7;

    private final TileEntitySign sign;
    private final ITextComponent[] original;
    private final GuiTextField[] fields;
    private static int selectedLine;

    BetterSignScreen(TileEntitySign sign) {
        super(sign);
        this.sign = sign;
        original = sign.signText.clone();
        fields = new GuiTextField[original.length];
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.clear();
        int center = width / 2;
        int fieldWidth = Math.min(120, width - center - 5);
        int firstLine = Math.max(26, Math.min(75, height - 122));
        int lineSpacing = height >= 190 ? 24 : 18;
        int buttonY = Math.min(height / 4 + 120, height - 20);
        for (int i = 0; i < fields.length; i++) {
            GuiTextField field = new GuiTextField(i, fontRenderer, center + 4, firstLine + i * lineSpacing,
                    fieldWidth, lineSpacing - 4);
            field.setMaxStringLength(100);
            field.setText(sign.signText[i].getUnformattedText());
            field.setValidator(this::fits);
            fields[i] = field;
        }
        fields[selectedLine].setFocused(true);
        addButton(new GuiButton(DONE, center + 5, buttonY, fieldWidth, 20, "Done"));
        addButton(new GuiButton(CANCEL, center - 5 - fieldWidth, buttonY, fieldWidth, 20, "Cancel"));
        addButton(new GuiButton(SHIFT, center - 41, firstLine + 3 * lineSpacing, 40, 20, "Shift"));
        addButton(new GuiButton(CLEAR, center - 41, firstLine + 2 * lineSpacing, 40, 20, "Clear"));
    }

    private boolean fits(String text) {
        return fontRenderer.getStringWidth(text) <= 90 && text.equals(ChatAllowedCharacters.filterAllowedCharacters(text));
    }

    @Override
    public void updateScreen() {
        for (GuiTextField field : fields) {
            field.updateCursorCounter();
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        if (mc.currentScreen == this && button == 0) {
            for (GuiTextField field : fields) {
                field.mouseClicked(mouseX, mouseY, button);
                if (field.isFocused()) {
                    selectedLine = field.getId();
                }
            }
            fields[selectedLine].setFocused(true);
        }
    }

    @Override
    protected void keyTyped(char character, int key) {
        switch (key) {
            case Keyboard.KEY_ESCAPE:
                finish();
                return;
            case Keyboard.KEY_TAB:
                focus(isShiftKeyDown() ? -1 : 1);
                return;
            case Keyboard.KEY_UP:
                focus(-1);
                return;
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_NUMPADENTER:
            case Keyboard.KEY_DOWN:
                focus(1);
                return;
            default:
                GuiTextField field = fields[selectedLine];
                String before = field.getText();
                field.textboxKeyTyped(character, key);
                if (!before.equals(field.getText())) {
                    sign.signText[selectedLine] = new TextComponentString(field.getText());
                }
        }
    }

    private void focus(int delta) {
        fields[selectedLine].setFocused(false);
        selectedLine = Math.floorMod(selectedLine + delta, fields.length);
        fields[selectedLine].setFocused(true);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case CANCEL:
                System.arraycopy(original, 0, sign.signText, 0, original.length);
                finish();
                break;
            case DONE:
                finish();
                break;
            case SHIFT:
                ITextComponent[] previous = sign.signText.clone();
                int offset = isShiftKeyDown() ? 1 : -1;
                for (int i = 0; i < fields.length; i++) {
                    setLine(i, previous[Math.floorMod(i + offset, fields.length)]);
                }
                break;
            case CLEAR:
                for (int i = 0; i < fields.length; i++) {
                    setLine(i, new TextComponentString(""));
                }
                break;
            default:
                break;
        }
    }

    private void setLine(int line, ITextComponent text) {
        fields[line].setText(text.getUnformattedText());
        sign.signText[line] = text;
    }

    private void finish() {
        sign.markDirty();
        mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, I18n.format("sign.edit"), width / 2, Math.min(40, height / 5), 0xFFFFFF);
        drawPreview();
        for (GuiTextField field : fields) {
            field.drawTextBox();
        }
        // The superclass renders the vanilla full-size preview, so draw only our buttons.
        for (GuiButton button : buttonList) {
            button.drawButton(mc, mouseX, mouseY, partialTicks);
        }
    }

    private void drawPreview() {
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(width / 2F - 63, 0, 50);
            GlStateManager.scale(-93.75F, -93.75F, -93.75F);
            GlStateManager.rotate(180, 0, 1, 0);
            Block block = sign.getBlockType();
            int metadata = sign.getBlockMetadata();
            if (block == Blocks.STANDING_SIGN) {
                GlStateManager.rotate(metadata * 360F / 16F, 0, 1, 0);
                GlStateManager.translate(0, -1.0625F, 0);
            } else {
                float angle = metadata == 2 ? 180 : metadata == 4 ? 90 : metadata == 5 ? -90 : 0;
                GlStateManager.rotate(angle, 0, 1, 0);
                GlStateManager.translate(0, -0.7625F, 0);
            }
            sign.lineBeingEdited = -1;
            TileEntityRendererDispatcher.instance.render(sign, -0.5D, -0.75D, -0.5D, 0);
        } finally {
            GlStateManager.popMatrix();
        }
    }
}
