package com.backdoored.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class Builder {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final CombatModules combat;
    private final Map<String, List<BlockPos>> templates = new LinkedHashMap<>();
    private final Set<BlockPos> recording = new LinkedHashSet<>();
    private String recordName;
    private WorldClient world;
    private BlockPos origin;
    private List<BlockPos> queued;
    private int index;
    private boolean loop;
    private int delay = 2;
    private int next;

    Builder(CombatModules combat) {
        this.combat = combat;
    }

    String command(String[] args) {
        if (args.length == 1) {
            if ("stop".equalsIgnoreCase(args[0])) {
                if (recordName != null && !recording.isEmpty()) {
                    if (templates.size() == 32 && !templates.containsKey(recordName)) {
                        templates.remove(templates.keySet().iterator().next());
                    }
                    templates.put(recordName, new ArrayList<>(recording));
                }
                stop();
                return "Builder stopped.";
            }
            if ("list".equalsIgnoreCase(args[0])) {
                return "Builder templates: " + String.join(", ", templates.keySet());
            }
            return replay(args[0].toLowerCase(Locale.ROOT), false);
        }
        if (args.length == 2 && "record".equalsIgnoreCase(args[0]) && args[1].matches("[A-Za-z0-9_-]{1,32}")) {
            stop();
            world = mc.world;
            origin = mc.player.getPosition();
            recordName = args[1].toLowerCase(Locale.ROOT);
            return "Recording " + args[1] + ". Use -builder stop to save.";
        }
        if (args.length == 2 && "loop".equalsIgnoreCase(args[0])) {
            return replay(args[1].toLowerCase(Locale.ROOT), true);
        }
        return "Usage: -builder record <name> | stop | list | [loop] <name>";
    }

    private String replay(String name, boolean repeat) {
        List<BlockPos> template = templates.get(name);
        if (template == null || template.isEmpty()) {
            return "Unknown builder template: " + name;
        }
        queue(template, repeat);
        return "Building " + name + ".";
    }

    String nomad(String[] args) {
        if (args.length == 2 && ("delay".equals(args[0]) || "setdelay".equals(args[0]))) {
            try {
                delay = Math.min(1200, Math.max(1, Integer.parseInt(args[1])));
            } catch (NumberFormatException ignored) {
                return "Expected a tick count.";
            }
            return "Nomad base delay: " + delay;
        }
        if (args.length != 0) {
            return "Usage: -nomadbase [delay <ticks>]";
        }
        Set<BlockPos> shape = new LinkedHashSet<>();
        EnumFacing entry = mc.player.getHorizontalFacing();
        for (int level = -1; level <= 2; level++) {
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                BlockPos middle = new BlockPos(0, level, 0).offset(side, 2);
                EnumFacing cross = side.rotateY();
                shape.add(middle.offset(cross));
                shape.add(middle.offset(cross.getOpposite()));
                if (side != entry || level == -1 || level == 2) {
                    shape.add(middle);
                }
            }
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x != 0 || z != 0) {
                    shape.add(new BlockPos(x, -1, z));
                }
                shape.add(new BlockPos(x, 3, z));
            }
        }
        queue(new ArrayList<>(shape), false);
        return "Building a nomad base.";
    }

    private void queue(List<BlockPos> pattern, boolean repeat) {
        stop();
        queued = pattern;
        world = mc.world;
        origin = mc.player.getPosition();
        loop = repeat;
    }

    private void stop() {
        recording.clear();
        recordName = null;
        queued = null;
        index = 0;
        loop = false;
        next = 0;
    }

    @SubscribeEvent
    public void record(PlayerInteractEvent.RightClickBlock event) {
        if (recordName != null && world == mc.world && event.getEntityPlayer() == mc.player
                && event.getItemStack().getItem() instanceof ItemBlock && recording.size() < 512) {
            recording.add(event.getPos().offset(event.getFace()).subtract(origin));
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (world != mc.world) {
            world = mc.world;
            stop();
            return;
        }
        if (queued == null || mc.player == null || mc.currentScreen != null || mc.player.ticksExisted < next) {
            return;
        }
        if (index >= queued.size()) {
            if (!loop) {
                queued = null;
                return;
            }
            origin = mc.player.getPosition();
            index = 0;
        }
        combat.placeSelected(origin.add(queued.get(index++)));
        next = mc.player.ticksExisted + delay;
    }

    @SubscribeEvent
    public void preview(RenderWorldLastEvent event) {
        if (recordName == null || world != mc.world) {
            return;
        }
        RenderManager camera = mc.getRenderManager();
        GlStateManager.disableTexture2D();
        for (BlockPos offset : recording) {
            AxisAlignedBB box = new AxisAlignedBB(origin.add(offset))
                    .offset(-camera.viewerPosX, -camera.viewerPosY, -camera.viewerPosZ);
            RenderGlobal.drawSelectionBoundingBox(box, 0, 1, 0, 1);
        }
        GlStateManager.enableTexture2D();
    }
}
