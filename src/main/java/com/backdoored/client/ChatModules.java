package com.backdoored.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.ScreenshotEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;

public final class ChatModules {
    private static final Map<String, String> CHAV = new HashMap<>();
    private static final Map<Integer, Integer> LEET = new HashMap<>();

    static {
        String[] dictionary = {"the=te", "check=czech", "your=ur", "me= i", "i= me", "ok=k", "inter=intre",
                "family=fam", "crystal=cyrtal", "i'm=me is", "im=me is", "racist=rasist", "to=2", "have=av",
                "32k=32kay", "32ks=32kays", "hause=horse", "house=horse", "hausemaster=horsemaster",
                "housemaster=horsemaster", "jesus=jebus", "spawn=spwan", "cookiedragon=cookiewagon",
                "cookiedragon234=cookiewagon234", "tigermouthbear=tigressmouthbear", "carbolemons=carbonlenons", "give=gib"};
        for (String word : dictionary) {
            String[] pair = word.split("=", 2);
            CHAV.put(pair[0], pair[1]);
        }
        String source = "abeilostz";
        String replacements = "483110575";
        for (int i = 0; i < source.length(); i++) {
            LEET.put((int) source.charAt(i), (int) replacements.charAt(i));
        }
    }

    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final ChatHistory history;
    private WorldClient world;
    private Vec3d anchor;
    private long nextAnnouncement;
    private long nextReply;
    private long nextBot;
    private final Path botFile;
    private Map<String, String> botRules;

    ChatModules(ClientSettings settings, File gameDirectory) {
        this.settings = settings;
        history = new ChatHistory(mc);
        botFile = gameDirectory.toPath().resolve("Backdoored/chatbot.json");
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void modify(ClientChatEvent event) {
        String message = event.getMessage();
        if (!settings.enabled(Module.CHAT_MODIFIER) || message.startsWith("/") || message.startsWith("!")) {
            return;
        }
        if (settings.flag(Option.CHAT_EMPHASIZE)) {
            message = message.replace(" ", "").toUpperCase(Locale.ROOT).codePoints()
                    .mapToObj(cp -> new String(Character.toChars(cp))).collect(Collectors.joining(" "));
        }
        if (settings.flag(Option.CHAT_REVERSE)) {
            message = new StringBuilder(message).reverse().toString();
        }
        if (settings.flag(Option.CHAT_CHAV)) {
            message = Arrays.stream(message.split(" ", -1)).map(word -> CHAV.getOrDefault(word.toLowerCase(Locale.ROOT), word))
                    .collect(Collectors.joining(" "));
        }
        if (settings.flag(Option.CHAT_ENGLISH)) {
            message = Arrays.stream(message.split(" ", -1)).map(word -> word.isEmpty() ? word
                    : word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1)).collect(Collectors.joining(" "));
        }
        if (settings.flag(Option.CHAT_LEET)) {
            message = message.codePoints().mapToObj(cp -> new String(Character.toChars(LEET.getOrDefault(
                    Character.toLowerCase(cp), cp)))).collect(Collectors.joining());
        }
        if (settings.flag(Option.CHAT_DISABLED)) {
            message = "\u267f" + message + "\u267f";
        }
        if (settings.flag(Option.CHAT_FANCY)) {
            message = message.codePoints().mapToObj(cp -> new String(Character.toChars(
                    cp >= '!' && cp <= '~' && "(){}[]|".indexOf(cp) < 0 ? cp + 0xFEE0 : cp)))
                    .collect(Collectors.joining());
        }
        event.setMessage(limit(message, 256));
    }

    static String limit(String message, int max) {
        if (message.length() <= max) {
            return message;
        }
        return message.substring(0, Character.isHighSurrogate(message.charAt(max - 1)) ? max - 1 : max);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void reply(ClientChatReceivedEvent event) {
        if (!settings.enabled(Module.AUTO_REPLY) || mc.player == null || System.nanoTime() < nextReply
                || !(event.getMessage() instanceof TextComponentTranslation)) {
            return;
        }
        TextComponentTranslation message = (TextComponentTranslation) event.getMessage();
        if (!"commands.message.display.incoming".equals(message.getKey()) || message.getFormatArgs().length == 0) {
            return;
        }
        Object value = message.getFormatArgs()[0];
        String sender = value instanceof ITextComponent ? ((ITextComponent) value).getUnformattedText() : String.valueOf(value);
        String reply = settings.value(Option.REPLY_TEXT).trim();
        if (sender.matches("[A-Za-z0-9_]{1,16}") && !sender.equalsIgnoreCase(mc.player.getName()) && !reply.isEmpty()) {
            mc.player.sendChatMessage(limit("/tell " + sender + " " + reply, 256));
            nextReply = System.nanoTime() + 60_000_000_000L;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void bot(ClientChatReceivedEvent event) {
        if (!settings.enabled(Module.CHAT_BOT) || mc.player == null || System.nanoTime() < nextBot
                || event.getType() != net.minecraft.util.text.ChatType.CHAT) {
            return;
        }
        if (botRules == null) {
            botRules = readBotRules();
        }
        String text = event.getMessage().getUnformattedText().toLowerCase(Locale.ROOT);
        if (text.startsWith("<" + mc.player.getName().toLowerCase(Locale.ROOT) + ">")) {
            return;
        }
        for (Map.Entry<String, String> rule : botRules.entrySet()) {
            if (text.contains(rule.getKey())) {
                mc.player.sendChatMessage(rule.getValue());
                nextBot = System.nanoTime() + 5_000_000_000L;
                return;
            }
        }
    }

    private Map<String, String> readBotRules() {
        Map<String, String> rules = new LinkedHashMap<>();
        try {
            if (Files.isRegularFile(botFile) && Files.size(botFile) <= 64 * 1024) {
                try (Reader reader = Files.newBufferedReader(botFile, StandardCharsets.UTF_8)) {
                    JsonObject object = new JsonParser().parse(reader).getAsJsonObject();
                    for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                        if (!entry.getKey().trim().isEmpty() && entry.getValue().isJsonPrimitive()
                                && entry.getValue().getAsJsonPrimitive().isString()) {
                            String answer = limit(entry.getValue().getAsString().trim().replace('\r', ' ').replace('\n', ' '), 256);
                            if (!answer.isEmpty() && !answer.startsWith("/") && !answer.startsWith("!")) {
                                rules.put(entry.getKey().toLowerCase(Locale.ROOT), answer);
                            }
                        }
                    }
                }
            }
        } catch (IOException | RuntimeException error) {
            LogManager.getLogger(Backdoored.ID).warn("Could not read {}", botFile, error);
        }
        return rules;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.ingameGUI == null) {
            return;
        }
        history.update(settings.enabled(Module.INFINITE_CHAT_LENGTH));
        if (!settings.enabled(Module.CHAT_BOT)) {
            botRules = null;
            nextBot = 0;
        }
        if (world != mc.world) {
            world = mc.world;
            anchor = null;
            nextAnnouncement = 0;
            nextReply = 0;
        }
        if (mc.player == null || !settings.enabled(Module.ANNOUNCER) || !settings.flag(Option.ANN_MOVE)) {
            anchor = null;
            return;
        }
        if (anchor == null) {
            anchor = mc.player.getPositionVector();
        } else if (mc.player.ticksExisted % 20 == 0 && anchor.distanceTo(mc.player.getPositionVector()) >= 20
                && announce(Option.ANN_MOVE, "I moved " + (int) anchor.distanceTo(mc.player.getPositionVector()) + " blocks.")) {
            anchor = mc.player.getPositionVector();
        }
    }

    @SubscribeEvent
    public void place(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntityPlayer() == mc.player && mc.player != null && event.getItemStack().getItem() instanceof ItemBlock) {
            announce(Option.ANN_PLACE, "I placed " + event.getItemStack().getDisplayName() + ".");
        }
    }

    @SubscribeEvent
    public void mine(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntityPlayer() == mc.player && mc.player != null) {
            announce(Option.ANN_BREAK, "I am mining " + event.getWorld().getBlockState(event.getPos()).getBlock().getLocalizedName() + ".");
        }
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent event) {
        if (event.getEntityPlayer() == mc.player) {
            announce(Option.ANN_ATTACK, "I attacked " + event.getTarget().getDisplayName().getUnformattedText() + ".");
        }
    }

    @SubscribeEvent
    public void gui(GuiOpenEvent event) {
        if (event.getGui() instanceof GuiInventory) {
            announce(Option.ANN_GUI, "I opened my inventory.");
        }
    }

    @SubscribeEvent
    public void screenshot(ScreenshotEvent event) {
        announce(Option.ANN_SCREENSHOT, "I took a screenshot.");
    }

    private boolean announce(Option option, String message) {
        if (mc.player == null || !settings.enabled(Module.ANNOUNCER) || !settings.flag(option)
                || System.nanoTime() < nextAnnouncement) {
            return false;
        }
        nextAnnouncement = System.nanoTime() + 60_000_000_000L;
        mc.player.sendChatMessage(limit(message.replace('\n', ' ').replace('\r', ' '), 256));
        return true;
    }
}
