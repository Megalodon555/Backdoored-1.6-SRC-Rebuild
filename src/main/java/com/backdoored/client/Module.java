package com.backdoored.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

enum Module {
    COORDINATES("Coordinates", "UIs", "Show your coordinates"),
    TIME("Time", "UIs", "Display time"),
    INVENTORY_PREVIEW("Inventory Preview", "Player", "Show the contents of the main inventory."),
    RADAR("Radar", "UIs", "See nearby players"),
    ARMOR_DURABILITY_ALERT("Armor Durability Alert", "Combat", "Get alerted when your armor is on low durability"),
    EXTRA_TAB("Extra Tab", "Client", "Display full tab menu"),
    MOB_OWNER("Mob Owner", "Render", "Show the owner of the tamed animal you are looking at."),
    ANTI_FOV("Anti FOV", "Client", "Cap your FOV"),
    ANTI_OVERLAY("Anti Overlay", "Render", "Hide fire, water and block overlays."),
    BETTER_HIGHLIGHT_BOX("BetterHighlightBox", "Client", "Better Highlight Box"),
    CHEST_ESP("Chest ESP", "Render", "Outline chests already loaded by the client."),
    DEBUG_CROSSHAIR("Debug Crosshair", "Client", "Show f3 crosshair"),
    FULL_BRIGHT("Full Bright", "Render", "Increase client-side brightness."),
    HITBOX_ESP("Hitbox ESP", "Render", "Show vanilla entity hitboxes."),
    NO_FOG("No Fog", "Render", "Reduce fog density."),
    NO_HANDS("No Hands", "Render", "Hide the first-person hand and held items."),
    NO_RENDER("No Render", "Render", "Hide vignette, potion icons and boss bars."),
    ANTI_DEATH_SCREEN("Anti Death Screen", "Combat", "Dismiss a death screen if the player is still alive."),
    BETTER_SCREENSHOT("Better Screenshot", "Client", "Asynchronous screenshots"),
    BETTER_SIGN("Better Sign", "Client", "Better Sign GUI"),
    CHAT_APPEND("Chat Append", "Misc", "Show off your new client"),
    CHAT_FILTER("Chat Filter", "Client", "Filter your chat"),
    CHAT_TIMESTAMPS("Chat Timestamps", "Client", "Timestamps on chat messages"),
    GREEN_TEXT("GreenText", "Misc", "Prepend text with >"),
    LOGOUT_SPOTS("Logout Spots", "Client", "Show the logout spots of other players"),
    MAP_TOOLTIP("Map Tooltip", "Client", "Tooltips to preview maps"),
    MSG_ON_TOGGLE("MsgOnToggle", "Client", "Sends message to chat on module toggle"),
    NOTIFICATIONS("Notifications", "Client", "Toast Notifications"),
    SHULKER_PREVIEW("Shulker Preview", "Client", "Preview Shulkers via tooltip"),
    VISUAL_RANGE("Visual Range", "Misc", "Report players entering or leaving visual range."),
    AUTO_TOTEM("Auto Totem", "Combat", "Move a totem from your inventory to an empty offhand."),
    GUI_MOVE("Gui Move", "Movement", "Walk while in guis"),
    HOTBAR_REPLENISH("Hotbar Replenish", "Player", "Swap a low hotbar stack for a larger matching stack."),
    ROTATION_LOCK("Rotation Lock", "Player", "Lock the facing direction."),
    STRENGTH_POT_DETECT("Strength Pot Detect", "Combat", "Detect when enemies strength pot"),
    CLICK_GUI("ClickGui", "UIs", "backdoored's main gui"),
    HUD("Hud", "UIs", "Hud Overlay"),
    TAB_GUI("Tab Gui", "UIs", "Made by superblaubeere27"),
    COMPACT_GUI("Compact Gui", "UIs", "Open the alternate compact menu"),
    GRAB_COORDS("Grab Coords", "Misc", "Copy coords to clipboard"),
    RELOAD_SOUND("ReloadSoundSystem", "Misc", "Reloads the sound system"),
    DISCONNECT("Disconenct", "Misc", "Allows you to bind a key to disconnecting"),
    KILL_AURA("Kill Aura", "Combat", "Attack players near you"),
    BOAT_AURA("Boat Aura", "Combat", "Attack nearby boats"),
    MIDDLE_CLICK_INV_SEE("Middle Click Inv See", "Combat", "Preview the equipment of the player you clicked"),
    AUTO_EZ("AutoEz", "Combat", "Send a message when a player you attacked dies"),
    FAST_ICE("Fast Ice", "Movement", "Change movement friction on ice"),
    NO_SLOW("No Slow", "Movement", "Reduce slowdown while using an item"),
    PULL_DOWN("Pull Down", "Movement", "Fast fall"),
    FAST_PLACE("FastPlace", "Player", "Place blocks or use items faster"),
    NO_BREAK_DELAY("No Break Delay", "Player", "Remove local break cooldown"),
    LIQUID_INTERACT("Liquid Interact", "Player", "Allows ray tracing to hit liquids"),
    CHUNK_LOGGER("Chunk Logger", "Player", "Log chunks containing chests"),
    CHAT_MODIFIER("Chat Modifier", "Player", "Modify your chat messages"),
    INFINITE_CHAT_LENGTH("InfiniteChatLength", "Client", "Keep the local chat history"),
    INVIS_DETECT("InvisDetect", "Combat", "Log nearby mount sounds"),
    SOUND_COORD_LOGGER("SoundCoordLogger", "Exploits", "Display positions of global sounds sent to the client"),
    ANTI_LAG("Anti Lag", "Exploits", "Filter selected client sounds"),
    FAKE_CREATIVE("Fake Creative", "Exploits", "Show the creative inventory in a local preview"),
    HOPPER_AURA("HopperAura", "Combat", "Break nearby hoppers using normal mining"),
    SURROUND("Surround", "Combat", "Surrounds your feet with obsidian"),
    WEB_AURA("Web Aura", "Combat", "Place cobwebs near other players"),
    HOLE_FILLER("Hole Filler", "Combat", "Fill nearby holes with obsidian"),
    AUTO_TRAP("Auto Trap", "Combat", "Place blocks around nearby players"),
    CAMERA_CLIP("Camera Clip", "Client", "Adjust third-person camera distance"),
    HOLE_ESP("Hole ESP", "Render", "Outline nearby holes"),
    SKIN_DERP("Skin Derp", "Misc", "Flickers your skin"),
    AUTO_REPLY("Auto Reply", "Misc", "Reply to incoming vanilla private messages"),
    ANNOUNCER("Announcer", "ChatBot", "Announce selected player actions"),
    CHUNK_ANIM("Chunk Anim", "Client", "Animate chunk loading"),
    NO_FIREWORKS("No Fireworks", "Render", "Hide fireworks client-side"),
    RAINBOW_ENCHANT("Rainbow Enchant", "Render", "Rainbow enchant"),
    SPEED("Speed", "Movement", "Speeeeeeeeeeeeeeed"),
    ELYTRA_FLIGHT("ElytraFlight", "Movement", "Adjust movement while gliding"),
    ANTI_BED_TRAP("Anti Bed Trap", "Player", "Prevent sleeping in beds"),
    FAKE_ITEM("Fake Item", "Player", "Keep a configurable hotbar slot selected"),
    FAKE_ROTATION("Fake Rotation", "Player", "Preview a different local player pose"),
    TWERK("Twerk", "Player", "Alternate the sneak movement input"),
    CONSTANT_QUEUE("ConstantQMain", "Player", "Send the normal queue main command periodically"),
    SCAFFOLD("Scaffold", "Player", "Automatically bridge with a hotbar block"),
    AUTO_SIGN("AutoSign", "Player", "Place a sign containing preset lines"),
    AUTO_WITHER("Auto Wither", "Player", "Build a wither structure at the selected block"),
    DONKEY_DROP("Donkey Drop", "Misc", "Drop stacks from the open mount inventory"),
    NO_SWING("NoSwing", "Exploits", "Hide the local first-person swing animation"),
    SHULKER_FAKER("Shulker Faker", "Client", "Use a mock bedrock inventory in the shulker preview"),
    CRYSTAL_CLEANUP("Godmode Crystal Remover", "Combat", "Remove local stale crystal visuals after an explosion"),
    AUTO_CRYSTAL("Auto Crystal", "Combat", "Automatically place and break end crystals"),
    CHAT_BOT("Chat Bot", "ChatBot", "Reply using local chat rules"),
    HAUSEMASTER_FINDER("Hausemaster Finder", "Exploits", "Report new entries in large visible player lists"),
    INSTANT_PORTAL("Instant Portal", "Player", "Set portal timing in a local world"),
    PICKUP_TWEAKS("Pickup Tweaks", "Player", "Show dropped item age and adjust local pickup"),
    CSGO_ESP("Csgo esp", "Render", "Project player hitboxes onto the screen"),
    LATE_MATT_GUI("LateMattGui", "UIs", "Thanks latematt"),
    GUI_2("Gui 2", "UIs", "WIP"),
    SWING_GUI("Swing", "UIs", "Popup console"),
    POPBOB("Popbob S3x Dupe", "Exploits", "Preview the original popbob skin and local name");

    static final Module[] ALL = values();
    static final String[] CATEGORIES = {"Movement", "Render", "Player", "Combat", "Misc",
            "Exploits", "Client", "UIs", "ChatBot"};
    static final List<Module> STARTUP_ORDER = originalOrder();
    private static final Map<String, List<Module>> IN_CATEGORY = grouped();

    final String label;
    final String category;
    final String description;
    final String key;

    Module(String label, String category, String description) {
        this.label = label;
        this.category = category;
        this.description = description;
        this.key = name().toLowerCase(Locale.ROOT);
    }

    static Module find(String key) {
        String normalized = normalize(key);
        for (Module module : ALL) {
            if (normalize(module.key).equals(normalized) || normalize(module.label).equals(normalized)) {
                return module;
            }
        }
        return null;
    }

    static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    static List<Module> inCategory(String category) {
        return IN_CATEGORY.getOrDefault(category, Collections.emptyList());
    }

    private static List<Module> originalOrder() {
        Set<Module> ordered = new LinkedHashSet<>();
        InputStream input = Module.class.getResourceAsStream("/original-module-order.txt");
        if (input != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String name;
                while ((name = reader.readLine()) != null) {
                    Module module = find(name);
                    if (module != null) {
                        ordered.add(module);
                    }
                }
            } catch (IOException error) {
                throw new IllegalStateException("Could not read the original module order", error);
            }
        }
        Collections.addAll(ordered, ALL);
        return Collections.unmodifiableList(new ArrayList<>(ordered));
    }

    private static Map<String, List<Module>> grouped() {
        Map<String, List<Module>> grouped = new LinkedHashMap<>();
        for (Module module : STARTUP_ORDER) {
            grouped.computeIfAbsent(module.category, ignored -> new ArrayList<>()).add(module);
        }
        grouped.replaceAll((category, modules) -> Collections.unmodifiableList(modules));
        return grouped;
    }

    boolean defaultEnabled() {
        return this == HUD || this == TAB_GUI || this == CHAT_APPEND || this == HITBOX_ESP || this == MSG_ON_TOGGLE;
    }

    boolean defaultVisible() {
        return this != HUD && this != CLICK_GUI && this != COMPACT_GUI && this != HITBOX_ESP;
    }
}
