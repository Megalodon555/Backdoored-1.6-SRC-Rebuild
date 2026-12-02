package com.backdoored.client;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.logging.log4j.Logger;

public final class GameplayModules {
    private static final Block[] ICE = {Blocks.ICE, Blocks.PACKED_ICE, Blocks.FROSTED_ICE};
    private static final EnumPlayerModelParts[] SKIN = {EnumPlayerModelParts.LEFT_SLEEVE, EnumPlayerModelParts.JACKET,
            EnumPlayerModelParts.HAT, EnumPlayerModelParts.LEFT_PANTS_LEG, EnumPlayerModelParts.RIGHT_PANTS_LEG,
            EnumPlayerModelParts.RIGHT_SLEEVE};
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final Logger logger;
    private final Path chunkLog;
    private final Field rightClickDelay;
    private final Field breakDelay;
    private final BroadcastListener broadcasts = new BroadcastListener();
    private final Set<ChunkPos> logged = new HashSet<>();
    private final Map<ResourceLocation, Long> soundTimes = new HashMap<>();
    private final float[] iceBaseline = new float[ICE.length];
    private WorldClient world;
    private boolean iceActive;
    private Set<EnumPlayerModelParts> previousModelParts;
    private int skinStep = -1;

    GameplayModules(ClientSettings settings, Logger logger, File gameDirectory) {
        this.settings = settings;
        this.logger = logger;
        chunkLog = gameDirectory.toPath().resolve("Backdoored/ChunkLogs.txt");
        rightClickDelay = field(Minecraft.class, "rightClickDelayTimer", "field_71467_ac");
        breakDelay = field(PlayerControllerMP.class, "blockHitDelay", "field_78781_i");
    }

    private Field field(Class<?> owner, String name, String srg) {
        try {
            return ReflectionHelper.findField(owner, name, srg);
        } catch (RuntimeException error) {
            logger.warn("Could not resolve client field {}", name, error);
            return null;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (world != mc.world) {
            if (world != null) {
                world.removeEventListener(broadcasts);
            }
            world = mc.world;
            logged.clear();
            if (world != null) {
                world.addEventListener(broadcasts);
            }
        }
        soundTimes.entrySet().removeIf(entry -> System.nanoTime() - entry.getValue() > 500_000_000L);
        updateIce(world != null && settings.enabled(Module.FAST_ICE));
        if (world == null || mc.player == null) {
            updateSkin(null);
            return;
        }
        EntityPlayerSP player = mc.player;
        updateSkin(settings.enabled(Module.SKIN_DERP) ? player : null);
        if (mc.isGamePaused()) {
            return;
        }
        if (settings.enabled(Module.NO_SLOW) && player.isInWater()) {
            double speed = settings.decimal(Option.NOSLOW_WATER);
            if (player.movementInput.moveForward != 0 || player.movementInput.moveStrafe != 0) {
                float yaw = player.rotationYaw * (float) Math.PI / 180;
                player.motionX += (Math.cos(yaw) * player.movementInput.moveStrafe - Math.sin(yaw) * player.movementInput.moveForward)
                        * speed * 0.02;
                player.motionZ += (Math.sin(yaw) * player.movementInput.moveStrafe + Math.cos(yaw) * player.movementInput.moveForward)
                        * speed * 0.02;
            }
        }
        if (settings.enabled(Module.PULL_DOWN) && !player.isElytraFlying() && !player.capabilities.isFlying
                && !player.onGround && player.motionY < 0 && !player.isInWater() && !player.isOnLadder()
                && world.isAirBlock(player.getPosition().down()) && world.isAirBlock(player.getPosition().down(2))) {
            player.motionY = -settings.decimal(Option.PULL_SPEED);
        }
        if (settings.enabled(Module.FAST_PLACE) && fastPlace(player.getHeldItemMainhand().getItem())) {
            resetDelay(rightClickDelay, mc);
        }
        if (settings.enabled(Module.NO_BREAK_DELAY) && mc.playerController != null) {
            resetDelay(breakDelay, mc.playerController);
        }
        if (settings.enabled(Module.LIQUID_INTERACT) && player.getHeldItemMainhand().getItem() == Items.BUCKET
                && mc.pointedEntity == null) {
            Vec3d eye = player.getPositionEyes(1);
            net.minecraft.util.math.RayTraceResult hit = world.rayTraceBlocks(eye,
                    eye.add(player.getLookVec().scale(mc.playerController.getBlockReachDistance())), true);
            if (hit != null && world.getBlockState(hit.getBlockPos()).getMaterial().isLiquid()) {
                mc.objectMouseOver = hit;
            }
        }
        if (settings.enabled(Module.CHUNK_LOGGER) && player.ticksExisted % 40 == 0) {
            logChests();
        }
    }

    private void updateIce(boolean active) {
        if (active && !iceActive) {
            for (int i = 0; i < ICE.length; i++) {
                iceBaseline[i] = ICE[i].slipperiness;
            }
        }
        if (active || iceActive) {
            for (int i = 0; i < ICE.length; i++) {
                ICE[i].setDefaultSlipperiness(active ? 1 - (float) settings.decimal(Option.ICE_SPEED) : iceBaseline[i]);
            }
        }
        iceActive = active;
    }

    private void updateSkin(EntityPlayerSP player) {
        if (player == null) {
            if (previousModelParts != null) {
                for (EnumPlayerModelParts part : SKIN) {
                    if (mc.gameSettings.getModelParts().contains(part) != previousModelParts.contains(part)) {
                        mc.gameSettings.setModelPartEnabled(part, previousModelParts.contains(part));
                    }
                }
                previousModelParts = null;
                skinStep = -1;
            }
            return;
        }
        if (previousModelParts == null) {
            previousModelParts = EnumSet.noneOf(EnumPlayerModelParts.class);
            previousModelParts.addAll(mc.gameSettings.getModelParts());
        }
        int step = (int) (player.ticksExisted / settings.decimal(Option.SKIN_SPEED)) % (SKIN.length * 2);
        if (step != skinStep) {
            skinStep = step;
            EnumPlayerModelParts part = SKIN[step % SKIN.length];
            boolean state = step >= SKIN.length;
            if (mc.gameSettings.getModelParts().contains(part) != state) {
                mc.gameSettings.setModelPartEnabled(part, state);
            }
        }
    }

    private boolean fastPlace(Item item) {
        String selection = settings.value(Option.FAST_WHITELIST);
        return "All".equals(selection) || item == Items.EXPERIENCE_BOTTLE && selection.contains("Exp")
                || item == Items.END_CRYSTAL && selection.contains("Crystal");
    }

    private void resetDelay(Field field, Object target) {
        if (field != null) {
            try {
                field.setInt(target, 0);
            } catch (IllegalAccessException error) {
                throw new IllegalStateException(error);
            }
        }
    }

    private void logChests() {
        Map<ChunkPos, Integer> counts = new HashMap<>();
        for (TileEntity tile : world.loadedTileEntityList) {
            if (tile instanceof TileEntityChest) {
                counts.merge(new ChunkPos(tile.getPos()), 1, Integer::sum);
            }
        }
        for (Map.Entry<ChunkPos, Integer> entry : counts.entrySet()) {
            ChunkPos pos = entry.getKey();
            if (logged.contains(pos)) {
                continue;
            }
            try {
                Files.createDirectories(chunkLog.getParent());
                Files.write(chunkLog, Collections.singletonList(mc.player.dimension + " " + pos.x + " " + pos.z
                        + " chests=" + entry.getValue()), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                logged.add(pos);
            } catch (IOException error) {
                logger.warn("Could not write {}", chunkLog, error);
                return;
            }
        }
    }

    @SubscribeEvent
    public void sounds(PlaySoundEvent event) {
        ISound sound = event.getResultSound();
        if (sound == null || !settings.enabled(Module.ANTI_LAG) || !settings.flag(Option.ANTI_SOUND)
                || sound.getCategory() == SoundCategory.MUSIC || sound.getCategory() == SoundCategory.RECORDS) {
            return;
        }
        long now = System.nanoTime();
        Long previous = soundTimes.putIfAbsent(sound.getSoundLocation(), now);
        if (previous != null && now - previous < 500_000_000L) {
            event.setResultSound(null);
        } else {
            soundTimes.put(sound.getSoundLocation(), now);
        }
    }

    @SubscribeEvent
    public void mountSound(PlaySoundAtEntityEvent event) {
        if (!settings.enabled(Module.INVIS_DETECT) || event.getEntity() == null || !event.getEntity().world.isRemote) {
            return;
        }
        SoundEvent sound = event.getSound();
        if (sound == SoundEvents.ENTITY_PIG_STEP || sound == SoundEvents.ENTITY_HORSE_STEP
                || sound == SoundEvents.ENTITY_HORSE_STEP_WOOD || sound == SoundEvents.ENTITY_LLAMA_STEP) {
            message("Invis Player at: ", event.getEntity().getPosition());
        }
    }

    @SubscribeEvent
    public void creativePreview(GuiOpenEvent event) {
        if (settings.enabled(Module.FAKE_CREATIVE) && event.getGui() instanceof GuiInventory
                && mc.player != null && !mc.player.isCreative()) {
            event.setGui(new CreativePreview());
        }
    }

    private void message(String label, BlockPos pos) {
        if (mc.player != null) {
            mc.player.sendMessage(new TextComponentString(label + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()));
        }
    }

    private final class BroadcastListener implements IWorldEventListener {
        @Override public void notifyBlockUpdate(World w, BlockPos p, IBlockState a, IBlockState b, int flags) {}
        @Override public void notifyLightSet(BlockPos pos) {}
        @Override public void markBlockRangeForRenderUpdate(int x, int y, int z, int x2, int y2, int z2) {}
        @Override public void playSoundToAllNearExcept(EntityPlayer p, SoundEvent s, SoundCategory c,
                double x, double y, double z, float volume, float pitch) {}
        @Override public void playRecord(SoundEvent sound, BlockPos pos) {}
        @Override public void spawnParticle(int type, boolean far, double x, double y, double z,
                double vx, double vy, double vz, int... parameters) {}
        @Override public void spawnParticle(int type, boolean far, boolean ignore, double x, double y, double z,
                double vx, double vy, double vz, int... parameters) {}
        @Override public void onEntityAdded(Entity entity) {}
        @Override public void onEntityRemoved(Entity entity) {}
        @Override public void playEvent(EntityPlayer p, int type, BlockPos pos, int data) {}
        @Override public void sendBlockBreakProgress(int id, BlockPos pos, int progress) {}

        @Override
        public void broadcastSound(int type, BlockPos pos, int data) {
            if (!settings.enabled(Module.SOUND_COORD_LOGGER)) {
                return;
            }
            switch (type) {
                case 1023: message("Wither Spawned ", pos); break;
                case 1028: message("Ender Dragon Defeated ", pos); break;
                case 1038: message("End Portal Activated ", pos); break;
                default: break;
            }
        }
    }

    private static final class CreativePreview extends GuiScreen {
        private final NonNullList<ItemStack> items = NonNullList.create();
        private int page;

        @Override
        public void initGui() {
            if (items.isEmpty()) {
                for (Item item : Item.REGISTRY) {
                    item.getSubItems(net.minecraft.creativetab.CreativeTabs.SEARCH, items);
                }
            }
            int y = height / 2 + 47;
            addButton(new GuiButton(0, width / 2 - 60, y, 56, 20, "<"));
            addButton(new GuiButton(1, width / 2 + 4, y, 56, 20, ">"));
        }

        @Override
        protected void actionPerformed(GuiButton button) {
            page = MathHelper.clamp(page + (button.id == 0 ? -1 : 1), 0, Math.max(0, (items.size() - 1) / 45));
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawDefaultBackground();
            drawCenteredString(fontRenderer, "Creative inventory (preview)", width / 2, height / 2 - 62, 0xFFFFFF);
            RenderHelper.enableGUIStandardItemLighting();
            ItemStack hovered = ItemStack.EMPTY;
            for (int i = 0; i < 45 && page * 45 + i < items.size(); i++) {
                ItemStack stack = items.get(page * 45 + i);
                int x = width / 2 - 90 + i % 9 * 20;
                int y = height / 2 - 49 + i / 9 * 18;
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
                if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                    hovered = stack;
                }
            }
            RenderHelper.disableStandardItemLighting();
            super.drawScreen(mouseX, mouseY, partialTicks);
            if (!hovered.isEmpty()) {
                renderToolTip(hovered, mouseX, mouseY);
            }
        }
    }
}
