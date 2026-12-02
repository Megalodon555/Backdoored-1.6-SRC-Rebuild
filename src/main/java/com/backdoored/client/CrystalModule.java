package com.backdoored.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.util.CombatRules;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class CrystalModule {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private final Friends friends;
    private long nextBreak;

    CrystalModule(ClientSettings settings, Friends friends) {
        this.settings = settings;
        this.friends = friends;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        EntityPlayerSP player = mc.player;
        if (event.phase != TickEvent.Phase.END || !settings.enabled(Module.AUTO_CRYSTAL) || player == null
                || !player.isEntityAlive() || player.isSpectator() || mc.world == null || mc.currentScreen != null) {
            return;
        }
        if (settings.flag(Option.CRYSTAL_APPLE) && player.getActiveItemStack().getItem() == Items.GOLDEN_APPLE
                || settings.flag(Option.CRYSTAL_MINING) && mc.playerController.getIsHittingBlock()) {
            return;
        }
        if (settings.flag(Option.CRYSTAL_BREAK)) {
            breakCrystal(player);
        }
        int count = settings.integer(Option.CRYSTAL_PER_TICK);
        if (settings.flag(Option.CRYSTAL_PLACE) && count > 0) {
            placeCrystals(player, count);
        }
    }

    private void breakCrystal(EntityPlayerSP player) {
        if (System.nanoTime() < nextBreak) {
            return;
        }
        double closest = settings.decimal(Option.CRYSTAL_BREAK_RANGE);
        Entity best = null;
        for (Entity target : mc.world.loadedEntityList) {
            if (target instanceof EntityEnderCrystal && !target.isDead) {
                double distance = player.getDistance(target);
                if (distance <= closest && (player.canEntityBeSeen(target) || distance <= settings.decimal(Option.CRYSTAL_RAYTRACE))) {
                    closest = distance;
                    best = target;
                }
            }
        }
        if (best != null) {
            mc.playerController.attackEntity(player, best);
            player.swingArm(EnumHand.MAIN_HAND);
            nextBreak = System.nanoTime() + 250_000_000L;
        }
    }

    private void placeCrystals(EntityPlayerSP player, int count) {
        EnumHand hand = player.getHeldItemOffhand().getItem() == Items.END_CRYSTAL ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND;
        if (player.getHeldItem(hand).getItem() != Items.END_CRYSTAL) {
            if (settings.flag(Option.CRYSTAL_SWITCH)) {
                for (int slot = 0; slot < 9; slot++) {
                    if (player.inventory.getStackInSlot(slot).getItem() == Items.END_CRYSTAL) {
                        player.inventory.currentItem = slot;
                        break;
                    }
                }
            }
            return;
        }
        double reach = Math.min(settings.decimal(Option.CRYSTAL_PLACE_RANGE), mc.playerController.getBlockReachDistance());
        int radius = (int) Math.ceil(reach);
        Vec3d eye = player.getPositionEyes(1);
        BlockPos at = player.getPosition();
        List<EntityPlayer> targets = new ArrayList<>();
        for (EntityPlayer target : mc.world.playerEntities) {
            if (target != player && target.isEntityAlive() && !target.isSpectator() && !friends.contains(target)
                    && player.getDistanceSq(target) <= 22 * 22) {
                targets.add(target);
            }
        }
        if (targets.isEmpty()) {
            return;
        }
        List<Candidate> candidates = new ArrayList<>();
        for (BlockPos pos : BlockPos.getAllInBoxMutable(at.add(-radius, -radius, -radius), at.add(radius, radius, radius))) {
            if (!mc.world.isBlockLoaded(pos)) {
                continue;
            }
            Block block = mc.world.getBlockState(pos).getBlock();
            if ((block != Blocks.BEDROCK && block != Blocks.OBSIDIAN) || !mc.world.isAirBlock(pos.up())
                    || !mc.world.isAirBlock(pos.up(2)) || !mc.world.getEntitiesWithinAABB(Entity.class,
                    new AxisAlignedBB(pos.up()).expand(0, 1, 0)).isEmpty()) {
                continue;
            }
            Vec3d hit = new Vec3d(pos).addVector(0.5, 1.0, 0.5);
            double distance = eye.distanceTo(hit);
            if (distance > reach) {
                continue;
            }
            RayTraceResult ray = mc.world.rayTraceBlocks(eye, hit.addVector(0, -0.01, 0));
            if ((ray == null || !pos.equals(ray.getBlockPos())) && distance > settings.decimal(Option.CRYSTAL_RAYTRACE)) {
                continue;
            }
            double best = 0;
            for (EntityPlayer target : targets) {
                best = Math.max(best, damage(hit, target));
            }
            if (best > 0 && best >= settings.decimal(Option.CRYSTAL_DAMAGE)) {
                candidates.add(new Candidate(pos.toImmutable(), hit, best, damage(hit, player)));
            }
        }
        candidates.sort((left, right) -> left.damage == right.damage ? Double.compare(left.self, right.self)
                : Double.compare(right.damage, left.damage));
        for (Candidate candidate : candidates) {
            if (mc.playerController.processRightClickBlock(player, mc.world, candidate.base, EnumFacing.UP, candidate.hit, hand)
                    == EnumActionResult.SUCCESS) {
                player.swingArm(hand);
                if (--count == 0) {
                    break;
                }
            }
        }
    }

    private double damage(Vec3d origin, EntityPlayer player) {
        double distance = player.getPositionVector().distanceTo(origin) / 12;
        if (distance >= 1) {
            return 0;
        }
        double exposure = (1 - distance) * mc.world.getBlockDensity(origin, player.getEntityBoundingBox());
        int difficulty = mc.world.getDifficulty().ordinal();
        double multiplier = difficulty == 0 ? 0 : difficulty * 0.5;
        float raw = (float) ((int) ((exposure * exposure + exposure) * 42 + 1) * multiplier);
        return CombatRules.getDamageAfterAbsorb(raw, player.getTotalArmorValue(),
                (float) player.getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).getAttributeValue()) / 10.0;
    }

    private static final class Candidate {
        final BlockPos base;
        final Vec3d hit;
        final double damage;
        final double self;

        Candidate(BlockPos base, Vec3d hit, double damage, double self) {
            this.base = base;
            this.hit = hit;
            this.damage = damage;
            this.self = self;
        }
    }
}
