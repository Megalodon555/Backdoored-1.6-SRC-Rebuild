package com.backdoored.client;

import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;

public final class BackdooredCommand extends CommandBase {
    private static final List<String> OPERATIONS = Arrays.asList("menu", "compact", "toggle", "set", "bind", "unbind",
            "drawn", "friend", "grabcoords", "reloadsound", "disconnect", "help", "prefix", "save", "load", "import",
            "fakemsg", "fakeplayer", "viewinv", "spectate", "builder", "nomadbase");

    private final ClientSettings settings;
    private final ClientActions actions;
    private final Friends friends;
    private final CombatModules combat;
    private final Builder builder;
    private final Minecraft mc = Minecraft.getMinecraft();
    private EntityOtherPlayerMP dummy;

    BackdooredCommand(ClientSettings settings, ClientActions actions, Friends friends, CombatModules combat, Builder builder) {
        this.settings = settings;
        this.actions = actions;
        this.friends = friends;
        this.combat = combat;
        this.builder = builder;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void legacyPrefix(ClientChatEvent event) {
        if (mc.player == null) {
            return;
        }
        String message = event.getMessage();
        String prefix = settings.prefix();
        boolean configured = message.startsWith(prefix);
        if (!configured && !message.startsWith(".") && !message.startsWith("-")) {
            return;
        }
        String[] parts = message.substring(configured ? prefix.length() : 1).trim().split("\\s+");
        if (!configured && !OPERATIONS.contains(alias(parts[0]))) {
            return;
        }
        event.setCanceled(true);
        try {
            execute(null, mc.player, parts);
        } catch (CommandException error) {
            mc.player.sendMessage(new TextComponentString(error.getMessage()));
        }
    }

    @Override
    public String getName() {
        return "backdoored";
    }

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("bd");
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/bd <" + String.join("|", OPERATIONS) + ">";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        String operation = args.length == 0 ? "" : alias(args[0]);
        if (!OPERATIONS.contains(operation)) {
            sender.sendMessage(new TextComponentString(getUsage(sender)));
            return;
        }
        switch (operation) {
            case "menu":
                actions.openMenu(settings, false);
                break;
            case "compact":
                actions.openMenu(settings, true);
                break;
            case "toggle":
                Module module = module(String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
                settings.toggle(module);
                if (!settings.isAction(module) && !settings.enabled(Module.MSG_ON_TOGGLE)) {
                    sender.sendMessage(new TextComponentString(module.label + ": " + (settings.enabled(module) ? "ON" : "OFF")));
                }
                break;
            case "set":
                if (args.length < 4) {
                    throw new CommandException("/bd set <module_key> <option_key> <value>");
                }
                edit(sender, module(args[1]), args[2], String.join(" ", Arrays.copyOfRange(args, 3, args.length)));
                break;
            case "bind":
                bind(sender, args);
                break;
            case "unbind":
                if (args.length < 2) {
                    throw new CommandException("/bd unbind <module_key>");
                }
                edit(sender, module(String.join(" ", Arrays.copyOfRange(args, 1, args.length))), "bind", "NONE");
                break;
            case "drawn":
                if (args.length < 2) {
                    throw new CommandException("/bd drawn <module_key>");
                }
                Module drawn = module(args[1]);
                edit(sender, drawn, "is_visible", String.valueOf(!settings.visible(drawn)));
                break;
            case "friend":
                friend(sender, args);
                break;
            case "grabcoords":
                sender.sendMessage(new TextComponentString(actions.copyCoordinates()));
                break;
            case "reloadsound":
                sender.sendMessage(new TextComponentString(actions.reloadSound()));
                break;
            case "disconnect":
                actions.disconnect();
                break;
            case "help":
                sender.sendMessage(new TextComponentString(getUsage(sender)));
                sender.sendMessage(new TextComponentString("Chat: .help, .bind <module> <key> (or " + settings.prefix() + "help)."));
                break;
            case "prefix":
                try {
                    if (args.length == 2) {
                        settings.prefix(args[1]);
                    }
                    sender.sendMessage(new TextComponentString("Backdoored prefix: " + settings.prefix()));
                } catch (IllegalArgumentException error) {
                    throw new CommandException(error.getMessage());
                }
                break;
            case "save":
            case "load":
                if (args.length != 2) {
                    throw new CommandException("/bd " + operation + " <profile>");
                }
                try {
                    if ("save".equals(operation)) {
                        settings.saveProfile(args[1]);
                    } else {
                        settings.loadProfile(args[1]);
                    }
                    sender.sendMessage(new TextComponentString("Profile " + args[1] + ("save".equals(operation) ? " saved." : " loaded.")));
                } catch (IOException | IllegalArgumentException error) {
                    throw new CommandException(error.getMessage());
                }
                break;
            case "import":
                if (args.length < 2) {
                    throw new CommandException("/bd import <friends-file>");
                }
                try {
                    int count = friends.importFile(Paths.get(String.join(" ", Arrays.copyOfRange(args, 1, args.length))));
                    sender.sendMessage(new TextComponentString("Imported " + count + " friends."));
                } catch (IOException | IllegalArgumentException error) {
                    throw new CommandException(error.getMessage());
                }
                break;
            case "spectate":
                requireWorld();
                if (args.length != 2) {
                    throw new CommandException("/bd spectate <player|self>");
                }
                mc.setRenderViewEntity("off".equalsIgnoreCase(args[1]) || "self".equalsIgnoreCase(args[1])
                        ? mc.player : player(args[1]));
                break;
            case "viewinv":
                requireWorld();
                if (args.length != 2) {
                    throw new CommandException("/bd viewinv <player>");
                }
                actions.openScreen(combat.inspect(player(args[1])));
                break;
            case "fakeplayer":
                requireWorld();
                fakePlayer(args, sender);
                break;
            case "fakemsg":
                if (args.length < 3) {
                    throw new CommandException("/bd fakemsg <name> <message>");
                }
                sender.sendMessage(new TextComponentString("<" + args[1] + "> "
                        + String.join(" ", Arrays.copyOfRange(args, 2, args.length))));
                break;
            case "builder":
                requireWorld();
                sender.sendMessage(new TextComponentString(builder.command(Arrays.copyOfRange(args, 1, args.length))));
                break;
            case "nomadbase":
                requireWorld();
                sender.sendMessage(new TextComponentString(builder.nomad(Arrays.copyOfRange(args, 1, args.length))));
                break;
            default:
                throw new CommandException(getUsage(sender));
        }
    }

    private String alias(String value) {
        switch (value.toLowerCase(java.util.Locale.ROOT)) {
            case "t": return "toggle";
            case "visible": case "shown": return "drawn";
            case "keybind": return "bind";
            case "friends": return "friend";
            case "commands": return "help";
            case "msg": case "impersonate": return "fakemsg";
            case "inventory": case "inventoryview": return "viewinv";
            case "view": case "watch": case "possess": return "spectate";
            case "importfriends": return "import";
            case "fitbase": case "autonomadbase": return "nomadbase";
            case "build": case "br": return "builder";
            default: return value.toLowerCase(java.util.Locale.ROOT);
        }
    }

    private void requireWorld() throws CommandException {
        if (mc.player == null || mc.world == null) {
            throw new CommandException("Join a world first.");
        }
    }

    private EntityPlayer player(String name) throws CommandException {
        for (EntityPlayer player : mc.world.playerEntities) {
            if (player.getName().equalsIgnoreCase(name) || player.getDisplayNameString().equalsIgnoreCase(name)) {
                return player;
            }
        }
        throw new CommandException("Player is not loaded: " + name);
    }

    private void fakePlayer(String[] args, ICommandSender sender) throws CommandException {
        if (dummy != null && dummy.world == mc.world) {
            mc.world.removeEntityFromWorld(dummy.getEntityId());
        }
        dummy = null;
        if (args.length == 2 && "off".equalsIgnoreCase(args[1])) {
            return;
        }
        String name = args.length == 2 ? args[1] : "FakePlayer";
        if (!name.matches("[A-Za-z0-9_]{1,16}")) {
            throw new CommandException("Expected a Minecraft player name.");
        }
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("BackdooredDummy:" + name)
                .getBytes(StandardCharsets.UTF_8)), name);
        dummy = new EntityOtherPlayerMP(mc.world, profile);
        dummy.copyLocationAndAnglesFrom(mc.player);
        dummy.inventory.copyInventory(mc.player.inventory);
        int id = -17101;
        while (mc.world.getEntityByID(id) != null) {
            id--;
        }
        mc.world.addEntityToWorld(id, dummy);
        sender.sendMessage(new TextComponentString("Created local dummy " + name));
    }

    private Module module(String key) throws CommandException {
        Module module = Module.find(key);
        if (module == null) {
            throw new CommandException("Unknown module. Use Tab to complete its name.");
        }
        return module;
    }

    private void bind(ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 2) {
            throw new CommandException(".bind <module> [key]");
        }
        Module exact = Module.find(String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
        if (exact != null) {
            sender.sendMessage(new TextComponentString(exact.label + " / Bind: " + settings.value(settings.option(exact, "bind"))));
            return;
        }
        if (args.length < 3) {
            throw new CommandException("Unknown module. Usage: .bind <module> [key]");
        }
        Module target = module(String.join(" ", Arrays.copyOfRange(args, 1, args.length - 1)));
        String key = args[args.length - 1].toUpperCase(Locale.ROOT);
        if (";".equals(key)) {
            key = "SEMICOLON";
        }
        if (!"NONE".equals(key) && Keyboard.getKeyIndex(key) == Keyboard.KEY_NONE) {
            throw new CommandException("Unknown key: " + args[args.length - 1]);
        }
        edit(sender, target, "bind", key);
    }

    private void edit(ICommandSender sender, Module module, String key, String value) throws CommandException {
        Option option = settings.option(module, key);
        if (option == null) {
            throw new CommandException("Unknown setting '" + key + "' for " + module.label);
        }
        settings.set(option, value);
        settings.save();
        sender.sendMessage(new TextComponentString(module.label + " / " + option.label + ": " + settings.value(option)));
    }

    private void friend(ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 1 || args.length == 2 && "list".equals(args[1])) {
            sender.sendMessage(new TextComponentString("Friends: " + String.join(", ", friends.list())));
            return;
        }
        if (args.length != 3 || (!"add".equals(args[1]) && !"remove".equals(args[1]))) {
            throw new CommandException("/bd friend <list|add <name>|remove <name>>");
        }
        try {
            boolean changed = friends.change(args[2], "add".equals(args[1]));
            sender.sendMessage(new TextComponentString(changed ? "Friends list updated." : "Friends list unchanged."));
        } catch (IOException | IllegalArgumentException error) {
            throw new CommandException(error.getMessage());
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                         @Nullable BlockPos pos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, OPERATIONS);
        }
        if (args.length == 2 && Arrays.asList("toggle", "set", "bind", "unbind", "drawn").contains(args[0])) {
            return getListOfStringsMatchingLastWord(args,
                    Arrays.stream(Module.ALL).map(module -> module.key).collect(Collectors.toList()));
        }
        if (args.length == 3 && "set".equals(args[0])) {
            Module module = Module.find(args[1]);
            if (module != null) {
                return getListOfStringsMatchingLastWord(args,
                        settings.options(module).stream().map(option -> option.key).collect(Collectors.toList()));
            }
        }
        return Collections.emptyList();
    }
}
