package com.monsieur.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class MonsieurEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANNOYANCE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);

    private int vanishTimer = 0;

    public MonsieurEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createMonsieurAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STAGE, 0);
        builder.define(ANNOYANCE, 0);
    }

    @Override
    protected void registerGoals() {
        // Убрали случайное блуждание (RandomStroll) — он больше не ходит на рандом!
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 48.0f, 1.0f));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;

        // На стадии 0 (наблюдение) с рассветом джентльмен растворяется в тени
        if (this.getStage() == 0 && this.level().isDay()) {
            this.discard();
            return;
        }

        Player nearestPlayer = this.level().getNearestPlayer(this, 48.0);
        if (nearestPlayer == null || nearestPlayer.isCreative() || nearestPlayer.isSpectator()) {
            return;
        }

        double distance = this.distanceTo(nearestPlayer);

        // 1. Умное соблюдение дистанции на 1-й стадии (держится в 14-22 блоках, не бродит случайно)
        if (this.getStage() == 0) {
            if (distance > 22.0) {
                // Медленно и плавно сокращает дистанцию, чтобы не терять игрока из виду
                this.getNavigation().moveTo(nearestPlayer, 0.85);
            } else if (distance < 11.0) {
                // Если игрок подошёл слишком близко — благородно отступает на пару шагов назад
                Vec3 away = this.position().subtract(nearestPlayer.position()).normalize();
                this.getNavigation().moveTo(
                        this.getX() + away.x * 5.0,
                        this.getY(),
                        this.getZ() + away.z * 5.0,
                        0.9
                );
            } else {
                // На идеальной дистанции (11-22 блока) стоит смирно с руками за спиной и наблюдает
                this.getNavigation().stop();
            }

            // 2. Реакция на ШУМ рядом (Мсье ненавидит шум вблизи)
            if (distance < 20.0 && this.tickCount % 20 == 0) {
                boolean playerMakingNoise = nearestPlayer.isSprinting()
                        || (!nearestPlayer.onGround() && nearestPlayer.getDeltaMovement().y > 0.1)
                        || nearestPlayer.swinging; // машет рукой / ломает / бьёт

                if (playerMakingNoise) {
                    int currentAnnoyance = getAnnoyance() + 1;
                    setAnnoyance(currentAnnoyance);

                    // Тихое недовольное выдыхание джентльмена при сильном шуме
                    if (currentAnnoyance % 4 == 0) {
                        this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 0.35F, 0.5F);
                    }

                    // Если игрок слишком долго шумит рядом — Мсье с презрением уходит в тень
                    if (currentAnnoyance >= 12) {
                        this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6F, 0.6F);
                        this.discard();
                        return;
                    }
                } else if (nearestPlayer.isShiftKeyDown() && getAnnoyance() > 0) {
                    // Если игрок ведёт себя тихо (на присяде), раздражение постепенно спадает
                    setAnnoyance(getAnnoyance() - 1);
                }
            }
        }
    }

    public int getStage() {
        return this.entityData.get(STAGE);
    }

    public void setStage(int stage) {
        this.entityData.set(STAGE, stage);
    }

    public int getAnnoyance() {
        return this.entityData.get(ANNOYANCE);
    }

    public void setAnnoyance(int annoyance) {
        this.entityData.set(ANNOYANCE, annoyance);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MonsieurStage", getStage());
        tag.putInt("MonsieurAnnoyance", getAnnoyance());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MonsieurStage")) {
            setStage(tag.getInt("MonsieurStage"));
        }
        if (tag.contains("MonsieurAnnoyance")) {
            setAnnoyance(tag.getInt("MonsieurAnnoyance"));
        }
    }
}
