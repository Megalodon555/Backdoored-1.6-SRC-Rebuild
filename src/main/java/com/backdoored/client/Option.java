package com.backdoored.client;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.backdoored.client.Module.*;

final class Option {
    enum Kind { TOGGLE, INTEGER, DECIMAL, CHOICE, BIND, TEXT }

    private static final Map<Module, List<Option>> OPTIONS = new EnumMap<>(Module.class);
    static final Option MAX_FOV = integer(ANTI_FOV, "Max FOV", "maximum", 125, 0, 360);
    static final Option ARMOR_THRESHOLD = integer(ARMOR_DURABILITY_ALERT, "Max Damage", "durability", 15, 0, 100);
    static final Option ARMOR_X = integer(ARMOR_DURABILITY_ALERT, "x", 50, 0, 4096);
    static final Option ARMOR_Y = integer(ARMOR_DURABILITY_ALERT, "y", 50, 0, 2160);
    static final Option COORD_X = integer(COORDINATES, "x", 50, 0, 4096);
    static final Option COORD_Y = integer(COORDINATES, "y", 50, 0, 2160);
    static final Option WORLD_TIME = toggle(TIME, "Ingame Time", "world_time", false);
    static final Option CLOCK_RADIUS = integer(TIME, "Radius", 1, 0, 512);
    static final Option CLOCK_X = integer(TIME, "x", 1, 0, 4096);
    static final Option CLOCK_Y = integer(TIME, "y", 1, 0, 2160);
    static final Option CLOCK_ACCURACY = decimal(TIME, "Circle Accuracy", 1, 0.5, 2);
    static final Option INVENTORY_X = integer(INVENTORY_PREVIEW, "x", 2, 0, 4096);
    static final Option INVENTORY_Y = integer(INVENTORY_PREVIEW, "y", 2, 0, 2160);
    static final Option RADAR_X = integer(RADAR, "x", 0, 0, 4096);
    static final Option RADAR_Y = integer(RADAR, "y", 0, 0, 2160);
    static final Option RADAR_HEIGHT = integer(RADAR, "Text Height", 20, 1, 50);
    static final Option RADAR_R = integer(RADAR, "r", 0, 0, 255);
    static final Option RADAR_G = integer(RADAR, "g", 0, 0, 255);
    static final Option RADAR_B = integer(RADAR, "b", 0, 0, 255);
    static final Option RADAR_A = integer(RADAR, "a", 0, 0, 255);
    static final Option TIMESTAMP_SECONDS = toggle(CHAT_TIMESTAMPS, "Seconds", "seconds", false);
    static final Option TIMESTAMP_MILLISECONDS = toggle(CHAT_TIMESTAMPS, "Milliseconds", false);
    static final Option TIMESTAMP_HOUR = choice(CHAT_TIMESTAMPS, "Hour format", "12", "12", "24");
    static final Option TIMESTAMP_COLOR = choice(CHAT_TIMESTAMPS, "Colour", "Light Purple",
            "Dark Red", "Red", "Gold", "Yellow", "Dark Green", "Green", "Aqua", "Dark Aqua", "Dark Blue",
            "Blue", "Light Purple", "Dark Purple", "White", "Gray", "Dark Gray", "Black");
    static final Option TIMESTAMP_BRACKETS = toggle(CHAT_TIMESTAMPS, "Brackets", true);
    static final Option ALLOW_WHISPERS = toggle(CHAT_FILTER, "Allow Whispers", true);
    static final Option ALLOW_MENTIONS = toggle(CHAT_FILTER, "Allow Mentions", true);
    static final Option ALLOW_GAME_INFO = toggle(CHAT_FILTER, "Allow Game Info", true);
    static final Option FACING = choice(ROTATION_LOCK, "Facing", "North", "North", "East", "South", "West");
    static final Option HIGHLIGHT_WIDTH = decimal(BETTER_HIGHLIGHT_BOX, "Width", 5, 0, 50);
    static final Option HIGHLIGHT_RED = integer(BETTER_HIGHLIGHT_BOX, "Red", 0, 0, 255);
    static final Option HIGHLIGHT_GREEN = integer(BETTER_HIGHLIGHT_BOX, "Green", 0, 0, 255);
    static final Option HIGHLIGHT_BLUE = integer(BETTER_HIGHLIGHT_BOX, "Blue", 0, 0, 255);
    static final Option HIGHLIGHT_ALPHA = decimal(BETTER_HIGHLIGHT_BOX, "Alpha", 0.4, 0, 1);
    static final Option OVERLAY_FIRE = toggle(ANTI_OVERLAY, "Fire", true);
    static final Option OVERLAY_BLOCKS = toggle(ANTI_OVERLAY, "Blocks", true);
    static final Option OVERLAY_WATER = toggle(ANTI_OVERLAY, "Water", true);
    static final Option HAND_BLACKLIST = choice(NO_HANDS, "Blacklist", "No Hands", "No Hands", "No Left", "No Right", "All Hands");
    static final Option HAND_MAIN_OFFSET = decimal(NO_HANDS, "Mainhand Offset", 1, 0, 2);
    static final Option HAND_OFF_OFFSET = decimal(NO_HANDS, "Offhand Offset", 1, 0, 2);
    static final Option HITBOX_FRIENDS = toggle(HITBOX_ESP, "Show friends hitbox", true);
    static final Option HITBOX_OTHERS = toggle(HITBOX_ESP, "Show others hitbox", false);
    static final Option LOGOUT_RED = integer(LOGOUT_SPOTS, "Red", 0, 0, 255);
    static final Option LOGOUT_GREEN = integer(LOGOUT_SPOTS, "Green", 0, 0, 255);
    static final Option LOGOUT_BLUE = integer(LOGOUT_SPOTS, "Blue", 0, 0, 255);
    static final Option LOGOUT_ALPHA = decimal(LOGOUT_SPOTS, "Alpha", 1, 0, 1);
    static final Option NOTIFY_RANGE = toggle(NOTIFICATIONS, "Visual Range", true);
    static final Option NOTIFY_QUEUE = toggle(NOTIFICATIONS, "Queue", true);
    static final Option VISUAL_COLOR = choice(VISUAL_RANGE, "Color", "red", "red", "blue", "green", "white");
    static final Option VISUAL_MODE = choice(VISUAL_RANGE, "Mode", "private", "private", "public");
    static final Option TOTEM_ALWAYS = toggle(AUTO_TOTEM, "Always Holding", true);
    static final Option TOTEM_HEALTH = integer(AUTO_TOTEM, "Min Health to Equip", 6, 0, 20);
    static final Option TOTEM_REFILL = toggle(AUTO_TOTEM, "Refill Hotbar Slot", false);
    static final Option TOTEM_SLOT = integer(AUTO_TOTEM, "Hotbar Slot", 9, 0, 9);
    static final Option REPLENISH_COOLDOWN = integer(HOTBAR_REPLENISH, "Cooldown in ticks", 100, 0, 200);
    static final Option REPLENISH_MINIMUM = integer(HOTBAR_REPLENISH, "Min Stack Size (percent)", 20, 1, 99);
    static final Option KILL_RANGE = decimal(KILL_AURA, "Range", 5, 1, 15);
    static final Option KILL_32K = toggle(KILL_AURA, "32k Only", false);
    static final Option KILL_PLAYERS = toggle(KILL_AURA, "Players only", true);
    static final Option KILL_DELAY = integer(KILL_AURA, "Delay in ticks", 0, 0, 50);
    static final Option BOAT_RANGE = decimal(BOAT_AURA, "Range", 5, 0, 10);
    static final Option BOAT_BOATS = toggle(BOAT_AURA, "Boats", true);
    static final Option BOAT_CARTS = toggle(BOAT_AURA, "Minecarts", true);
    static final Option EZ_TEXT = text(AUTO_EZ, "Text", "Ez");
    static final Option ICE_SPEED = decimal(FAST_ICE, "Speed (0.6 is best)", 0.6, 0, 1);
    static final Option NOSLOW_WATER = decimal(NO_SLOW, "Water Speed", 1, 0, 1);
    static final Option PULL_SPEED = decimal(PULL_DOWN, "Speed", 10, 0, 20);
    static final Option FAST_WHITELIST = choice(FAST_PLACE, "Whitelist", "All", "All", "Exp Only", "Crystal Only", "Exp and Crystal only");
    static final Option CHAT_EMPHASIZE = toggle(CHAT_MODIFIER, "Emphasize", false);
    static final Option CHAT_REVERSE = toggle(CHAT_MODIFIER, "Reverse", false);
    static final Option CHAT_CHAV = toggle(CHAT_MODIFIER, "Chav", false);
    static final Option CHAT_ENGLISH = toggle(CHAT_MODIFIER, "JustLearntEngrish", false);
    static final Option CHAT_LEET = toggle(CHAT_MODIFIER, "L33t", false);
    static final Option CHAT_DISABLED = toggle(CHAT_MODIFIER, "Disabled", false);
    static final Option CHAT_FANCY = toggle(CHAT_MODIFIER, "Fancy", false);
    static final Option ANTI_SOUND = toggle(ANTI_LAG, "Anti Sound", true);
    static final Option HOPPER_DISTANCE = decimal(HOPPER_AURA, "Distance", 5, 1, 10);
    static final Option HOPPER_LOCK = toggle(HOPPER_AURA, "LockRotations", true);
    static final Option HOPPER_OWN = toggle(HOPPER_AURA, "Break Own", false);
    static final Option WEB_RANGE = decimal(WEB_AURA, "Range", 4, 1, 10);
    static final Option WEB_HOLE = toggle(WEB_AURA, "Only in hole", true);
    static final Option FILL_RADIUS = integer(HOLE_FILLER, "Radius", 3, 1, 5);
    static final Option FILL_RANGE = integer(HOLE_FILLER, "Range", 5, 1, 10);
    static final Option TRAP_RANGE = decimal(AUTO_TRAP, "Range", 8, 0, 15);
    static final Option TRAP_DELAY = integer(AUTO_TRAP, "Millisecond delay", 1000, 100, 1500);
    static final Option CAMERA_DISTANCE = decimal(CAMERA_CLIP, "Distance", 3.5, 0, 10);
    static final Option HOLE_RADIUS = integer(HOLE_ESP, "Hole Radius", 10, 1, 50);
    static final Option HOLE_HEIGHT = toggle(HOLE_ESP, "Hole height 3", false);
    static final Option HOLE_BLOCKS = choice(HOLE_ESP, "Whitelist", "Bedrock and Obby", "All", "Only Bedrock", "Bedrock and Obby");
    static final Option HOLE_Y = integer(HOLE_ESP, "Max Y", 125, 0, 125);
    static final Option SKIN_SPEED = decimal(SKIN_DERP, "Speed", 2, 1, 5);
    static final Option REPLY_TEXT = text(AUTO_REPLY, "Text", "Away right now");
    static final Option ANN_MOVE = toggle(ANNOUNCER, "Movement", true);
    static final Option ANN_PLACE = toggle(ANNOUNCER, "Block Place", true);
    static final Option ANN_BREAK = toggle(ANNOUNCER, "Block Break", true);
    static final Option ANN_ATTACK = toggle(ANNOUNCER, "Attack Entities", true);
    static final Option ANN_GUI = toggle(ANNOUNCER, "Gui", true);
    static final Option ANN_SCREENSHOT = toggle(ANNOUNCER, "Screenshot", true);
    static final Option HUD_ICON = toggle(HUD, "Icon", true);
    static final Option HUD_WATERMARK = toggle(HUD, "Watermark", true);
    static final Option HUD_LIST = toggle(HUD, "Module List", true);
    static final Option HUD_ALIGN = choice(HUD, "Mod Align", "Top right", "Top right", "Custom", "Top left", "Bot right", "Bot left");
    static final Option HUD_X = integer(HUD, "Custom-x", 2, 0, 4096);
    static final Option HUD_Y = integer(HUD, "Custom-y", 2, 0, 2160);
    static final Option HUD_ORDER = choice(HUD, "Mod Order", "Length", "Length", "Alphabetical");
    static final Option HUD_RAINBOW = toggle(HUD, "Rainbow Colour", false);
    static final Option TAB_X = integer(TAB_GUI, "x", 4, 0, 4096);
    static final Option TAB_Y = integer(TAB_GUI, "y", 14, 0, 2160);
    static final Option CHUNK_DURATION = integer(CHUNK_ANIM, "Duration", 2, 0, 10);
    static final Option STOP_EXPLOSIONS = toggle(NO_RENDER, "Stop Explosions", true);
    static final Option STOP_PARTICLES = toggle(NO_RENDER, "Stop Particles", true);
    static final Option SPEED_FORWARD = toggle(SPEED, "Only Forward", false);
    static final Option SPEED_MODE = choice(SPEED, "Preset(Options below for Custom)", "Strafe",
            "Custom", "Strafe", "strafe other thing idk");
    static final Option SPEED_JUMP = decimal(SPEED, "Jump height", 0.405, 0, 1);
    static final Option SPEED_GROUND = decimal(SPEED, "Ground Boost", 0.2, 0, 2);
    static final Option SPEED_AIR = decimal(SPEED, "In Air Boost", 1.0064, 0, 2);
    static final Option ELYTRA_MODE = choice(ELYTRA_FLIGHT, "Mode", "booost", "booost", "control", "flight");
    static final Option ELYTRA_BOOST = decimal(ELYTRA_FLIGHT, "Boost-Speed", 0.05, 0.01, 0.2);
    static final Option ELYTRA_FLIGHT_SPEED = decimal(ELYTRA_FLIGHT, "Flight-Speed", 0.05, 0.01, 0.2);
    static final Option ELYTRA_CONTROL = decimal(ELYTRA_FLIGHT, "Control-Speed", 0.9, 0.01, 4);
    static final Option FAKE_ITEM_SLOT = integer(FAKE_ITEM, "Slot", 1, 1, 9);
    static final Option TWERK_LOG = toggle(TWERK, "Chat log", false);
    static final Option QUEUE_END = toggle(CONSTANT_QUEUE, "Only in end", true);
    static final Option SCAFFOLD_RADIUS = integer(SCAFFOLD, "Radius", 0, 0, 2);
    static final Option SCAFFOLD_DOWN = toggle(SCAFFOLD, "Down", true);
    static final Option SCAFFOLD_TOWER = toggle(SCAFFOLD, "Tower", true);
    static final Option CRYSTAL_PER_TICK = integer(AUTO_CRYSTAL, "Place Per Tick", 1, 0, 6);
    static final Option CRYSTAL_PLACE = toggle(AUTO_CRYSTAL, "Place", true);
    static final Option CRYSTAL_BREAK = toggle(AUTO_CRYSTAL, "Break", true);
    static final Option CRYSTAL_SWITCH = toggle(AUTO_CRYSTAL, "Switch", true);
    static final Option CRYSTAL_APPLE = toggle(AUTO_CRYSTAL, "No Gapple Switch", true);
    static final Option CRYSTAL_MINING = toggle(AUTO_CRYSTAL, "Dont cancel mining", true);
    static final Option CRYSTAL_PLACE_RANGE = decimal(AUTO_CRYSTAL, "Place Range", 4, 0, 10);
    static final Option CRYSTAL_BREAK_RANGE = decimal(AUTO_CRYSTAL, "Break Range", 4, 0, 10);
    static final Option CRYSTAL_RAYTRACE = decimal(AUTO_CRYSTAL, "Raytrace Place Range", 3, 0, 10);
    static final Option CRYSTAL_DAMAGE = decimal(AUTO_CRYSTAL, "Min Damage", 4, 0, 20);
    static final Option FINDER_COUNT = integer(HAUSEMASTER_FINDER, "Max Player Count", 200, 175, 225);
    static final Option PORTAL_COOLDOWN = integer(INSTANT_PORTAL, "Cooldown", 2, 0, 10);
    static final Option PORTAL_WAIT = integer(INSTANT_PORTAL, "Wait Time", 2, 0, 80);
    static final Option PICKUP_DELAY = integer(PICKUP_TWEAKS, "Pickup Delay", 5, 0, 40);
    static final Option NO_PICKUP = toggle(PICKUP_TWEAKS, "No Pikcup", false);
    static final Option CSGO_RED = decimal(CSGO_ESP, "r", 0, 0, 1);
    static final Option CSGO_GREEN = decimal(CSGO_ESP, "g", 0, 0, 1);
    static final Option CSGO_BLUE = decimal(CSGO_ESP, "b", 0, 0, 1);
    static final Option CSGO_ALPHA = decimal(CSGO_ESP, "a", 1, 0, 1);
    static final Option CSGO_WIDTH = decimal(CSGO_ESP, "Line Width", 1, 1, 4);
    static final Option SWING_CHAT = toggle(SWING_GUI, "Show Chat", true);
    static final Option CHEST_NETHER = toggle(CHEST_ESP, "No Nether", false);
    static final Option CHEST_FILL = toggle(CHEST_ESP, "Chams", true);
    static final Option CHEST_OUTLINE = toggle(CHEST_ESP, "Outlines", true);
    static final Option CHEST_NORMAL = toggle(CHEST_ESP, "Chests", true);
    static final Option CHEST_ENDER = toggle(CHEST_ESP, "Ender Chests", true);
    static final Option CHEST_BED = toggle(CHEST_ESP, "Beds", true);
    static final Option[] CHEST_NORMAL_COLOR = palette("Chests", 1);
    static final Option[] CHEST_BED_COLOR = palette("Beds", 1);
    static final Option[] CHEST_ENDER_COLOR = palette("E Chests", 0);
    static final Map<String, Option> NO_RENDER_ELEMENTS = new java.util.LinkedHashMap<>();

    static {
        for (String element : new String[]{"helmet", "portal", "crosshair", "bosshealth", "bossinfo", "armor",
                "health", "food", "air", "hotbar", "experience", "text", "horse health", "horse jump",
                "chat", "playerlist", "potion icon", "subtitles", "fps graph", "vignette"}) {
            NO_RENDER_ELEMENTS.put(element.replace(" ", "").replace("potionicon", "potionicons"),
                    toggle(NO_RENDER, element, false));
        }
        NO_RENDER_ELEMENTS.put("mounthealth", NO_RENDER_ELEMENTS.get("horsehealth"));
    }

    final Module module;
    final String label;
    final String key;
    final Kind kind;
    final String defaultValue;
    final double minimum;
    final double maximum;
    final String[] choices;

    private Option(Module module, String label, String key, Kind kind, String defaultValue,
                   double minimum, double maximum, String... choices) {
        this.module = module;
        this.label = label;
        this.key = key;
        this.kind = kind;
        this.defaultValue = defaultValue;
        this.minimum = minimum;
        this.maximum = maximum;
        this.choices = choices;
    }

    static List<Option> create(Module module) {
        List<Option> result = new ArrayList<>();
        result.add(new Option(module, "Is Visible", "is_visible", Kind.TOGGLE, String.valueOf(module.defaultVisible()), 0, 0));
        result.add(new Option(module, "Bind", "bind", Kind.BIND, module == CLICK_GUI ? "SEMICOLON" : "NONE", 0, 0));
        result.addAll(OPTIONS.getOrDefault(module, java.util.Collections.emptyList()));
        return result;
    }

    private static Option add(Module module, String label, String key, Kind kind, String value, double min, double max, String... choices) {
        Option option = new Option(module, label, key, kind, value, min, max, choices);
        OPTIONS.computeIfAbsent(module, ignored -> new ArrayList<>()).add(option);
        return option;
    }

    private static String key(String label) {
        return label.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("_$", "");
    }

    private static Option toggle(Module module, String label, boolean value) {
        return toggle(module, label, key(label), value);
    }

    private static Option toggle(Module module, String label, String key, boolean value) {
        return add(module, label, key, Kind.TOGGLE, String.valueOf(value), 0, 0);
    }

    private static Option integer(Module module, String label, int value, int min, int max) {
        return integer(module, label, key(label), value, min, max);
    }

    private static Option integer(Module module, String label, String key, int value, int min, int max) {
        return add(module, label, key, Kind.INTEGER, String.valueOf(value), min, max);
    }

    private static Option decimal(Module module, String label, double value, double min, double max) {
        return add(module, label, key(label), Kind.DECIMAL, String.valueOf(value), min, max);
    }

    private static Option choice(Module module, String label, String value, String... choices) {
        return add(module, label, key(label), Kind.CHOICE, value, 0, 0, choices);
    }

    private static Option text(Module module, String label, String value) {
        return add(module, label, key(label), Kind.TEXT, value, 0, 0);
    }

    private static Option[] palette(String name, int red) {
        return new Option[]{decimal(CHEST_ESP, name + " R", red, 0, 1), decimal(CHEST_ESP, name + " G", 1, 0, 1),
                decimal(CHEST_ESP, name + " B", 0, 0, 1), decimal(CHEST_ESP, name + " A", 1, 0, 1)};
    }
}
