package com.backdoored.client;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

public final class LocalWorldModules {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final Field portal = ReflectionHelper.findField(Entity.class, "inPortal", "field_71087_bX");
    private final Field portalCounter = ReflectionHelper.findField(Entity.class, "portalCounter", "field_82153_h");
    private final Map<EntityItem, String> labels = new WeakHashMap<>();
    private volatile Rules rules;
    private EntityPlayerMP trackedPlayer;
    private int portalTicks;

    LocalWorldModules(ClientSettings settings) {
        this.settings = settings;
    }

    @SubscribeEvent
    public void update(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        boolean enabled = settings.enabled(Module.PICKUP_TWEAKS);
        if (mc.player == null || !mc.isSingleplayer()) {
            rules = null;
        } else {
            boolean portalActive = settings.enabled(Module.INSTANT_PORTAL);
            Rules current = rules;
            Rules next = new Rules(mc.player.getUniqueID(), portalActive ? settings.integer(Option.PORTAL_WAIT) : -1,
                    settings.integer(Option.PORTAL_COOLDOWN), enabled ? settings.integer(Option.PICKUP_DELAY) : -1,
                    enabled && settings.flag(Option.NO_PICKUP));
            if (current == null || !next.same(current)) {
                rules = next;
            }
        }
        if (!enabled || mc.world == null) {
            labels.forEach((item, previous) -> {
                item.setCustomNameTag(previous);
                item.setAlwaysRenderNameTag(false);
            });
            labels.clear();
        } else if (mc.player != null && mc.player.ticksExisted % 10 == 0) {
            for (Entity entity : mc.world.loadedEntityList) {
                if (entity instanceof EntityItem && !entity.getAlwaysRenderNameTag()) {
                    EntityItem item = (EntityItem) entity;
                    labels.putIfAbsent(item, item.getCustomNameTag());
                    item.setAlwaysRenderNameTag(true);
                }
                if (entity instanceof EntityItem && labels.containsKey(entity)) {
                    EntityItem item = (EntityItem) entity;
                    item.setCustomNameTag(Math.min(100, item.getAge() * 100 / Math.max(1, item.lifespan)) + "%");
                }
            }
        }
    }

    @SubscribeEvent
    public void portal(TickEvent.PlayerTickEvent event) throws IllegalAccessException {
        Rules active = rules;
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof EntityPlayerMP)
                || active == null || active.wait < 0 || !active.matches(event.player)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (trackedPlayer != player) {
            portalTicks = 0;
            trackedPlayer = player;
        }
        if (player.timeUntilPortal > active.cooldown) {
            player.timeUntilPortal = active.cooldown;
        }
        if (portal.getBoolean(player) && player.timeUntilPortal == 0) {
            int max = player.getMaxInPortalTime();
            portalCounter.setInt(player, Math.max(0, max - active.wait + portalTicks));
            portalTicks++;
        } else {
            portalTicks = 0;
        }
    }

    @SubscribeEvent
    public void toss(ItemTossEvent event) {
        Rules active = rules;
        if (active != null && active.delay >= 0 && active.matches(event.getPlayer())) {
            event.getEntityItem().setPickupDelay(active.delay);
        }
    }

    @SubscribeEvent
    public void pickup(EntityItemPickupEvent event) {
        Rules active = rules;
        if (active != null && active.noPickup && active.matches(event.getEntityPlayer())) {
            event.setCanceled(true);
        }
    }

    private static final class Rules {
        final UUID id;
        final int wait;
        final int cooldown;
        final int delay;
        final boolean noPickup;

        Rules(UUID id, int wait, int cooldown, int delay, boolean noPickup) {
            this.id = id;
            this.wait = wait;
            this.cooldown = cooldown;
            this.delay = delay;
            this.noPickup = noPickup;
        }

        boolean matches(EntityPlayer player) {
            return !player.world.isRemote && player.getUniqueID().equals(id);
        }

        boolean same(Rules other) {
            return id.equals(other.id) && wait == other.wait && cooldown == other.cooldown && delay == other.delay
                    && noPickup == other.noPickup;
        }
    }
}
