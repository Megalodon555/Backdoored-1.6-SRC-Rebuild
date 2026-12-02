package com.backdoored.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.entity.player.EntityPlayer;
import org.apache.logging.log4j.Logger;

final class Friends {
    private final Path directory;
    private final Path file;
    private final Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    Friends(Path directory, Logger logger) {
        this.directory = directory;
        this.file = directory.resolve("friends.txt");
        try {
            if (Files.isRegularFile(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    if (valid(line.trim())) {
                        names.add(line.trim());
                    }
                }
            }
        } catch (IOException error) {
            logger.warn("Could not read the Backdoored friends list", error);
        }
    }

    boolean contains(EntityPlayer player) {
        return names.contains(player.getName());
    }

    List<String> list() {
        return Collections.unmodifiableList(new ArrayList<>(names));
    }

    boolean change(String name, boolean add) throws IOException {
        if (!valid(name)) {
            throw new IllegalArgumentException("Expected a Minecraft player name.");
        }
        Set<String> updated = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        updated.addAll(names);
        if (!(add ? updated.add(name) : updated.remove(name))) {
            return false;
        }
        save(updated);
        return true;
    }

    int importFile(Path path) throws IOException {
        if (!Files.isRegularFile(path) || Files.size(path) > 1024 * 1024) {
            throw new IOException("Expected a text or JSON friends file up to 1 MiB.");
        }
        Set<String> imported = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        imported.addAll(names);
        if (path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".json")) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                JsonElement root = new JsonParser().parse(reader);
                JsonElement entries = root.isJsonObject() ? root.getAsJsonObject().get("friends") : root;
                if (entries == null || !entries.isJsonArray()) {
                    throw new IOException("Expected a JSON array or a 'friends' array.");
                }
                for (JsonElement entry : entries.getAsJsonArray()) {
                    JsonElement value = entry.isJsonObject() ? entry.getAsJsonObject().get("name") : entry;
                    if (value != null && value.isJsonPrimitive() && valid(value.getAsString())) {
                        imported.add(value.getAsString());
                    }
                }
            } catch (RuntimeException error) {
                throw new IOException("Invalid friends JSON", error);
            }
        } else {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                String name = line.trim().split(":", 2)[0].trim();
                if (valid(name)) {
                    imported.add(name);
                }
            }
        }
        int added = imported.size() - names.size();
        if (added > 0) {
            save(imported);
        }
        return added;
    }

    private void save(Set<String> updated) throws IOException {
        Files.createDirectories(directory);
        Path pending = Files.createTempFile(directory, "friends-", ".tmp");
        try {
            Files.write(pending, updated, StandardCharsets.UTF_8);
            Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
        names.clear();
        names.addAll(updated);
    }

    private boolean valid(String name) {
        return name.matches("[A-Za-z0-9_]{1,16}");
    }
}
