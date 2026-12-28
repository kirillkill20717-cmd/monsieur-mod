package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MonsieurSpawner {
    private static final Map<UUID, Integer> PLAYER_ACTIVITY = new HashMap<>();
    private static final Map<UUID, Integer> LAST_ADVANCEMENT_COUNT = new HashMap<>();
    private static long lastSpawnAttemptDay = -1;
    private static int presenceCooldown = 0;

    public static void register() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!world.isClientSide()) {
                addActivity(player.getUUID(), 2);
            }
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClientSide() && player instanceof ServerPlayer sp) {
                addActivity(player.getUUID(), 1);
                if (world.getBlockState(hitResult.getBlockPos()).getBlock() instanceof BedBlock) {
                    MonsieurMemory mem = MonsieurMemory.get(sp.serverLevel());
                    mem.getOrCreate(sp.getUUID()).homePos = hitResult.getBlockPos();
                    mem.setDirty();
                }
            }
            return InteractionResult.PASS;
        });

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (entity instanceof ServerPlayer player) {
                addActivity(player.getUUID(), 5);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel overworld = server.overworld();
            long gameTime = overworld.getGameTime();
            if (presenceCooldown > 0) presenceCooldown--;

            if (gameTime % 100L != 0L) return;

            List<ServerPlayer> players = server.getPlayerList().getPlayers();
            if (players.isEmpty()) return;

            MonsieurMemory memory = MonsieurMemory.get(overworld);

            for (ServerPlayer player : players) {
                MonsieurMemory.PlayerRecord rec = memory.getOrCreate(player.getUUID());
                BlockPos pos = player.blockPosition();

                if (pos.getY() < 52 && !overworld.canSeeSky(pos)) {
                    rec.caveTicks++;
                    if (rec.caveTicks % 6 == 0) {
                        rec.cavePos = pos;
                    }
                }
                if (!overworld.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(24.0)).isEmpty()) {
                    rec.villageTicks++;
                    if (rec.villageTicks % 6 == 0) {
                        rec.villagePos = pos;
                    }
                }
                if (pos.getY() >= 55 && !overworld.canSeeSky(pos)) {
                    rec.homeTicks++;
                    if (rec.homePos == null && rec.homeTicks >= 12) {
                        rec.homePos = pos;
                    }
                }
                if (overworld.canSeeSky(pos) && player.getDeltaMovement().horizontalDistanceSqr() < 0.005) {
                    rec.favoriteSpot = pos;
                }
                memory.setDirty();

                if (player.isSprinting()) addActivity(player.getUUID(), 2);
                if (!player.onGround() && player.getDeltaMovement().y > 0.1) addActivity(player.getUUID(), 2);

                int unlockedAdvancements = countUnlockedAdvancements(server, player);
                int previousCount = LAST_ADVANCEMENT_COUNT.getOrDefault(player.getUUID(), unlockedAdvancements);
                if (unlockedAdvancements > previousCount) {
                    addActivity(player.getUUID(), (unlockedAdvancements - previousCount) * 45);
                }
                LAST_ADVANCEMENT_COUNT.put(player.getUUID(), unlockedAdvancements);
            }

            ServerPlayer targetPlayer = players.get(0);
            MonsieurMemory.PlayerRecord targetRec = memory.getOrCreate(targetPlayer.getUUID());
            int currentStage = MonsieurEntity.calculateStageFromPoints(targetRec.points);

            MonsieurEntity existing = getExistingMonsieur(overworld, players);
            if (existing != null) {
                if (existing.getPoints() != targetRec.points) {
                    targetRec.points = existing.getPoints();
                    memory.setDirty();
                }
                return;
            }

            if (presenceCooldown <= 0 && overworld.random.nextFloat() < 0.18F) {
                triggerInvisiblePresence(overworld, targetPlayer, targetRec, currentStage);
                presenceCooldown = 1200;
            }

            if (currentStage <= 2 && overworld.isDay()) {
                return;
            }

            long currentDay = overworld.getDayTime() / 24000L;
            if (currentStage <= 3 && currentDay == lastSpawnAttemptDay) {
                return;
            }

            int maxActivity = PLAYER_ACTIVITY.getOrDefault(targetPlayer.getUUID(), 0);
            boolean canSpawn = false;
            if (currentStage >= 4) {
                canSpawn = true;
            } else if (currentDay >= 6) {
                canSpawn = true;
            } else if (currentDay >= 3 && maxActivity >= 120) {
                canSpawn = true;
            } else if (currentDay >= 1 && maxActivity >= 250) {
                canSpawn = true;
            }

            if (canSpawn) {
                lastSpawnAttemptDay = currentDay;
                if (trySpawnNearPlayer(overworld, targetPlayer, targetRec, currentStage)) {
                    PLAYER_ACTIVITY.put(targetPlayer.getUUID(), maxActivity / 3);
                    targetRec.lastSeenDay = currentDay;
                    memory.setDirty();
                }
            }
        });
    }

    private static void triggerInvisiblePresence(ServerLevel level, ServerPlayer player, MonsieurMemory.PlayerRecord rec, int stage) {
        int roll = level.random.nextInt(3);

        if (roll == 0) {
            Vec3 behind = player.position().subtract(player.getLookAngle().normalize().scale(5.5));
            BlockPos stepPos = BlockPos.containing(behind.x, player.getY(), behind.z);
            level.playSound(null, stepPos, SoundEvents.GRASS_STEP, SoundSource.HOSTILE, 0.85F, 0.75F);
        } else if (roll == 1 && stage >= 2) {
            Vec3 inFront = player.getEyePosition().add(player.getLookAngle().normalize().scale(9.0));
            Vec3 right = player.getLookAngle().cross(new Vec3(0, 1, 0)).normalize();
            Vec3 leftEye = inFront.subtract(right.scale(0.22));
            Vec3 rightEye = inFront.add(right.scale(0.22));

            DustParticleOptions whiteEye = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 0.7F);
            DustParticleOptions redEye = new DustParticleOptions(new Vector3f(0.9F, 0.1F, 0.15F), 0.7F);

            level.sendParticles(whiteEye, leftEye.x, leftEye.y, leftEye.z, 3, 0.01, 0.01, 0.01, 0.0);
            level.sendParticles(redEye, rightEye.x, rightEye.y, rightEye.z, 3, 0.01, 0.01, 0.01, 0.0);
        } else if (roll == 2 && stage >= 3 && rec.homePos != null && player.blockPosition().distSqr(rec.homePos) < 400.0) {
            Item flowerToDrop = Items.BLUE_ORCHID;
            if (!rec.rememberedFlowerId.isEmpty()) {
                Item remembered = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(rec.rememberedFlowerId));
                if (remembered != Items.AIR) flowerToDrop = remembered;
            }
            ItemEntity drop = new ItemEntity(level, rec.homePos.getX() + 0.5, rec.homePos.getY() + 1.0, rec.homePos.getZ() + 0.5, new ItemStack(flowerToDrop));
            level.addFreshEntity(drop);
        }
    }

    public static void addActivity(UUID uuid, int amount) {
        PLAYER_ACTIVITY.put(uuid, PLAYER_ACTIVITY.getOrDefault(uuid, 0) + amount);
    }

    public static int getActivity(UUID uuid) {
        return PLAYER_ACTIVITY.getOrDefault(uuid, 0);
    }

    private static int countUnlockedAdvancements(MinecraftServer server, ServerPlayer player) {
        int count = 0;
        for (var holder : server.getAdvancements().getAllAdvancements()) {
            if (holder.value().display().isPresent()) {
                if (player.getAdvancements().getOrStartProgress(holder).isDone()) {
                    count++;
                }
            }
        }
        return count;
    }

    private static MonsieurEntity getExistingMonsieur(ServerLevel level, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            AABB hugeBox = player.getBoundingBox().inflate(256.0);
            List<MonsieurEntity> list = level.getEntitiesOfClass(MonsieurEntity.class, hugeBox);
            if (!list.isEmpty()) {
                return list.get(0);
            }
        }
        return null;
    }

    private static boolean trySpawnNearPlayer(ServerLevel level, ServerPlayer player, MonsieurMemory.PlayerRecord rec, int stage) {
        if (stage >= 7 && rec.homePos != null && player.blockPosition().distSqr(rec.homePos) < 256.0 && level.random.nextFloat() < 0.35F) {
            BlockPos insideHome = rec.homePos.offset(level.random.nextInt(3) - 1, 0, level.random.nextInt(3) - 1);
            if (level.getBlockState(insideHome).isAir() && level.getBlockState(insideHome.above()).isAir()) {
                MonsieurEntity monsieur = MonsieurMod.MONSIEUR.create(level);
                if (monsieur != null) {
                    monsieur.moveTo(insideHome.getX() + 0.5, insideHome.getY(), insideHome.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
                    monsieur.setPoints(rec.points);
                    level.addFreshEntity(monsieur);
                    return true;
                }
            }
        }

        BlockPos anchor = player.blockPosition();
        if (stage >= 2 && level.random.nextFloat() < 0.45F) {
            if (rec.cavePos != null && player.blockPosition().distSqr(rec.cavePos) < 1600.0) anchor = rec.cavePos;
            else if (rec.villagePos != null && player.blockPosition().distSqr(rec.villagePos) < 1600.0) anchor = rec.villagePos;
            else if (rec.homePos != null && player.blockPosition().distSqr(rec.homePos) < 1600.0) anchor = rec.homePos;
        }

        double minSpawnDist = (stage <= 2) ? 22.0 : (stage <= 5 ? 14.0 : 8.0);
        for (int attempt = 0; attempt < 18; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double distance = minSpawnDist + level.random.nextDouble() * 8.0;

            int x = (int) (anchor.getX() + Math.cos(angle) * distance);
            int z = (int) (anchor.getZ() + Math.sin(angle) * distance);
            int y = (anchor.getY() < 52 && !level.canSeeSky(anchor))
                    ? anchor.getY()
                    : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

            BlockPos spawnPos = new BlockPos(x, y, z);
            if (!level.getBlockState(spawnPos.below()).isSolid()) continue;
            if (!level.getBlockState(spawnPos).isAir() || !level.getBlockState(spawnPos.above()).isAir()) continue;

            MonsieurEntity monsieur = MonsieurMod.MONSIEUR.create(level);
            if (monsieur != null) {
                monsieur.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
                monsieur.setPoints(rec.points);
                level.addFreshEntity(monsieur);

                level.playSound(null, player.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.6F, 0.7F);
                return true;
            }
        }
        return false;
    }
}
