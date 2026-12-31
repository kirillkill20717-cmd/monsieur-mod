package com.monsieur.entity;

import com.monsieur.MonsieurMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MonsieurBehavior {
    public static void handleDoorPassage(MonsieurEntity m, ServerLevel level, Player player) {
        BlockPos center = m.blockPosition();
        BlockPos foundDoorLower = null;

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 1, 2))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock) {
                BlockPos lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos.immutable();
                if (foundDoorLower == null || m.distanceToSqr(Vec3.atCenterOf(lower)) < m.distanceToSqr(Vec3.atCenterOf(foundDoorLower))) {
                    foundDoorLower = lower;
                }
            }
        }

        if (foundDoorLower == null) return;

        Vec3 doorCenter = Vec3.atBottomCenterOf(foundDoorLower);
        Vec3 toDoor = new Vec3(doorCenter.x - m.getX(), 0, doorCenter.z - m.getZ());
        if (toDoor.lengthSqr() < 0.01) return;

        Vec3 dir = toDoor.normalize();
        Vec3 toPlayer = new Vec3(player.getX() - m.getX(), 0, player.getZ() - m.getZ()).normalize();
        if (dir.dot(toPlayer) < 0.35) return;

        Vec3 dest = doorCenter.add(dir.scale(1.35));
        BlockPos destPos = BlockPos.containing(dest.x, foundDoorLower.getY(), dest.z);

        if (!level.getBlockState(destPos).getCollisionShape(level, destPos).isEmpty()) return;

        BlockState doorState = level.getBlockState(foundDoorLower);
        if (doorState.hasProperty(DoorBlock.OPEN) && !doorState.getValue(DoorBlock.OPEN)) {
            level.setBlock(foundDoorLower, doorState.setValue(DoorBlock.OPEN, true), 10);
            level.playSound(null, foundDoorLower, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 0.8F, 0.9F);
        }

        level.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1.1, m.getZ(), 10, 0.2, 0.5, 0.2, 0.01);
        m.teleportTo(dest.x, foundDoorLower.getY(), dest.z);
        level.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + 1.1, m.getZ(), 8, 0.2, 0.5, 0.2, 0.01);

        BlockState afterState = level.getBlockState(foundDoorLower);
        if (afterState.getBlock() instanceof DoorBlock && afterState.hasProperty(DoorBlock.OPEN) && afterState.getValue(DoorBlock.OPEN)) {
            level.setBlock(foundDoorLower, afterState.setValue(DoorBlock.OPEN, false), 10);
            level.playSound(null, foundDoorLower, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 0.85F);
        }
        m.getNavigation().stop();
        m.doorCooldown = 40;
    }

    public static void tryInspectNearbyBlock(MonsieurEntity m, ServerLevel level, Player player) {
        BlockPos center = m.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 1, 3))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof ChestBlock || state.is(Blocks.CRAFTING_TABLE) || state.is(BlockTags.FLOWER_POTS)) {
                Vec3 targetCenter = Vec3.atCenterOf(pos);
                BlockHitResult hit = level.clip(new ClipContext(
                        m.getEyePosition(),
                        targetCenter,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        m
                ));
                if (hit.getType() == HitResult.Type.BLOCK && !hit.getBlockPos().equals(pos)) {
                    continue;
                }

                BlockPos standPos = findSafeFloorNextTo(level, pos);
                if (standPos == null) continue;

                m.inspectedBlockPos = pos.immutable();
                m.actionTimer = 90;
                m.getNavigation().moveTo(standPos.getX() + 0.5, standPos.getY(), standPos.getZ() + 0.5, 0.8);
                if (m.getRandom().nextFloat() < 0.5F) {
                    m.sendRemark(player, "§7§o«Любопытные вещи вы храните здесь...»");
                }
                return;
            }
        }
    }

    private static BlockPos findSafeFloorNextTo(ServerLevel level, BlockPos target) {
        BlockPos[] neighbors = new BlockPos[]{
                target.north(), target.south(), target.east(), target.west()
        };
        for (BlockPos n : neighbors) {
            BlockState feet = level.getBlockState(n);
            BlockState below = level.getBlockState(n.below());
            boolean isBed = feet.is(BlockTags.BEDS) || below.is(BlockTags.BEDS);
            if (!isBed && feet.getCollisionShape(level, n).isEmpty() && !below.getCollisionShape(level, n.below()).isEmpty()) {
                return n;
            }
        }
        return null;
    }

    public static void updatePlayerArchetype(MonsieurEntity m, ServerPlayer player, MonsieurMemory memory) {
        int mobKills = player.getStats().getValue(Stats.CUSTOM.get(Stats.MOB_KILLS));
        int playerKills = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAYER_KILLS));
        int deaths = player.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
        int attacks = memory.getPlayerAttackCount();

        int newArch = MonsieurEntity.ARCHETYPE_NORMAL;
        if (attacks >= 2 || playerKills >= 1 || mobKills >= 35) {
            newArch = MonsieurEntity.ARCHETYPE_KILLER;
        } else if (deaths >= 2 || (player.getHealth() < player.getMaxHealth() * 0.6F && mobKills < 10)) {
            newArch = MonsieurEntity.ARCHETYPE_FRAGILE;
        }
        m.setArchetype(newArch);
        if (m.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
            m.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.23);
        }
    }

    public static void handleStageMovement(MonsieurEntity m, Player player, double distance, int stage) {
        double minDist, maxDist, speed;
        switch (stage) {
            case 1 -> { minDist = 22.0; maxDist = 35.0; speed = 0.80; }
            case 2 -> { minDist = 15.0; maxDist = 24.0; speed = 0.85; }
            case 3 -> { minDist = 10.0; maxDist = 15.0; speed = 0.85; }
            case 4 -> { minDist = 7.0;  maxDist = 11.0; speed = 0.90; }
            case 5 -> { minDist = 5.0;  maxDist = 8.0;  speed = 0.90; }
            case 6 -> { minDist = 3.0;  maxDist = 5.0;  speed = 0.95; }
            case 7 -> { minDist = 2.5;  maxDist = 4.0;  speed = 0.95; }
            case 8 -> { minDist = 2.0;  maxDist = 3.0;  speed = 1.00; }
            case 9 -> { minDist = 1.8;  maxDist = 4.5;  speed = 1.00; }
            default -> { minDist = 2.0; maxDist = 3.5;  speed = 1.05; }
        }
        if (distance > maxDist) {
            m.getNavigation().moveTo(player, speed);
        } else if (distance < minDist) {
            Vec3 away = m.position().subtract(player.position()).normalize();
            m.getNavigation().moveTo(m.getX() + away.x * 4.0, m.getY(), m.getZ() + away.z * 4.0, speed);
        } else {
            m.getNavigation().stop();
        }
    }

    public static void handleNoiseReaction(MonsieurEntity m, ServerLevel level, Player player, int stage) {
        boolean noisy = player.isSprinting() || (!player.onGround() && player.getDeltaMovement().y > 0.1) || player.swinging;
        if (noisy) {
            int nextAnnoy = m.getAnnoyance() + 1;
            m.setAnnoyance(nextAnnoy);
            if (nextAnnoy % 4 == 0) {
                level.playSound(null, m.blockPosition(), SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 0.35F, 0.55F);
                m.sendRemark(player, "§7§o«Слишком много суеты... Тише.»");
            }
            if (nextAnnoy >= 12) {
                if (stage <= 3) {
                    m.vanishInBlackSmoke(level);
                } else if (stage >= 8) {
                    m.setMood(m.getRandom().nextBoolean() ? MonsieurEntity.MOOD_OFFENDED : MonsieurEntity.MOOD_IGNORING);
                    m.setAnnoyance(0);
                    m.sendRemark(player, "§8§o«Вы утомляете меня.»");
                }
            }
        } else if (player.isShiftKeyDown() && m.getAnnoyance() > 0) {
            m.setAnnoyance(m.getAnnoyance() - 1);
        }
    }

    public static void handleSpecialTeleports(MonsieurEntity m, ServerLevel level, Player player, double distance, int stage) {
        // Если игрок ушёл далеко в путешествие (> 32 блоков) или возродился после смерти — Мсье догоняет его телепортом
        if (stage >= 3 && distance > 32.0 && m.tickCount % 100 == 0) {
            double angle = player.getYRot() * (Math.PI / 180.0) + Math.PI + (m.getRandom().nextDouble() - 0.5);
            double offsetDist = 14.0 + m.getRandom().nextDouble() * 5.0;
            double tx = player.getX() - Math.sin(angle) * offsetDist;
            double tz = player.getZ() + Math.cos(angle) * offsetDist;

            level.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1.0, m.getZ(), 16, 0.3, 0.6, 0.3, 0.02);
            m.teleportTo(tx, player.getY(), tz);
            level.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + 1.0, m.getZ(), 16, 0.3, 0.6, 0.3, 0.02);
            m.getNavigation().stop();
            m.sendRemark(player, "§7§o«Вы думали, расстояние способно нас разлучить?»");
            return;
        }

        if (stage >= 7 && m.getArchetype() == MonsieurEntity.ARCHETYPE_FRAGILE && m.getTarget() != null && m.distanceTo(m.getTarget()) > 9.0 && m.tickCount % 40 == 0) {
            LivingEntity target = m.getTarget();
            Vec3 behind = target.position().subtract(target.getLookAngle().scale(1.6));
            m.teleportTo(behind.x, target.getY(), behind.z);
            level.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1.0, m.getZ(), 18, 0.3, 0.6, 0.3, 0.05);
        }
        if (stage == 9 && distance > 12.0 && m.tickCount % 80 == 0 && m.getRandom().nextFloat() < 0.45F) {
            Vec3 behind = player.position().subtract(player.getLookAngle().scale(2.2));
            m.teleportTo(behind.x, player.getY(), behind.z);
            level.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + 1.0, m.getZ(), 12, 0.25, 0.5, 0.25, 0.02);
            m.sendRemark(player, "§5§o«Куда же вы? Мы ещё не закончили.»");
        }
    }
}
