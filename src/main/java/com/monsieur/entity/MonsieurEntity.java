package com.monsieur.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class MonsieurEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> POINTS = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANNOYANCE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);

    // Настроения (MOOD):
    // 0 = Спокойный / Обычный
    // 1 = Слегка обижен (именно в этом настроении на 8-9 стадии срабатывает пасхалка с позой +харизмы!)
    // 2 = Раздражён / Непредсказуем
    public static final int MOOD_CALM = 0;
    public static final int MOOD_SLIGHTLY_OFFENDED = 1;
    public static final int MOOD_UNPREDICTABLE = 2;

    public static final int MAX_POINTS = 5000;

    public MonsieurEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createMonsieurAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STAGE, 1);
        builder.define(POINTS, 0);
        builder.define(MOOD, MOOD_CALM);
        builder.define(ANNOYANCE, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 48.0f, 1.0f));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Fox.class, 24.0f, 0.6f));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // Начиная с 5-й стадии (Привязанность) защищает игрока от враждебных монстров
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> getStage() >= 5 && !(target instanceof MonsieurEntity)));
    }

    // Расчёт стадии (1..10) по шкале 0..5000 очков
    public static int calculateStageFromPoints(int points) {
        if (points >= 4500) return 10; // ???
        if (points >= 3800) return 9;  // Помешательство
        if (points >= 3100) return 8;  // Одержимость
        if (points >= 2500) return 7;  // Влюблённость
        if (points >= 1900) return 6;  // Симпатия
        if (points >= 1400) return 5;  // Привязанность
        if (points >= 950)  return 4;  // Знакомство
        if (points >= 550)  return 3;  // Любопытство
        if (points >= 200)  return 2;  // Наблюдатель
        return 1;                      // Незнакомец
    }

    public static String getStageName(int stage) {
        return switch (stage) {
            case 1 -> "Незнакомец";
            case 2 -> "Наблюдатель";
            case 3 -> "Любопытство";
            case 4 -> "Знакомство";
            case 5 -> "Привязанность";
            case 6 -> "Симпатия";
            case 7 -> "Влюблённость";
            case 8 -> "Одержимость";
            case 9 -> "Помешательство";
            case 10 -> "???";
            default -> "Незнакомец";
        };
    }

    public static String getMoodName(int mood) {
        return switch (mood) {
            case MOOD_CALM -> "Спокойный";
            case MOOD_SLIGHTLY_OFFENDED -> "Слегка обижен";
            case MOOD_UNPREDICTABLE -> "Непредсказуемый";
            default -> "Спокойный";
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;

        int stage = getStage();

        // На стадии 1 (Незнакомец) с рассветом джентльмен растворяется в тени
        if (stage == 1 && this.level().isDay()) {
            this.discard();
            return;
        }

        Player nearestPlayer = this.level().getNearestPlayer(this, 48.0);
        if (nearestPlayer == null || nearestPlayer.isCreative() || nearestPlayer.isSpectator()) {
            return;
        }

        this.getLookControl().setLookAt(nearestPlayer, 30.0F, 30.0F);
        double distance = this.distanceTo(nearestPlayer);

        // Определяем идеальную дистанцию в зависимости от стадии (1..10)
        double minDistance;
        double maxDistance;
        double moveSpeed;

        switch (stage) {
            case 1 -> { // Незнакомец: держится далеко (22-35 блоков)
                minDistance = 22.0;
                maxDistance = 35.0;
                moveSpeed = 0.85;
            }
            case 2 -> { // Наблюдатель: следит на краю видимости (15-24 блока)
                minDistance = 15.0;
                maxDistance = 24.0;
                moveSpeed = 0.90;
            }
            case 3 -> { // Любопытство: подходит ближе (10-15 блоков)
                minDistance = 10.0;
                maxDistance = 15.0;
                moveSpeed = 0.92;
            }
            case 4 -> { // Знакомство: узнаёт игрока (7-11 блоков)
                minDistance = 7.0;
                maxDistance = 11.0;
                moveSpeed = 0.95;
            }
            case 5 -> { // Привязанность: ходит неподалёку (5-8 блоков)
                minDistance = 5.0;
                maxDistance = 8.0;
                moveSpeed = 1.0;
            }
            case 6 -> { // Симпатия: позволяет подойти почти вплотную (3-5 блоков)
                minDistance = 3.0;
                maxDistance = 5.0;
                moveSpeed = 1.0;
            }
            case 7 -> { // Влюблённость: держится рядом (2.5-4 блока)
                minDistance = 2.5;
                maxDistance = 4.0;
                moveSpeed = 1.05;
            }
            case 8 -> { // Одержимость: почти не отходит (2-3 блока)
                minDistance = 2.0;
                maxDistance = 3.0;
                moveSpeed = 1.15;
            }
            case 9 -> { // Помешательство: то вплотную, то отступает
                minDistance = 1.8;
                maxDistance = 4.5;
                moveSpeed = 1.25;
            }
            default -> { // 10 (???): всегда рядом
                minDistance = 2.0;
                maxDistance = 3.5;
                moveSpeed = 1.20;
            }
        }

        // Движение согласно дистанции стадии (если не в бою)
        if (this.getTarget() == null) {
            if (distance > maxDistance) {
                this.getNavigation().moveTo(nearestPlayer, moveSpeed);
            } else if (distance < minDistance) {
                Vec3 away = this.position().subtract(nearestPlayer.position()).normalize();
                this.getNavigation().moveTo(
                        this.getX() + away.x * 4.0,
                        this.getY(),
                        this.getZ() + away.z * 4.0,
                        moveSpeed * 0.95
                );
            } else {
                this.getNavigation().stop();
            }
        }

        // Реакция на ШУМ рядом (на ранних стадиях раздражается и может уйти; на поздних — обижается)
        if (distance < 20.0 && this.tickCount % 20 == 0) {
            boolean playerMakingNoise = nearestPlayer.isSprinting()
                    || (!nearestPlayer.onGround() && nearestPlayer.getDeltaMovement().y > 0.1)
                    || nearestPlayer.swinging;

            if (playerMakingNoise) {
                int currentAnnoyance = getAnnoyance() + 1;
                setAnnoyance(currentAnnoyance);

                if (currentAnnoyance % 4 == 0) {
                    this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 0.35F, 0.5F);
                }

                // На ранних стадиях (1-3) уходит от шума; на 8-9 вместо исчезновения переходит в настроение "Слегка обижен"
                if (currentAnnoyance >= 12) {
                    if (stage <= 3) {
                        this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6F, 0.6F);
                        this.discard();
                        return;
                    } else if (stage == 8 || stage == 9) {
                        setMood(MOOD_SLIGHTLY_OFFENDED);
                        setAnnoyance(0);
                    }
                }
            } else if (nearestPlayer.isShiftKeyDown() && getAnnoyance() > 0) {
                setAnnoyance(getAnnoyance() - 1);
            }
        }

        // Уникальные фишки поздних стадий (раз в 5 секунд)
        if (this.tickCount % 100 == 0 && this.level() instanceof ServerLevel serverLevel) {
            // Стадия 6-7: изредка приносит подарок игроку (розу/мак), если стоит близко
            if ((stage == 6 || stage == 7) && distance < 5.0 && this.random.nextFloat() < 0.08F) {
                this.spawnAtLocation(new ItemStack(Items.POPPY));
                serverLevel.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.4, this.getZ(), 3, 0.3, 0.2, 0.3, 0.02);
            }

            // Стадия 7-8: ревность — отгоняет других монстров вокруг игрока
            if (stage >= 7 && stage <= 9) {
                List<LivingEntity> nearby = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(8.0));
                for (LivingEntity other : nearby) {
                    if (other instanceof Monster && !(other instanceof MonsieurEntity)) {
                        this.setTarget(other);
                        break;
                    }
                }
            }

            // Стадия 9 (Помешательство): непредсказуемая смена настроения или телепорт за спину игрока
            if (stage == 9) {
                if (this.random.nextFloat() < 0.15F) {
                    int nextMood = this.random.nextInt(3); // 0, 1 (Слегка обижен) или 2
                    setMood(nextMood);
                }
                if (distance > 12.0 && this.random.nextFloat() < 0.20F) {
                    Vec3 behind = nearestPlayer.position().subtract(nearestPlayer.getLookAngle().scale(2.5));
                    this.teleportTo(behind.x, nearestPlayer.getY(), behind.z);
                    this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.4F, 0.7F);
                }
            }
        }
    }

    public int getPoints() {
        return this.entityData.get(POINTS);
    }

    public void setPoints(int points) {
        int clamped = Mth.clamp(points, 0, MAX_POINTS);
        this.entityData.set(POINTS, clamped);
        int newStage = calculateStageFromPoints(clamped);
        if (newStage != getStage()) {
            setStage(newStage);
        }
    }

    public void addPoints(int delta) {
        setPoints(getPoints() + delta);
    }

    public int getStage() {
        return this.entityData.get(STAGE);
    }

    public void setStage(int stage) {
        this.entityData.set(STAGE, Mth.clamp(stage, 1, 10));
    }

    public int getMood() {
        return this.entityData.get(MOOD);
    }

    public void setMood(int mood) {
        this.entityData.set(MOOD, mood);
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
        tag.putInt("MonsieurPoints", getPoints());
        tag.putInt("MonsieurStage", getStage());
        tag.putInt("MonsieurMood", getMood());
        tag.putInt("MonsieurAnnoyance", getAnnoyance());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MonsieurPoints")) {
            setPoints(tag.getInt("MonsieurPoints"));
        } else if (tag.contains("MonsieurStage")) {
            setStage(tag.getInt("MonsieurStage"));
        }
        if (tag.contains("MonsieurMood")) {
            setMood(tag.getInt("MonsieurMood"));
        }
        if (tag.contains("MonsieurAnnoyance")) {
            setAnnoyance(tag.getInt("MonsieurAnnoyance"));
        }
    }
}
