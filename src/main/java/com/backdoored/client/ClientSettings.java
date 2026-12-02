package com.backdoored.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;

final class ClientSettings {
    private final Configuration config;
    private final EnumMap<Module, Property> enabled = new EnumMap<>(Module.class);
    private final EnumMap<Module, List<Option>> options = new EnumMap<>(Module.class);
    private final EnumMap<Module, Runnable> actions = new EnumMap<>(Module.class);
    private final Map<Option, Property> properties = new HashMap<>();
    private final Map<String, Panel> panels = new LinkedHashMap<>();
    private final List<String> panelOrder = new ArrayList<>(Arrays.asList(Module.CATEGORIES));
    private Module expandedModule;
    private final Property prefix;
    private final Path legacyDirectory;

    ClientSettings(File file, File legacyFile, Logger logger) {
        legacyDirectory = legacyFile.toPath().getParent();
        JsonObject legacy = readLegacy(legacyFile, logger);
        JsonObject hacks = object(legacy, "Hacks");
        config = new Configuration(file);
        config.load();
        for (Module module : Module.ALL) {
            JsonObject previous = object(hacks, module.label);
            enabled.put(module, config.get("modules", module.key,
                    bool(primitive(previous, "Enabled", ""), module.defaultEnabled()), module.description));
            List<Option> moduleOptions = Option.create(module);
            options.put(module, moduleOptions);
            for (Option option : moduleOptions) {
                String initial = checked(option, primitive(previous, option.label, option.defaultValue));
                String category = module.key;
                Property property;
                switch (option.kind) {
                    case TOGGLE:
                        property = config.get(category, option.key, Boolean.parseBoolean(initial), option.label);
                        break;
                    case INTEGER:
                        property = config.get(category, option.key, Integer.parseInt(initial), option.label,
                                (int) option.minimum, (int) option.maximum);
                        break;
                    case DECIMAL:
                        property = config.get(category, option.key, Double.parseDouble(initial), option.label,
                                option.minimum, option.maximum);
                        break;
                    default:
                        property = config.get(category, option.key, initial, option.label);
                        break;
                }
                properties.put(option, property);
                String valid = checked(option, property.getString());
                if (!valid.equals(property.getString())) {
                    property.set(valid);
                }
            }
        }
        JsonObject categories = object(legacy, "EnumCategory");
        int y = 25;
        for (String name : Module.CATEGORIES) {
            String category = "clickgui_" + Module.normalize(name);
            JsonObject previous = object(categories, name);
            panels.put(name, new Panel(
                    config.get(category, "x", number(primitive(previous, "x", "25"), 25)),
                    config.get(category, "y", number(primitive(previous, "y", String.valueOf(y)), y)),
                    config.get(category, "open", bool(primitive(previous, "open", ""), false))));
            y += 21;
        }
        String oldPrefix = primitive(object(legacy, "Commands"), "prefix", ".");
        prefix = config.get("commands", "prefix", validPrefix(oldPrefix) ? oldPrefix : ".");
        if (!validPrefix(prefix.getString())) {
            prefix.set(".");
        }
        save();
    }

    List<String> panelOrder() {
        return Collections.unmodifiableList(panelOrder);
    }

    void raisePanel(String category) {
        panelOrder.remove(category);
        panelOrder.add(category);
    }

    Module expandedModule() {
        return expandedModule;
    }

    void expandModule(Module module) {
        expandedModule = module;
    }

    String prefix() { return prefix.getString(); }

    private static boolean validPrefix(String value) {
        return value.matches("[^/\\s]{1,8}");
    }

    void prefix(String value) {
        if (!validPrefix(value)) {
            throw new IllegalArgumentException("Expected 1–8 non-space characters without '/'.");
        }
        prefix.set(value);
        save();
    }

    private Path profile(String name) {
        if (!name.matches("[A-Za-z0-9_-]{1,32}")) {
            throw new IllegalArgumentException("Profile names may use letters, digits, '_' and '-'.");
        }
        return legacyDirectory.resolve("config-" + name.toLowerCase(Locale.ROOT) + ".json");
    }

    void saveProfile(String name) throws IOException {
        Path target = profile(name);
        JsonObject root = new JsonObject();
        JsonObject hacks = new JsonObject();
        JsonObject categories = new JsonObject();
        JsonObject commands = new JsonObject();
        for (Module module : Module.ALL) {
            JsonObject entry = new JsonObject();
            entry.addProperty("Enabled", enabled(module));
            for (Option option : options(module)) {
                if (option.kind == Option.Kind.TOGGLE) {
                    entry.addProperty(option.label, flag(option));
                } else if (option.kind == Option.Kind.INTEGER) {
                    entry.addProperty(option.label, integer(option));
                } else if (option.kind == Option.Kind.DECIMAL) {
                    entry.addProperty(option.label, decimal(option));
                } else {
                    entry.addProperty(option.label, value(option));
                }
            }
            hacks.add(module.label, entry);
        }
        panels.forEach((key, panel) -> {
            JsonObject entry = new JsonObject();
            entry.addProperty("x", panel.x());
            entry.addProperty("y", panel.y());
            entry.addProperty("open", panel.open());
            categories.add(key, entry);
        });
        commands.addProperty("prefix", prefix());
        root.add("Hacks", hacks);
        root.add("EnumCategory", categories);
        root.add("Commands", commands);
        Files.createDirectories(legacyDirectory);
        Path pending = Files.createTempFile(legacyDirectory, "profile-", ".tmp");
        try {
            try (Writer output = Files.newBufferedWriter(pending, StandardCharsets.UTF_8)) {
                new GsonBuilder().setPrettyPrinting().create().toJson(root, output);
            }
            Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    void loadProfile(String name) throws IOException {
        JsonObject root;
        try (Reader reader = Files.newBufferedReader(profile(name), StandardCharsets.UTF_8)) {
            root = new JsonParser().parse(reader).getAsJsonObject();
        } catch (RuntimeException error) {
            throw new IOException("Invalid profile: " + error.getMessage(), error);
        }
        JsonObject hacks = object(root, "Hacks");
        for (Module module : Module.ALL) {
            JsonObject entry = object(hacks, module.label);
            if (!isAction(module) && entry.has("Enabled")) {
                enabled.get(module).set(bool(primitive(entry, "Enabled", ""), enabled(module)));
            }
            for (Option option : options(module)) {
                if (entry.has(option.label)) {
                    set(option, primitive(entry, option.label, value(option)));
                }
            }
        }
        JsonObject categories = object(root, "EnumCategory");
        panels.forEach((key, panel) -> {
            JsonObject entry = object(categories, key);
            panel.move(number(primitive(entry, "x", ""), panel.x()), number(primitive(entry, "y", ""), panel.y()));
            if (bool(primitive(entry, "open", ""), panel.open()) != panel.open()) {
                panel.toggle();
            }
        });
        String oldPrefix = primitive(object(root, "Commands"), "prefix", prefix());
        if (validPrefix(oldPrefix)) {
            prefix.set(oldPrefix);
        }
        save();
    }

    private static JsonObject readLegacy(File file, Logger logger) {
        if (file.isFile()) {
            try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                JsonElement root = new JsonParser().parse(reader);
                if (root.isJsonObject()) {
                    return root.getAsJsonObject();
                }
            } catch (IOException | RuntimeException error) {
                logger.warn("Could not import settings from {}", file, error);
            }
        }
        return new JsonObject();
    }

    private static JsonObject object(JsonObject parent, String key) {
        String normalized = Module.normalize(key);
        for (Map.Entry<String, JsonElement> entry : parent.entrySet()) {
            if (Module.normalize(entry.getKey()).equals(normalized) && entry.getValue().isJsonObject()) {
                return entry.getValue().getAsJsonObject();
            }
        }
        return new JsonObject();
    }

    private static String primitive(JsonObject parent, String key, String fallback) {
        JsonElement element = parent.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : fallback;
    }

    private static boolean bool(String value, boolean fallback) {
        return "true".equalsIgnoreCase(value) || (!"false".equalsIgnoreCase(value) && fallback);
    }

    private static int number(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String checked(Option option, String value) {
        switch (option.kind) {
            case TOGGLE:
                return String.valueOf(bool(value, Boolean.parseBoolean(option.defaultValue)));
            case INTEGER:
            case DECIMAL:
                try {
                    double parsed = Double.parseDouble(value);
                    if (Double.isFinite(parsed)) {
                        double clamped = Math.max(option.minimum, Math.min(option.maximum, parsed));
                        if (option.kind == Option.Kind.INTEGER) {
                            return String.valueOf(Math.round(clamped));
                        }
                        return String.valueOf(Math.round(clamped * 10000) / 10000.0);
                    }
                } catch (NumberFormatException ignored) {
                    // Invalid entries use the option default.
                }
                return option.defaultValue;
            case CHOICE:
                for (String choice : option.choices) {
                    if (choice.equalsIgnoreCase(value)) {
                        return choice;
                    }
                }
                return option.defaultValue;
            case BIND:
                String key = value.toUpperCase(Locale.ROOT);
                return "NONE".equals(key) || Keyboard.getKeyIndex(key) > 0 ? key : option.defaultValue;
            default:
                return value.substring(0, Math.min(256, value.length())).replace('\n', ' ').replace('\r', ' ');
        }
    }

    List<Option> options(Module module) {
        return options.get(module);
    }

    Option option(Module module, String name) {
        String normalized = Module.normalize(name);
        for (Option option : options(module)) {
            if (Module.normalize(option.label).equals(normalized) || Module.normalize(option.key).equals(normalized)) {
                return option;
            }
        }
        return null;
    }

    String value(Option option) {
        return properties.get(option).getString();
    }

    int integer(Option option) {
        return properties.get(option).getInt();
    }

    double decimal(Option option) {
        return properties.get(option).getDouble();
    }

    boolean flag(Option option) {
        return properties.get(option).getBoolean();
    }

    void set(Option option, String value) {
        properties.get(option).set(checked(option, value));
    }

    boolean visible(Module module) {
        return flag(options(module).get(0));
    }

    int bind(Module module) {
        return Keyboard.getKeyIndex(value(options(module).get(1)));
    }

    Panel panel(String category) {
        return panels.get(category);
    }

    boolean enabled(Module module) {
        return !actions.containsKey(module) && enabled.get(module).getBoolean();
    }

    void action(Module module, Runnable action) {
        actions.put(module, action);
    }

    boolean isAction(Module module) {
        return actions.containsKey(module);
    }

    void toggle(Module module) {
        Runnable action = actions.get(module);
        if (action != null) {
            action.run();
            return;
        }
        boolean value = !enabled(module);
        enabled.get(module).set(value);
        save();
        if (enabled(Module.MSG_ON_TOGGLE) && Minecraft.getMinecraft().player != null) {
            Minecraft.getMinecraft().player.sendMessage(new TextComponentString(
                    "[Backdoored] " + module.label + (value ? " enabled" : " disabled")));
        }
    }

    void save() {
        if (config.hasChanged()) {
            config.save();
        }
    }

    static final class Panel {
        private final Property x;
        private final Property y;
        private final Property open;

        Panel(Property x, Property y, Property open) {
            this.x = x;
            this.y = y;
            this.open = open;
        }

        int x() { return x.getInt(); }
        int y() { return y.getInt(); }
        boolean open() { return open.getBoolean(); }
        void move(int left, int top) { x.set(left); y.set(top); }
        void toggle() { open.set(!open()); }
    }
}
