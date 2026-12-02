package com.backdoored.client;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiUtilRenderComponents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class ChatHistory {
    private static final Logger LOG = LogManager.getLogger(Backdoored.ID);
    private final Minecraft mc;
    private Field chat;
    private Field stored;
    private Field drawn;
    private Field scroll;
    private boolean unavailable;

    ChatHistory(Minecraft mc) {
        this.mc = mc;
    }

    void update(boolean enabled) {
        GuiNewChat current = mc.ingameGUI.getChatGUI();
        if (unavailable || enabled == (current instanceof Extended) || !enabled && chat == null) {
            return;
        }
        try {
            if (chat == null) {
                chat = ReflectionHelper.findField(GuiIngame.class, "persistantChatGUI", "field_73840_e");
                stored = ReflectionHelper.findField(GuiNewChat.class, "chatLines", "field_146252_h");
                drawn = ReflectionHelper.findField(GuiNewChat.class, "drawnChatLines", "field_146253_i");
                scroll = ReflectionHelper.findField(GuiNewChat.class, "scrollPos", "field_146250_j");
            }
            if (enabled && current.getClass() != GuiNewChat.class) {
                return;
            }
            GuiNewChat replacement = enabled ? new Extended() : new GuiNewChat(mc);
            List<ChatLine> lines = entries(stored, current);
            entries(stored, replacement).addAll(lines.subList(0, enabled ? lines.size() : Math.min(lines.size(), 100)));
            replacement.getSentMessages().addAll(current.getSentMessages());
            replacement.refreshChat();
            chat.set(mc.ingameGUI, replacement);
        } catch (ReflectiveOperationException | RuntimeException error) {
            unavailable = true;
            LOG.warn("Could not apply InfiniteChatLength", error);
        }
    }

    @SuppressWarnings("unchecked")
    private List<ChatLine> entries(Field field, GuiNewChat screen) {
        try {
            return (List<ChatLine>) field.get(screen);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException(error);
        }
    }

    private final class Extended extends GuiNewChat {
        Extended() {
            super(ChatHistory.this.mc);
        }

        @Override
        public void printChatMessageWithOptionalDeletion(ITextComponent component, int id) {
            if (id != 0) {
                deleteChatLine(id);
            }
            int now = mc.ingameGUI.getUpdateCounter();
            addDrawn(component, id, now);
            entries(stored, this).add(0, new ChatLine(now, component, id));
            LOG.info("[CHAT] {}", component.getUnformattedText().replace("\r", "\\r").replace("\n", "\\n"));
        }

        @Override
        public void refreshChat() {
            entries(drawn, this).clear();
            resetScroll();
            List<ChatLine> lines = entries(stored, this);
            for (int i = lines.size() - 1; i >= 0; i--) {
                ChatLine line = lines.get(i);
                addDrawn(line.getChatComponent(), line.getChatLineID(), line.getUpdatedCounter());
            }
        }

        private void addDrawn(ITextComponent component, int id, int now) {
            int width = MathHelper.floor(getChatWidth() / getChatScale());
            for (ITextComponent part : GuiUtilRenderComponents.splitText(component, width, mc.fontRenderer, false, false)) {
                if (getChatOpen() && isScrolled()) {
                    scroll(1);
                }
                entries(drawn, this).add(0, new ChatLine(now, part, id));
            }
        }

        private boolean isScrolled() {
            try {
                return scroll.getInt(this) > 0;
            } catch (IllegalAccessException error) {
                throw new IllegalStateException(error);
            }
        }
    }
}
