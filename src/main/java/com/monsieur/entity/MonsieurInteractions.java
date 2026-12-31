package com.monsieur.entity;

import com.monsieur.MonsieurAdvancements;
import com.monsieur.MonsieurFlowers;
import com.monsieur.MonsieurItems;
import com.monsieur.MonsieurMemory;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class MonsieurInteractions {
    private static final String GIFT_TAG = "MonsieurGiftItem";

    public static InteractionResult handleInteract(MonsieurEntity m, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!m.level().isClientSide() && m.level() instanceof ServerLevel serverLevel) {
            int stage = m.getStage();
            if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
                if (stage >= 5 && m.getMood() != MonsieurEntity.MOOD_IGNORING && m.chaseTimer <= 0) {
                    m.setMood(MonsieurEntity.MOOD_CALM);
                    m.setAnnoyance(0);
                    m.setActionState(MonsieurEntity.ACTION_PURRING);
                    m.actionTimer = 50;

                    MonsieurMemory memory = MonsieurMemory.get(serverLevel);
                    memory.addAffection(12);
                    m.syncFromMemory(memory);

                    serverLevel.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + 2.1, m.getZ(), 5, 0.35, 0.3, 0.35, 0.02);
                    serverLevel.playSound(null, m.blockPosition(), SoundEvents.CAT_PURR, SoundSource.NEUTRAL, 0.9F, 0.65F);
                    m.sendRemark(player, "§d§o«М-м-м... Вы удивительно смелы, раз позволяете себе это.»");
                    if (player instanceof ServerPlayer sp) {
                        MonsieurAdvancements.grant(sp, "pet_monsieur");
                    }
                    return InteractionResult.SUCCESS;
                } else {
                    m.setAnnoyance(m.getAnnoyance() + 2);
                    m.sendRemark(player, "§7§o«Не прикасайтесь ко мне так запросто.»");
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return InteractionResult.PASS;
    }

    public static boolean handleHurt(MonsieurEntity m, DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            if (!m.level().isClientSide() && m.level() instanceof ServerLevel serverLevel) {
                MonsieurMemory memory = MonsieurMemory.get(serverLevel);
                memory.recordAttackByPlayer();
                m.syncFromMemory(memory);
                m.setMood(m.getStage() >= 8 ? MonsieurEntity.MOOD_IGNORING : MonsieurEntity.MOOD_OFFENDED);

                m.chaseCooldown = 0;
                MonsieurHorrorEvents.startHideAndSeek(m, serverLevel, player);
                MonsieurAdvancements.grant(player, "anger_monsieur");

                if (m.getArchetype() == MonsieurEntity.ARCHETYPE_KILLER && m.getStage() >= 3 && m.getRandom().nextFloat() < 0.65F) {
                    Vec3 side = m.getLookAngle().cross(new Vec3(0, 1, 0)).normalize()
                            .scale(m.getRandom().nextBoolean() ? 2.4 : -2.4);
                    m.teleportTo(m.getX() + side.x, m.getY(), m.getZ() + side.z);
                    serverLevel.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + 1.0, m.getZ(), 10, 0.25, 0.5, 0.25, 0.02);
                    m.level().playSound(null, m.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.9F, 0.7F);
                    return true;
                }
            }
        }
        return false;
    }

    public static void checkIncomingPlayerGifts(MonsieurEntity m, ServerLevel level, Player player, MonsieurMemory memory) {
        AABB box = m.getBoundingBox().inflate(3.5);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box);
        for (ItemEntity itemEntity : items) {
            if (m.ownDroppedGifts.contains(itemEntity.getUUID())) continue;
            if (itemEntity.getOwner() == null) continue;

            ItemStack stack = itemEntity.getItem();

            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            if (customData != null && customData.copyTag().getBoolean(GIFT_TAG)) {
                m.sendRemark(player, "§7§o«Это мой подарок для вас. Не стоит возвращать его.»");
                itemEntity.setPickUpDelay(0);
                Vec3 backToPlayer = player.position().subtract(itemEntity.position()).normalize();
                itemEntity.setDeltaMovement(backToPlayer.x * 0.25, 0.2, backToPlayer.z * 0.25);
                continue;
            }

            boolean isBlueFlower = stack.is(Items.BLUE_ORCHID) || stack.is(Items.CORNFLOWER);
            boolean isCustomFlower = stack.is(MonsieurFlowers.ROSE.asItem()) || stack.is(MonsieurFlowers.LAVENDER.asItem());
            boolean isAnyFlowerOrFood = stack.is(ItemTags.FLOWERS) || stack.has(DataComponents.FOOD);

            if (isBlueFlower || isCustomFlower || isAnyFlowerOrFood) {
                if (stack.is(MonsieurFlowers.ROSE.asItem())) memory.setRememberedGift("rose");
                else if (stack.is(MonsieurFlowers.LAVENDER.asItem())) memory.setRememberedGift("lavender");
                else if (isBlueFlower) memory.setRememberedGift("blue_orchid");

                int bonus = isBlueFlower ? 75 : (isCustomFlower ? 65 : 35);
                memory.addAffection(bonus);
                m.syncFromMemory(memory);
                m.setMood(MonsieurEntity.MOOD_CALM);
                m.setAnnoyance(0);

                level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + 2.1, m.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
                level.playSound(null, m.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8F, 1.1F);
                m.sendRemark(player, isBlueFlower
                        ? "§b§o«Голубой цветок... Вы знаете, чем тронуть мою память.»"
                        : "§d§o«Весьма любезно с вашей стороны. Я это запомню.»");
                itemEntity.discard();
                if (player instanceof ServerPlayer sp) {
                    MonsieurAdvancements.grant(sp, "gift_flower");
                }
                break;
            }
        }
    }

    public static void giveGiftToPlayer(MonsieurEntity m, ServerLevel level, Player player, MonsieurMemory memory, int stage) {
        if (m.getArchetype() == MonsieurEntity.ARCHETYPE_KILLER) return;

        ItemStack gift;
        int roll = m.getRandom().nextInt(5);
        if (roll == 0) {
            String rem = memory.getRememberedGift();
            if (rem.equals("rose")) gift = new ItemStack(MonsieurFlowers.ROSE);
            else if (rem.equals("lavender")) gift = new ItemStack(MonsieurFlowers.LAVENDER);
            else gift = new ItemStack(Items.BLUE_ORCHID);
        } else if (roll == 1) {
            gift = new ItemStack(MonsieurItems.MONSIEUR_NOTE);
        } else if (roll == 2) {
            gift = new ItemStack(Items.SWEET_BERRIES, 3);
        } else if (roll == 3) {
            gift = new ItemStack(m.getRandom().nextBoolean() ? MonsieurFlowers.ROSE : MonsieurFlowers.LAVENDER);
        } else {
            gift = new ItemStack(stage >= 7 ? MonsieurItems.THEATRE_FEATHER : Items.AMETHYST_SHARD);
        }

        CompoundTag tag = new CompoundTag();
        tag.putBoolean(GIFT_TAG, true);
        gift.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

        Vec3 dir = player.position().subtract(m.position()).normalize();
        ItemEntity drop = new ItemEntity(level, m.getX() + dir.x * 0.8, m.getY() + 1.2, m.getZ() + dir.z * 0.8, gift);
        drop.setDeltaMovement(dir.x * 0.28, 0.22, dir.z * 0.28);
        drop.setPickUpDelay(15);
        m.ownDroppedGifts.add(drop.getUUID());
        level.addFreshEntity(drop);

        if (stage <= 4) {
            m.sendRemark(player, "§7§o«Я оставил кое-что для вас...»");
            m.vanishInBlackSmoke(level);
        } else {
            level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + 2.1, m.getZ(), 4, 0.3, 0.2, 0.3, 0.02);
            m.sendRemark(player, "§d§o«Примите этот скромный знак внимания.»");
        }
    }
}
