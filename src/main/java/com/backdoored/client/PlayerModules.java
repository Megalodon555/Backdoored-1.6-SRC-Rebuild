package com.backdoored.client;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.ClickType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovementInput;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class PlayerModules {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final Set<UUID> strengthenedPlayers = new HashSet<>();
    private WorldClient trackedWorld;
    private int inventoryCooldown;

    PlayerModules(ClientSettings settings) {
        this.settings = settings;
    }

    @SubscribeEvent
    public void inventoryMovement(InputUpdateEvent event) {
        if (event.getEntityPlayer() != mc.player || !settings.enabled(Module.GUI_MOVE)
                || !(mc.currentScreen instanceof GuiContainer) || mc.player.isSpectator()) {
            return;
        }
        MovementInput movement = event.getMovementInput();
        GameSettings keys = mc.gameSettings;
        movement.forwardKeyDown = GameSettings.isKeyDown(keys.keyBindForward);
        movement.backKeyDown = GameSettings.isKeyDown(keys.keyBindBack);
        movement.leftKeyDown = GameSettings.isKeyDown(keys.keyBindLeft);
        movement.rightKeyDown = GameSettings.isKeyDown(keys.keyBindRight);
        movement.moveForward = (movement.forwardKeyDown ? 1 : 0) - (movement.backKeyDown ? 1 : 0);
        movement.moveStrafe = (movement.leftKeyDown ? 1 : 0) - (movement.rightKeyDown ? 1 : 0);
        movement.jump = GameSettings.isKeyDown(keys.keyBindJump);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (trackedWorld != mc.world) {
            trackedWorld = mc.world;
            strengthenedPlayers.clear();
            inventoryCooldown = 0;
        }
        EntityPlayerSP player = mc.player;
        if (player == null || mc.world == null || !player.isEntityAlive()) {
            return;
        }
        if (settings.enabled(Module.ROTATION_LOCK) && mc.currentScreen == null) {
            switch (settings.value(Option.FACING)) {
                case "East": player.rotationYaw = 90; break;
                case "South": player.rotationYaw = 180; break;
                case "West": player.rotationYaw = -90; break;
                default: player.rotationYaw = 0; break;
            }
        }
        detectStrength(player);
        if (inventoryCooldown > 0) {
            inventoryCooldown--;
        } else if ((mc.currentScreen == null || mc.currentScreen instanceof GuiInventory) && !player.isSpectator() && !player.isCreative()
                && player.openContainer == player.inventoryContainer && player.inventory.getItemStack().isEmpty()) {
            if (equipTotem(player)) {
                inventoryCooldown = 4;
            } else if (mc.currentScreen == null && replenishHotbar(player)) {
                inventoryCooldown = settings.integer(Option.REPLENISH_COOLDOWN);
            }
        }
    }

    private boolean equipTotem(EntityPlayerSP player) {
        if (!settings.enabled(Module.AUTO_TOTEM)) {
            return false;
        }
        int target;
        if (player.getHeldItemOffhand().isEmpty()
                && (settings.flag(Option.TOTEM_ALWAYS) || player.getHealth() <= settings.integer(Option.TOTEM_HEALTH))) {
            target = 45;
        } else if (settings.flag(Option.TOTEM_REFILL)) {
            target = 36 + Math.max(0, settings.integer(Option.TOTEM_SLOT) - 1);
        } else {
            return false;
        }
        if (player.inventoryContainer.getSlot(target).getHasStack()) {
            return false;
        }
        for (int i = 9; i < 45; i++) {
            if (player.inventoryContainer.getSlot(i).getStack().getItem() == Items.TOTEM_OF_UNDYING) {
                mc.playerController.windowClick(player.inventoryContainer.windowId, i, 0, ClickType.PICKUP, player);
                mc.playerController.windowClick(player.inventoryContainer.windowId, target, 0, ClickType.PICKUP, player);
                return true;
            }
        }
        return false;
    }

    private boolean replenishHotbar(EntityPlayerSP player) {
        if (!settings.enabled(Module.HOTBAR_REPLENISH) || player.isHandActive()) {
            return false;
        }
        for (int hotbar = 0; hotbar < 9; hotbar++) {
            ItemStack low = player.inventory.getStackInSlot(hotbar);
            if (low.isEmpty() || !low.isStackable()
                    || low.getCount() * 100 >= low.getMaxStackSize() * settings.integer(Option.REPLENISH_MINIMUM)) {
                continue;
            }
            int bestSlot = -1;
            int bestCount = low.getCount();
            for (int slot = 9; slot < 36; slot++) {
                ItemStack candidate = player.inventory.getStackInSlot(slot);
                if (candidate.getCount() > bestCount && ItemStack.areItemsEqual(candidate, low)
                        && ItemStack.areItemStackTagsEqual(candidate, low)) {
                    bestSlot = slot;
                    bestCount = candidate.getCount();
                }
            }
            if (bestSlot >= 0) {
                mc.playerController.windowClick(player.inventoryContainer.windowId, bestSlot, hotbar, ClickType.SWAP, player);
                return true;
            }
        }
        return false;
    }

    private void detectStrength(EntityPlayerSP player) {
        if (!settings.enabled(Module.STRENGTH_POT_DETECT)) {
            strengthenedPlayers.clear();
            return;
        }
        Set<UUID> current = new HashSet<>();
        for (EntityPlayer other : mc.world.playerEntities) {
            if (other != player && other.isPotionActive(MobEffects.STRENGTH)
                    && current.add(other.getUniqueID()) && !strengthenedPlayers.contains(other.getUniqueID())) {
                player.sendMessage(new TextComponentString("[Backdoored] " + other.getName() + " has Strength."));
            }
        }
        strengthenedPlayers.retainAll(current);
        strengthenedPlayers.addAll(current);
    }
}
