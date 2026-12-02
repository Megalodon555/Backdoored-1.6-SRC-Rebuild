package com.backdoored.client;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.logging.log4j.Logger;

public final class SignEditor {
    private final ClientSettings settings;
    private final Field sign;
    private BlockPos autoSign;
    private long signDeadline;
    private GuiScreen submit;

    SignEditor(ClientSettings settings, Logger logger) {
        this.settings = settings;
        Field field = null;
        try {
            field = ReflectionHelper.findField(GuiEditSign.class, "tileSign", "field_146848_f");
        } catch (RuntimeException error) {
            logger.warn("Better Sign could not find the vanilla sign editor field", error);
        }
        sign = field;
    }

    void queueSign(BlockPos position) {
        autoSign = position;
        signDeadline = System.nanoTime() + 3_000_000_000L;
    }

    @SubscribeEvent
    public void open(GuiOpenEvent event) throws IllegalAccessException {
        GuiScreen gui = event.getGui();
        if (sign == null || gui == null || gui.getClass() != GuiEditSign.class) {
            return;
        }
        TileEntitySign tile = (TileEntitySign) sign.get(gui);
        if (tile.getPos().equals(autoSign) && System.nanoTime() <= signDeadline) {
            autoSign = null;
            for (int line = 0; line < tile.signText.length; line++) {
                tile.signText[line] = new TextComponentString("test");
            }
            tile.markDirty();
            submit = gui;
        } else if (settings.enabled(Module.BETTER_SIGN)) {
            event.setGui(new BetterSignScreen(tile));
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && submit != null) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.currentScreen == submit) {
                mc.displayGuiScreen(null);
            }
            submit = null;
        }
    }

}
