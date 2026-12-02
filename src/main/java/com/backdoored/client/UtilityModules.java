package com.backdoored.client;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.HashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.toasts.SystemToast;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ChatType;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class UtilityModules {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final Map<UUID, SeenPlayer> visiblePlayers = new HashMap<>();
    private final Map<UUID, AxisAlignedBB> logoutSpots = new LinkedHashMap<>();
    private WorldClient trackedWorld;
    private final Set<UUID> listed = new HashSet<>();

    UtilityModules(ClientSettings settings) {
        this.settings = settings;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void filterChat(ClientChatReceivedEvent event) {
        if (!settings.enabled(Module.CHAT_FILTER) || mc.player == null) {
            return;
        }
        String text = event.getMessage().getUnformattedText().toLowerCase(Locale.ROOT);
        boolean mention = settings.flag(Option.ALLOW_MENTIONS) && text.contains(mc.player.getName().toLowerCase(Locale.ROOT));
        boolean whisper = settings.flag(Option.ALLOW_WHISPERS) && text.contains(" whispers:");
        if (!mention && !whisper && !(settings.flag(Option.ALLOW_GAME_INFO) && event.getType() == ChatType.GAME_INFO)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void timestampChat(ClientChatReceivedEvent event) {
        if (settings.enabled(Module.NOTIFICATIONS) && settings.flag(Option.NOTIFY_QUEUE)) {
            String text = event.getMessage().getUnformattedText();
            if (text.toLowerCase(Locale.ROOT).startsWith("connecting to")) {
                toast("Backdoored: Queue", text);
            }
        }
        if (settings.enabled(Module.CHAT_TIMESTAMPS) && event.getType() != ChatType.GAME_INFO) {
            event.setMessage(timestamp(event.getMessage(), LocalTime.now()));
        }
    }

    ITextComponent timestamp(ITextComponent original, LocalTime now) {
        String pattern = "12".equals(settings.value(Option.TIMESTAMP_HOUR)) ? "hh:mm" : "HH:mm";
        if (settings.flag(Option.TIMESTAMP_SECONDS)) {
            pattern += ":ss";
        }
        if (settings.flag(Option.TIMESTAMP_MILLISECONDS)) {
            pattern += ".SSS";
        }
        String time = now.format(DateTimeFormatter.ofPattern(pattern, Locale.ROOT));
        if (settings.flag(Option.TIMESTAMP_BRACKETS)) {
            time = "<" + time + ">";
        }
        TextFormatting color = TextFormatting.getValueByName(settings.value(Option.TIMESTAMP_COLOR)
                .toLowerCase(Locale.ROOT).replace(' ', '_'));
        ITextComponent message = new TextComponentString("");
        message.appendSibling(new TextComponentString(time + " ").setStyle(new Style().setColor(color)));
        message.appendSibling(original);
        return message;
    }

    @SubscribeEvent
    public void deathScreen(GuiOpenEvent event) {
        if (settings.enabled(Module.ANTI_DEATH_SCREEN) && event.getGui() instanceof GuiGameOver
                && mc.player != null && mc.player.isEntityAlive()) {
            event.setGui(null);
        }
    }

    @SubscribeEvent
    public void outgoingChat(ClientChatEvent event) {
        String text = event.getMessage();
        if (text.isEmpty() || text.startsWith("/") || text.startsWith("!")) {
            return;
        }
        if (settings.enabled(Module.GREEN_TEXT) && !text.startsWith(">") && text.length() < 256) {
            text = ">" + text;
        }
        String suffix = " | Backdoored";
        if (settings.enabled(Module.CHAT_APPEND) && !text.endsWith(suffix) && text.length() + suffix.length() <= 256) {
            text += suffix;
        }
        event.setMessage(text);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (mc.player == null || mc.world == null) {
            trackedWorld = null;
            visiblePlayers.clear();
            logoutSpots.clear();
            listed.clear();
            return;
        }
        if (settings.enabled(Module.VISUAL_RANGE) || settings.enabled(Module.NOTIFICATIONS)
                || settings.enabled(Module.LOGOUT_SPOTS)) {
            trackPlayers();
        } else {
            trackedWorld = null;
            visiblePlayers.clear();
            logoutSpots.clear();
        }
        observeVisibleList();
    }

    private void observeVisibleList() {
        if (!settings.enabled(Module.HAUSEMASTER_FINDER) || mc.getConnection() == null) {
            listed.clear();
            return;
        }
        java.util.Collection<net.minecraft.client.network.NetworkPlayerInfo> players = mc.getConnection().getPlayerInfoMap();
        Set<UUID> current = new HashSet<>();
        boolean report = !listed.isEmpty() && players.size() >= settings.integer(Option.FINDER_COUNT);
        for (net.minecraft.client.network.NetworkPlayerInfo player : players) {
            UUID uuid = player.getGameProfile().getId();
            current.add(uuid);
            if (report && !listed.contains(uuid)) {
                message("Player " + player.getGameProfile().getName() + " joined the visible roster.");
            }
        }
        listed.clear();
        listed.addAll(current);
    }

    private void trackPlayers() {
        boolean sameWorld = trackedWorld == mc.world;
        if (!sameWorld) {
            trackedWorld = mc.world;
            visiblePlayers.clear();
            logoutSpots.clear();
        }
        if (!settings.enabled(Module.LOGOUT_SPOTS)) {
            logoutSpots.clear();
        }
        Map<UUID, SeenPlayer> current = new HashMap<>();
        for (EntityPlayer player : mc.world.playerEntities) {
            if (player == mc.player) {
                continue;
            }
            UUID id = player.getUniqueID();
            SeenPlayer seen = new SeenPlayer(player.getName(), player.getPosition(), player.getEntityBoundingBox());
            current.put(id, seen);
            if (sameWorld && !visiblePlayers.containsKey(id)) {
                if (settings.enabled(Module.VISUAL_RANGE)) {
                    visual(seen.name + " entered visual range.");
                }
                if (settings.enabled(Module.NOTIFICATIONS) && settings.flag(Option.NOTIFY_RANGE)) {
                    toast("Backdoored: Visual Range", seen.name);
                }
            }
        }
        for (Map.Entry<UUID, SeenPlayer> previous : visiblePlayers.entrySet()) {
            if (!current.containsKey(previous.getKey())) {
                SeenPlayer seen = previous.getValue();
                if (settings.enabled(Module.LOGOUT_SPOTS) && mc.getConnection() != null
                        && mc.getConnection().getPlayerInfo(previous.getKey()) == null) {
                    if (logoutSpots.size() >= 128 && !logoutSpots.containsKey(previous.getKey())) {
                        logoutSpots.remove(logoutSpots.keySet().iterator().next());
                    }
                    logoutSpots.put(previous.getKey(), seen.box);
                    message(seen.name + " logged out near " + seen.pos.getX() + ", "
                            + seen.pos.getY() + ", " + seen.pos.getZ() + ".");
                } else if (settings.enabled(Module.VISUAL_RANGE)) {
                    visual(seen.name + " left visual range.");
                }
            }
        }
        if (mc.getConnection() != null) {
            logoutSpots.keySet().removeIf(uuid -> mc.getConnection().getPlayerInfo(uuid) != null);
        }
        visiblePlayers.clear();
        visiblePlayers.putAll(current);
    }

    Collection<AxisAlignedBB> logoutSpots() {
        return logoutSpots.values();
    }

    private void message(String text) {
        mc.player.sendMessage(new TextComponentString("[Backdoored] " + text));
    }

    private void visual(String text) {
        if ("public".equals(settings.value(Option.VISUAL_MODE))) {
            mc.player.sendChatMessage(text);
        } else {
            TextFormatting color = TextFormatting.getValueByName(settings.value(Option.VISUAL_COLOR));
            mc.player.sendMessage(new TextComponentString("[Backdoored] " + text).setStyle(new Style().setColor(color)));
        }
    }

    private void toast(String title, String detail) {
        SystemToast.addOrUpdate(mc.getToastGui(), SystemToast.Type.TUTORIAL_HINT,
                new TextComponentString(title), new TextComponentString(detail));
    }

    private static final class SeenPlayer {
        final String name;
        final BlockPos pos;
        final AxisAlignedBB box;

        SeenPlayer(String name, BlockPos pos, AxisAlignedBB box) {
            this.name = name;
            this.pos = pos;
            this.box = box;
        }
    }
}
