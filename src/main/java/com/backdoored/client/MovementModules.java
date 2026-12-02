package com.backdoored.client;

import net.minecraft.block.BlockBed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MovementInput;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class MovementModules {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private EntityPlayerSP posedPlayer;
    private float oldPitch;
    private float oldPrevPitch;
    private long nextQueue;
    private boolean twerkOn;
    private boolean popbob;

    MovementModules(ClientSettings settings) {
        this.settings = settings;
    }

    @SubscribeEvent
    public void input(InputUpdateEvent event) {
        if (event.getEntityPlayer() != mc.player || mc.player == null || mc.currentScreen != null || !settings.enabled(Module.TWERK)) {
            return;
        }
        MovementInput movement = event.getMovementInput();
        if (!movement.sneak && mc.player.ticksExisted % 4 < 2) {
            movement.sneak = true;
            movement.moveForward *= 0.3F;
            movement.moveStrafe *= 0.3F;
        }
    }

    @SubscribeEvent
    public void bed(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntityPlayer() == mc.player && settings.enabled(Module.ANTI_BED_TRAP)
                && event.getWorld().getBlockState(event.getPos()).getBlock() instanceof BlockBed) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        boolean twerkEnabled = settings.enabled(Module.TWERK);
        EntityPlayerSP player = mc.player;
        if (player == null) {
            nextQueue = 0;
            twerkOn = false;
            popbob = false;
            return;
        }
        if (popbob != settings.enabled(Module.POPBOB)) {
            popbob = settings.enabled(Module.POPBOB);
            player.refreshDisplayName();
        }
        if (twerkOn != twerkEnabled) {
            twerkOn = twerkEnabled;
            if (settings.flag(Option.TWERK_LOG)) {
                player.sendMessage(new TextComponentString("Twerk: " + (twerkOn ? "ON" : "OFF")));
            }
        }
        if (!settings.enabled(Module.CONSTANT_QUEUE)) {
            nextQueue = 0;
        } else if (mc.getCurrentServerData() != null
                && (!settings.flag(Option.QUEUE_END) || player.dimension == 1) && System.nanoTime() >= nextQueue) {
            nextQueue = System.nanoTime() + 30_000_000_000L;
            player.sendChatMessage("/queue main");
        }
        if (mc.isGamePaused() || mc.currentScreen != null || !player.isEntityAlive() || player.isSpectator()) {
            return;
        }
        if (settings.enabled(Module.FAKE_ITEM)) {
            player.inventory.currentItem = settings.integer(Option.FAKE_ITEM_SLOT) - 1;
        }
        if (player.isElytraFlying() && settings.enabled(Module.ELYTRA_FLIGHT)) {
            elytra(player);
        } else if (settings.enabled(Module.SPEED) && !player.isRiding() && !player.isOnLadder()
                && !player.isInWater() && !player.capabilities.isFlying && !player.isElytraFlying()) {
            speed(player);
        }
    }

    @SubscribeEvent
    public void name(PlayerEvent.NameFormat event) {
        if (event.getEntityPlayer() == mc.player && settings.enabled(Module.POPBOB)) {
            event.setDisplayname("popbob");
        }
    }

    private void speed(EntityPlayerSP player) {
        double forward = player.movementInput.moveForward;
        double strafe = player.movementInput.moveStrafe;
        if (settings.flag(Option.SPEED_FORWARD) && forward <= 0 || forward == 0 && strafe == 0) {
            return;
        }
        double direction = Math.toRadians(player.rotationYaw) - Math.atan2(strafe, forward);
        String preset = settings.value(Option.SPEED_MODE);
        if ("strafe other thing idk".equals(preset)) {
            player.motionX -= 0.2 * Math.sin(direction);
            player.motionZ += 0.2 * Math.cos(direction);
            return;
        }
        boolean custom = "Custom".equals(preset);
        player.setSprinting(true);
        if (player.onGround) {
            player.motionY = custom ? settings.decimal(Option.SPEED_JUMP) : 0.405;
            double boost = custom ? settings.decimal(Option.SPEED_GROUND) : 0.2;
            player.motionX -= boost * Math.sin(direction);
            player.motionZ += boost * Math.cos(direction);
        } else {
            double speed = Math.hypot(player.motionX, player.motionZ)
                    * (custom ? settings.decimal(Option.SPEED_AIR) : 1.0064);
            player.motionX = -Math.sin(direction) * speed;
            player.motionZ = Math.cos(direction) * speed;
        }
    }

    private void elytra(EntityPlayerSP player) {
        MovementInput input = player.movementInput;
        double yaw = Math.toRadians(player.rotationYaw);
        switch (settings.value(Option.ELYTRA_MODE)) {
            case "flight":
                double flight = settings.decimal(Option.ELYTRA_FLIGHT_SPEED);
                player.motionY += flight * ((input.jump ? 1 : 0) - (input.sneak ? 1 : 0));
                break;
            case "control":
                double speed = settings.decimal(Option.ELYTRA_CONTROL);
                double pitch = Math.toRadians(player.rotationPitch);
                player.motionX = speed * (-Math.sin(yaw) * Math.cos(pitch) * input.moveForward + Math.cos(yaw) * input.moveStrafe);
                player.motionZ = speed * (Math.cos(yaw) * Math.cos(pitch) * input.moveForward + Math.sin(yaw) * input.moveStrafe);
                player.motionY = input.jump ? speed : input.sneak ? -speed : -Math.sin(pitch) * speed * input.moveForward;
                break;
            default:
                double boost = settings.decimal(Option.ELYTRA_BOOST) * input.moveForward;
                player.motionX -= Math.sin(yaw) * boost;
                player.motionZ += Math.cos(yaw) * boost;
                break;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void pose(RenderPlayerEvent.Pre event) {
        if (event.getEntityPlayer() == mc.player && settings.enabled(Module.FAKE_ROTATION)) {
            posedPlayer = mc.player;
            oldPitch = posedPlayer.rotationPitch;
            oldPrevPitch = posedPlayer.prevRotationPitch;
            posedPlayer.rotationPitch = -90;
            posedPlayer.prevRotationPitch = -90;
        }
    }

    @SubscribeEvent
    public void restorePose(RenderPlayerEvent.Post event) {
        if (event.getEntityPlayer() == posedPlayer) {
            restorePose();
        }
    }

    @SubscribeEvent
    public void endFrame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            restorePose();
        }
    }

    private void restorePose() {
        if (posedPlayer != null) {
            posedPlayer.rotationPitch = oldPitch;
            posedPlayer.prevRotationPitch = oldPrevPitch;
            posedPlayer = null;
        }
    }
}
