package com.backdoored.client;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraftforge.client.event.ScreenshotEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.Logger;

public final class ScreenshotModule {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final Logger logger;
    private final ThreadPoolExecutor writer = new ThreadPoolExecutor(0, 1, 10, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(4), task -> {
                Thread thread = new Thread(task, "Backdoored screenshot writer");
                thread.setDaemon(true);
                return thread;
            });

    ScreenshotModule(ClientSettings settings, Logger logger) {
        this.settings = settings;
        this.logger = logger;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void screenshot(ScreenshotEvent event) {
        if (!settings.enabled(Module.BETTER_SCREENSHOT)) {
            return;
        }
        BufferedImage image = event.getImage();
        Path target = event.getScreenshotFile().toPath();
        try {
            writer.execute(() -> save(image, target));
        } catch (RejectedExecutionException queueFull) {
            return;
        }
        event.setResultMessage(new TextComponentString("Saving screenshot..."));
        event.setCanceled(true);
    }

    private void save(BufferedImage image, Path target) {
        ITextComponent message;
        try {
            Path saved = write(image, target);
            File file = saved.toFile();
            ITextComponent link = new TextComponentString(file.getName());
            link.getStyle().setUnderlined(true).setClickEvent(
                    new ClickEvent(ClickEvent.Action.OPEN_FILE, file.getAbsolutePath()));
            message = new TextComponentTranslation("screenshot.success", link);
        } catch (IOException | RuntimeException error) {
            logger.warn("Could not save screenshot to {}", target, error);
            message = new TextComponentTranslation("screenshot.failure", error.getMessage());
        }
        ITextComponent result = message;
        mc.addScheduledTask(() -> mc.ingameGUI.getChatGUI().printChatMessage(result));
    }

    private Path write(BufferedImage image, Path target) throws IOException {
        Path path = target;
        for (int suffix = 2; ; suffix++) {
            OutputStream file;
            try {
                file = Files.newOutputStream(path, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            } catch (FileAlreadyExistsException collision) {
                String name = target.getFileName().toString();
                String base = name.endsWith(".png") ? name.substring(0, name.length() - 4) : name;
                path = target.resolveSibling(base + "_" + suffix + ".png");
                continue;
            }
            try (OutputStream output = file) {
                if (!ImageIO.write(image, "png", output)) {
                    throw new IOException("PNG writer unavailable");
                }
                return path;
            } catch (IOException | RuntimeException error) {
                Files.deleteIfExists(path);
                throw error;
            }
        }
    }
}
