package com.backdoored.client;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.audio.ISound;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.passive.AbstractChestHorse;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.ContainerHorseInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class CombatModules {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final Friends friends;
    private final SignEditor signEditor;
    private final Set<BlockPos> ownHoppers = new HashSet<>();
    private WorldClient world;
    private EntityPlayer lastAttack;
    private int attackTick;
    private int auraTicks;
    private long nextTrap;
    private BlockPos surroundAnchor;
    private final Deque<Placement> wither = new ArrayDeque<>();
    private boolean droppingMount;

    CombatModules(ClientSettings settings, Friends friends, SignEditor signEditor) {
        this.settings = settings;
        this.friends = friends;
        this.signEditor = signEditor;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (world != mc.world) {
            world = mc.world;
            ownHoppers.clear();
            lastAttack = null;
            auraTicks = 0;
            nextTrap = 0;
            surroundAnchor = null;
            wither.clear();
            droppingMount = false;
        }
        EntityPlayerSP player = mc.player;
        if (world == null || player == null || !player.isEntityAlive() || player.isSpectator() || mc.isGamePaused()) {
            return;
        }
        if (settings.enabled(Module.KILL_AURA)) {
            killAura(player);
        } else {
            auraTicks = 0;
        }
        if (settings.enabled(Module.BOAT_AURA) && player.ticksExisted % 4 == 0) {
            attackVehicles(player);
        }
        if (settings.enabled(Module.HOPPER_AURA) && mc.currentScreen == null) {
            mineHopper(player);
        }
        updateSurroundAnchor(player);
        if (mc.currentScreen == null) {
            if (settings.enabled(Module.SCAFFOLD)) {
                scaffold(player);
            }
            if (player.ticksExisted % 3 == 0) {
                placeForCombat(player);
                if (!wither.isEmpty()) {
                    Placement item = wither.removeFirst();
                    if (!place(player, item.pos, item.block, item.slot)) {
                        wither.clear();
                        player.sendMessage(new TextComponentString("Auto Wither stopped: the next block could not be placed."));
                    }
                }
            }
        }
        if (droppingMount && player.ticksExisted % 2 == 0) {
            dropNextStack(player);
        }
        if (lastAttack != null && (!settings.enabled(Module.AUTO_EZ) || player.ticksExisted - attackTick > 60)) {
            lastAttack = null;
        } else if (lastAttack != null && lastAttack.getHealth() <= 0) {
            String text = settings.value(Option.EZ_TEXT).trim();
            lastAttack = null;
            if (!text.isEmpty() && !text.startsWith("/") && !text.startsWith("!")) {
                player.sendChatMessage(text);
            }
        }
    }

    private void killAura(EntityPlayerSP player) {
        if (auraTicks < settings.integer(Option.KILL_DELAY)) {
            auraTicks++;
            return;
        }
        auraTicks = 0;
        if (settings.flag(Option.KILL_32K)
                && EnchantmentHelper.getEnchantmentLevel(Enchantments.SHARPNESS, player.getHeldItemMainhand()) < 16) {
            return;
        }
        double range = settings.decimal(Option.KILL_RANGE);
        boolean playersOnly = settings.flag(Option.KILL_PLAYERS);
        for (Entity target : new ArrayList<>(world.loadedEntityList)) {
            if (!(target instanceof EntityLivingBase) || target == player || !target.isEntityAlive()
                    || player.getDistanceSq(target) > range * range
                    || (target instanceof EntityPlayer
                    ? ((EntityPlayer) target).isSpectator() || friends.contains((EntityPlayer) target) : playersOnly)) {
                continue;
            }
            mc.playerController.attackEntity(player, target);
            player.swingArm(EnumHand.MAIN_HAND);
        }
    }

    private void attackVehicles(EntityPlayerSP player) {
        double range = settings.decimal(Option.BOAT_RANGE);
        boolean boats = settings.flag(Option.BOAT_BOATS);
        boolean carts = settings.flag(Option.BOAT_CARTS);
        for (Entity target : new ArrayList<>(world.loadedEntityList)) {
            if (((target instanceof EntityBoat && boats) || (target instanceof EntityMinecart && carts))
                    && target.isEntityAlive() && target != player.getRidingEntity() && player.getDistanceSq(target) <= range * range) {
                mc.playerController.attackEntity(player, target);
            }
        }
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent event) {
        if (event.getEntityPlayer() == mc.player && event.getTarget() instanceof EntityPlayer
                && settings.enabled(Module.AUTO_EZ)) {
            lastAttack = (EntityPlayer) event.getTarget();
            attackTick = mc.player.ticksExisted;
        }
    }

    @SubscribeEvent
    public void rememberHopper(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntityPlayer() == mc.player && event.getWorld().isRemote
                && event.getItemStack().getItem() == Item.getItemFromBlock(Blocks.HOPPER)) {
            ownHoppers.add(event.getPos().offset(event.getFace()).toImmutable());
        }
    }

    private void mineHopper(EntityPlayerSP player) {
        double range = Math.min(settings.decimal(Option.HOPPER_DISTANCE), mc.playerController.getBlockReachDistance());
        for (TileEntity tile : world.loadedTileEntityList) {
            BlockPos pos = tile.getPos();
            if (!(tile instanceof TileEntityHopper) || player.getDistanceSqToCenter(pos) > range * range
                    || !settings.flag(Option.HOPPER_OWN) && ownHoppers.contains(pos)) {
                continue;
            }
            Vec3d eye = player.getPositionEyes(1);
            Vec3d center = new Vec3d(pos).addVector(0.5, 0.5, 0.5);
            RayTraceResult ray = world.rayTraceBlocks(eye, center);
            if (ray == null || !pos.equals(ray.getBlockPos())) {
                continue;
            }
            for (int i = 0; i < 9; i++) {
                if (player.inventory.getStackInSlot(i).getItem() instanceof ItemPickaxe) {
                    player.inventory.currentItem = i;
                    break;
                }
            }
            if (settings.flag(Option.HOPPER_LOCK)) {
                Vec3d aim = center.subtract(eye);
                player.rotationYaw = (float) Math.toDegrees(Math.atan2(aim.z, aim.x)) - 90;
                player.rotationPitch = (float) -Math.toDegrees(Math.atan2(aim.y, Math.hypot(aim.x, aim.z)));
            }
            if (mc.playerController.onPlayerDamageBlock(pos, ray.sideHit)) {
                player.swingArm(EnumHand.MAIN_HAND);
            }
            return;
        }
    }

    private void updateSurroundAnchor(EntityPlayerSP player) {
        if (!settings.enabled(Module.SURROUND)) {
            surroundAnchor = null;
            return;
        }
        BlockPos feet = new BlockPos(player.posX, player.getEntityBoundingBox().minY, player.posZ);
        if (surroundAnchor == null) {
            if (player.onGround) {
                surroundAnchor = feet;
            }
        } else if (feet.getX() != surroundAnchor.getX() || feet.getZ() != surroundAnchor.getZ()
                || player.onGround && feet.getY() != surroundAnchor.getY()) {
            surroundAnchor = null;
            settings.toggle(Module.SURROUND);
        }
    }

    private void placeForCombat(EntityPlayerSP player) {
        if (surroundAnchor != null && player.onGround) {
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                BlockPos support = surroundAnchor.offset(side).down();
                if (place(player, support, Blocks.OBSIDIAN)) {
                    return;
                }
            }
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                if (place(player, surroundAnchor.offset(side), Blocks.OBSIDIAN)) {
                    return;
                }
            }
        }
        boolean web = settings.enabled(Module.WEB_AURA);
        boolean fill = settings.enabled(Module.HOLE_FILLER);
        long now = System.nanoTime();
        boolean trap = settings.enabled(Module.AUTO_TRAP) && now >= nextTrap;
        if (!web && !fill && !trap) {
            return;
        }
        for (EntityPlayer target : world.playerEntities) {
            if (target == player || !target.isEntityAlive() || friends.contains(target)) {
                continue;
            }
            BlockPos pos = target.getPosition();
            if (web && player.getDistance(target) <= settings.decimal(Option.WEB_RANGE)
                    && (!settings.flag(Option.WEB_HOLE) || Holes.check(world, pos, false, "All"))
                    && place(player, pos, Blocks.WEB)) {
                return;
            }
            if (fill && player.getDistanceSq(target) <= 144 && fillNear(player, pos)) {
                return;
            }
            if (trap && player.getDistance(target) <= settings.decimal(Option.TRAP_RANGE)) {
                for (int level = 0; level <= 1; level++) {
                    for (EnumFacing side : EnumFacing.HORIZONTALS) {
                        if (place(player, pos.up(level).offset(side), Blocks.OBSIDIAN)) {
                            nextTrap = now + settings.integer(Option.TRAP_DELAY) * 1_000_000L;
                            return;
                        }
                    }
                }
            }
        }
    }

    private boolean fillNear(EntityPlayerSP player, BlockPos center) {
        int radius = settings.integer(Option.FILL_RADIUS);
        double range = settings.decimal(Option.FILL_RANGE);
        for (BlockPos pos : BlockPos.getAllInBoxMutable(center.add(-radius, -radius, -radius), center.add(radius, radius, radius))) {
            if (player.getDistanceSqToCenter(pos) <= range * range && Holes.check(world, pos, true, "All")
                    && place(player, pos.toImmutable(), Blocks.OBSIDIAN)) {
                return true;
            }
        }
        return false;
    }

    private boolean place(EntityPlayerSP player, BlockPos pos, Block block) {
        return place(player, pos, block, findHotbar(player, Item.getItemFromBlock(block), -1));
    }

    private boolean place(EntityPlayerSP player, BlockPos pos, Block block, int slot) {
        if (slot < 0 || !world.isBlockLoaded(pos) || !world.getWorldBorder().contains(pos)) {
            return false;
        }
        ItemStack stack = player.inventory.getStackInSlot(slot);
        IBlockState before = world.getBlockState(pos);
        if (stack.isEmpty() || !before.getBlock().isReplaceable(world, pos) || !block.canPlaceBlockAt(world, pos)) {
            return false;
        }
        boolean ordinaryBlock = stack.getItem() instanceof ItemBlock;
        if (ordinaryBlock && ((ItemBlock) stack.getItem()).getBlock() != block) {
            return false;
        }
        Vec3d eye = player.getPositionEyes(1);
        double reach = mc.playerController.getBlockReachDistance();
        for (EnumFacing side : EnumFacing.values()) {
            BlockPos support = pos.offset(side);
            EnumFacing face = side.getOpposite();
            if (!world.isBlockLoaded(support) || !world.getWorldBorder().contains(support)) {
                continue;
            }
            IBlockState supportState = world.getBlockState(support);
            if (!supportState.getMaterial().blocksMovement() || supportState.getBlock().isReplaceable(world, support)
                    || ordinaryBlock && !world.mayPlace(block, pos, false, face, player)) {
                continue;
            }
            Vec3d hit = new Vec3d(support).add(new Vec3d(face.getDirectionVec()).scale(0.5)).addVector(0.5, 0.5, 0.5);
            if (eye.squareDistanceTo(hit) > reach * reach) {
                continue;
            }
            int previous = player.inventory.currentItem;
            player.inventory.currentItem = slot;
            try {
                if (mc.playerController.processRightClickBlock(player, world, support, face, hit, EnumHand.MAIN_HAND)
                        == EnumActionResult.SUCCESS) {
                    IBlockState after = world.getBlockState(pos);
                    if (after == before || ordinaryBlock && after.getBlock() != block) {
                        return false;
                    }
                    player.swingArm(EnumHand.MAIN_HAND);
                    return true;
                }
            } finally {
                player.inventory.currentItem = previous;
            }
        }
        return false;
    }

    private void scaffold(EntityPlayerSP player) {
        int radius = settings.integer(Option.SCAFFOLD_RADIUS);
        boolean down = settings.flag(Option.SCAFFOLD_DOWN) && mc.gameSettings.keyBindSprint.isKeyDown();
        double feetY = player.getEntityBoundingBox().minY;
        BlockPos at = new BlockPos(player.posX, feetY - (down ? 2 : 1), player.posZ);
        if (!down) {
            BlockPos feet = at.up();
            AxisAlignedBB surface = world.getBlockState(feet).getCollisionBoundingBox(world, feet);
            if (surface != Block.NULL_AABB && feet.getY() + surface.maxY >= feetY - 1.0E-6) {
                return;
            }
        }
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (!(stack.getItem() instanceof ItemBlock)) {
                continue;
            }
            Block block = ((ItemBlock) stack.getItem()).getBlock();
            if (!block.getDefaultState().isFullBlock()) {
                continue;
            }
            if (place(player, at, block, slot)) {
                return;
            }
            for (BlockPos candidate : BlockPos.getAllInBoxMutable(at.add(-radius, 0, -radius), at.add(radius, 0, radius))) {
                if (!at.equals(candidate) && place(player, candidate.toImmutable(), block, slot)) {
                    return;
                }
            }
            return;
        }
    }

    @SubscribeEvent
    public void tower(LivingEvent.LivingJumpEvent event) {
        if (event.getEntityLiving() == mc.player && mc.player != null && settings.enabled(Module.SCAFFOLD)
                && settings.flag(Option.SCAFFOLD_TOWER) && mc.currentScreen == null) {
            mc.player.motionY += 0.1;
        }
    }

    void startSign() {
        EntityPlayerSP player = mc.player;
        BlockPos at = target();
        if (world == null || player == null || at == null) {
            return;
        }
        int slot = findHotbar(player, Items.SIGN, -1);
        if (place(player, at, Blocks.STANDING_SIGN, slot)) {
            signEditor.queueSign(at);
        } else {
            player.sendMessage(new TextComponentString("AutoSign needs a sign and a reachable surface."));
        }
    }

    void startWither() {
        EntityPlayerSP player = mc.player;
        BlockPos at = target();
        if (world == null || player == null || at == null) {
            return;
        }
        int sand = findHotbar(player, Item.getItemFromBlock(Blocks.SOUL_SAND), -1);
        int skull = findHotbar(player, Items.SKULL, 1);
        if (sand < 0 || player.inventory.getStackInSlot(sand).getCount() < 4
                || skull < 0 || player.inventory.getStackInSlot(skull).getCount() < 3) {
            player.sendMessage(new TextComponentString("Auto Wither needs 4 soul sand and 3 wither skeleton skulls in the hotbar."));
            return;
        }
        EnumFacing side = player.getHorizontalFacing().rotateY();
        wither.clear();
        wither.add(new Placement(at, Blocks.SOUL_SAND, sand));
        wither.add(new Placement(at.up(), Blocks.SOUL_SAND, sand));
        for (EnumFacing arm : new EnumFacing[]{side, side.getOpposite()}) {
            wither.add(new Placement(at.up().offset(arm), Blocks.SOUL_SAND, sand));
        }
        wither.add(new Placement(at.up(2), Blocks.SKULL, skull));
        for (EnumFacing arm : new EnumFacing[]{side, side.getOpposite()}) {
            wither.add(new Placement(at.up(2).offset(arm), Blocks.SKULL, skull));
        }
    }

    private BlockPos target() {
        RayTraceResult hit = mc.objectMouseOver;
        return hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK ? null : hit.getBlockPos().offset(hit.sideHit);
    }

    private int findHotbar(EntityPlayerSP player, Item wanted, int damage) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem() == wanted && (damage < 0 || stack.getMetadata() == damage)) {
                return i;
            }
        }
        return -1;
    }

    void dropMountItems() {
        if (mc.player != null && mc.player.getRidingEntity() instanceof AbstractChestHorse
                && mc.player.openContainer instanceof ContainerHorseInventory) {
            droppingMount = true;
        }
    }

    private void dropNextStack(EntityPlayerSP player) {
        if (!(player.getRidingEntity() instanceof AbstractChestHorse)
                || !(player.openContainer instanceof ContainerHorseInventory)) {
            droppingMount = false;
            return;
        }
        for (Slot slot : player.openContainer.inventorySlots) {
            if (slot.inventory != player.inventory && slot.getSlotIndex() >= 2 && slot.getHasStack()) {
                mc.playerController.windowClick(player.openContainer.windowId, slot.slotNumber, 1, ClickType.THROW, player);
                return;
            }
        }
        droppingMount = false;
    }

    @SubscribeEvent
    public void clearCrystals(PlaySoundEvent event) {
        ISound sound = event.getSound();
        if (!settings.enabled(Module.CRYSTAL_CLEANUP) || world == null || sound == null
                || !SoundEvents.ENTITY_GENERIC_EXPLODE.getSoundName().equals(sound.getSoundLocation())) {
            return;
        }
        for (Entity target : new ArrayList<>(world.loadedEntityList)) {
            if (target instanceof EntityEnderCrystal
                    && target.getDistanceSq(sound.getXPosF(), sound.getYPosF(), sound.getZPosF()) <= 1) {
                world.removeEntityFromWorld(target.getEntityId());
            }
        }
    }

    private static final class Placement {
        final BlockPos pos;
        final Block block;
        final int slot;

        Placement(BlockPos pos, Block block, int slot) {
            this.pos = pos;
            this.block = block;
            this.slot = slot;
        }
    }

    @SubscribeEvent
    public void inspect(MouseEvent event) {
        if (event.getButton() != 2 || !event.isButtonstate() || !settings.enabled(Module.MIDDLE_CLICK_INV_SEE)
                || mc.currentScreen != null || mc.objectMouseOver == null
                || !(mc.objectMouseOver.entityHit instanceof EntityPlayer)) {
            return;
        }
        event.setCanceled(true);
        mc.displayGuiScreen(inspect((EntityPlayer) mc.objectMouseOver.entityHit));
    }

    GuiScreen inspect(EntityPlayer player) {
        return player == mc.player ? new net.minecraft.client.gui.inventory.GuiInventory(player) : new EquipmentScreen(player);
    }

    boolean placeSelected(BlockPos position) {
        EntityPlayerSP player = mc.player;
        if (player == null || world == null) {
            return false;
        }
        int chosen = player.inventory.currentItem;
        for (int i = 0; i < 9; i++) {
            int slot = (chosen + i) % 9;
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack.getItem() instanceof ItemBlock) {
                Block block = ((ItemBlock) stack.getItem()).getBlock();
                if (block.getDefaultState().isFullBlock()) {
                    return place(player, position, block, slot);
                }
            }
        }
        return false;
    }

    private static final class EquipmentScreen extends GuiScreen {
        private final String name;
        private final List<ItemStack> equipment = new ArrayList<>();

        EquipmentScreen(EntityPlayer target) {
            name = target.getDisplayNameString();
            for (ItemStack armor : target.getArmorInventoryList()) {
                equipment.add(armor.copy());
            }
            equipment.add(target.getHeldItemMainhand().copy());
            equipment.add(target.getHeldItemOffhand().copy());
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawDefaultBackground();
            drawCenteredString(fontRenderer, name, width / 2, height / 2 - 22, 0xFFFFFF);
            int x = (width - equipment.size() * 20) / 2;
            int y = height / 2;
            RenderHelper.enableGUIStandardItemLighting();
            for (ItemStack stack : equipment) {
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
                x += 20;
            }
            RenderHelper.disableStandardItemLighting();
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }
}
