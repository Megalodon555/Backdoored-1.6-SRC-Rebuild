package com.backdoored.client;

import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

@Mod(modid = Backdoored.ID, name = "Backdoored", version = Backdoored.VERSION,
        acceptedMinecraftVersions = "[1.12.2]", clientSideOnly = true, acceptableRemoteVersions = "*")
public final class Backdoored {
    public static final String ID = "backdoored";
    public static final String VERSION = "1.6-rebuilt";
    private static final int MENU_BUTTON = 60512;

    private ClientSettings settings;
    private Friends friends;
    private File gameDirectory;
    private Logger logger;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        gameDirectory = event.getModConfigurationDirectory().getParentFile();
        settings = new ClientSettings(event.getSuggestedConfigurationFile(),
                new File(gameDirectory, "Backdoored/config.json"), logger);
        VisualHooks.initialize(settings);
        friends = new Friends(new File(gameDirectory, "Backdoored").toPath(), logger);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ClientActions actions = new ClientActions(logger);
        settings.action(Module.CLICK_GUI, () -> actions.openMenu(settings, false));
        settings.action(Module.COMPACT_GUI, () -> actions.openMenu(settings, true));
        settings.action(Module.LATE_MATT_GUI, () -> actions.openAlternate(settings, false));
        settings.action(Module.GUI_2, () -> actions.openAlternate(settings, true));
        settings.action(Module.GRAB_COORDS, () -> actions.message(actions.copyCoordinates()));
        settings.action(Module.RELOAD_SOUND, () -> actions.message(actions.reloadSound()));
        settings.action(Module.DISCONNECT, actions::disconnect);
        UtilityModules utilities = new UtilityModules(settings);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(actions);
        MinecraftForge.EVENT_BUS.register(new RenderModules(settings, utilities, friends));
        MinecraftForge.EVENT_BUS.register(new ProjectedEsp(settings));
        MinecraftForge.EVENT_BUS.register(new HudModules(settings));
        MinecraftForge.EVENT_BUS.register(new OriginalHud(settings));
        MinecraftForge.EVENT_BUS.register(utilities);
        MinecraftForge.EVENT_BUS.register(new PlayerModules(settings));
        MinecraftForge.EVENT_BUS.register(new ItemPreviews(settings));
        MinecraftForge.EVENT_BUS.register(new ScreenshotModule(settings, logger));
        SignEditor signEditor = new SignEditor(settings, logger);
        CombatModules combat = new CombatModules(settings, friends, signEditor);
        Builder builder = new Builder(combat);
        BackdooredCommand commands = new BackdooredCommand(settings, actions, friends, combat, builder);
        ClientCommandHandler.instance.registerCommand(commands);
        MinecraftForge.EVENT_BUS.register(commands);
        MinecraftForge.EVENT_BUS.register(builder);
        MinecraftForge.EVENT_BUS.register(signEditor);
        MinecraftForge.EVENT_BUS.register(combat);
        MinecraftForge.EVENT_BUS.register(new CrystalModule(settings, friends));
        MinecraftForge.EVENT_BUS.register(new GameplayModules(settings, logger, gameDirectory));
        MinecraftForge.EVENT_BUS.register(new ChatModules(settings, gameDirectory));
        MinecraftForge.EVENT_BUS.register(new LocalWorldModules(settings));
        MinecraftForge.EVENT_BUS.register(new MovementModules(settings));
        MinecraftForge.EVENT_BUS.register(new SwingConsole(settings));
        settings.action(Module.AUTO_SIGN, combat::startSign);
        settings.action(Module.AUTO_WITHER, combat::startWither);
        settings.action(Module.DONKEY_DROP, combat::dropMountItems);
        Display.setTitle("Backdoored 1.6");
        logger.info("Backdoored {} initialized", VERSION);
    }

    @SubscribeEvent
    public void keyInput(InputEvent.KeyInputEvent event) {
        if (!Keyboard.getEventKeyState() || Keyboard.isRepeatEvent()
                || Keyboard.getEventKey() == Keyboard.KEY_NONE || Minecraft.getMinecraft().currentScreen != null) {
            return;
        }
        for (Module module : Module.ALL) {
            if (settings.bind(module) == Keyboard.getEventKey()) {
                settings.toggle(module);
            }
        }
    }

    @SubscribeEvent
    public void addMenuButton(GuiScreenEvent.InitGuiEvent.Post event) {
        if (event.getGui() instanceof GuiMainMenu) {
            event.getButtonList().add(new GuiButton(MENU_BUTTON, 6, 6, 96, 20, "Backdoored"));
        }
    }

    @SubscribeEvent
    public void openMenu(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.getGui() instanceof GuiMainMenu && event.getButton().id == MENU_BUTTON) {
            event.setCanceled(true);
            Minecraft.getMinecraft().displayGuiScreen(new ClickGuiScreen(event.getGui(), settings));
        }
    }
}
