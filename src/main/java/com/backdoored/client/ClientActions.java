package com.backdoored.client;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.realms.RealmsBridge;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.logging.log4j.Logger;

public final class ClientActions {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Logger logger;
    private Runnable pendingAction;

    ClientActions(Logger logger) {
        this.logger = logger;
    }

    void openMenu(ClientSettings settings, boolean compact) {
        // GuiChat closes itself after dispatching a client command. Open the menu on the next tick.
        pendingAction = () -> {
            GuiScreen parent = menuParent();
            mc.displayGuiScreen(compact ? new ModuleScreen(parent, settings) : new ClickGuiScreen(parent, settings));
        };
    }

    void openAlternate(ClientSettings settings, boolean second) {
        pendingAction = () -> mc.displayGuiScreen(new AlternateScreen(menuParent(), settings, second));
    }

    private GuiScreen menuParent() {
        GuiScreen screen = mc.currentScreen;
        while (screen instanceof ModuleMenu) {
            screen = ((ModuleMenu) screen).parent;
        }
        return screen;
    }

    void openScreen(GuiScreen screen) {
        pendingAction = () -> mc.displayGuiScreen(screen);
    }

    void message(String text) {
        if (mc.player != null) {
            mc.player.sendMessage(new TextComponentString(text));
        }
    }

    String copyCoordinates() {
        if (mc.player == null) {
            return "Join a world to copy coordinates.";
        }
        BlockPos position = mc.player.getPosition();
        GuiScreen.setClipboardString(String.format(Locale.ROOT, "%d, %d, %d",
                position.getX(), position.getY(), position.getZ()));
        return "Coordinates copied to the clipboard.";
    }

    String reloadSound() {
        try {
            SoundManager manager = ReflectionHelper.getPrivateValue(SoundHandler.class,
                    mc.getSoundHandler(), "sndManager", "field_147694_f");
            manager.reloadSoundSystem();
            return "Sound system reloaded.";
        } catch (RuntimeException error) {
            logger.warn("Could not reload the sound system", error);
            return "Could not reload the sound system.";
        }
    }

    void disconnect() {
        pendingAction = this::disconnectNow;
    }

    @SubscribeEvent
    public void nextTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && pendingAction != null) {
            Runnable action = pendingAction;
            pendingAction = null;
            action.run();
        }
    }

    private void disconnectNow() {
        if (mc.world == null) {
            return;
        }
        boolean singleplayer = mc.isIntegratedServerRunning();
        boolean realms = mc.isConnectedToRealms();
        mc.world.sendQuittingDisconnectingPacket();
        mc.loadWorld(null);
        GuiMainMenu menu = new GuiMainMenu();
        if (singleplayer) {
            mc.displayGuiScreen(menu);
        } else if (realms) {
            new RealmsBridge().switchToRealms(menu);
        } else {
            mc.displayGuiScreen(new GuiMultiplayer(menu));
        }
    }
}
