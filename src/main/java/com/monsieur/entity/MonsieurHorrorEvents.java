package com.monsieur.entity;

import com.monsieur.MonsieurFlowers;
import com.monsieur.MonsieurItems;
import com.monsieur.MonsieurMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class MonsieurHorrorEvents {

    private static void showScreenTitle(Player player, String text) {
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundSetTitlesAnimationPacket(5, 22, 5));
            sp.connection.send(new ClientboundSetTitleTextPacket(Component.literal(text)));
        }
    }

    public static void startHideAndSeek(MonsieurEntity m, ServerLevel level, Player player) {
        if (m.chaseTimer > 0 || m.chaseCooldown > 0) return;
        m.chaseTimer = 590; // 4.5 сек (90 тиков) счёт на экране + 25 сек поиска
        m.hiddenTicks = 0;
        m.lastKnownPlayerPos = player.position();
        m.setMood(MonsieurEntity.MOOD_UNPREDICTABLE);
        m.setTarget(null);
        m.getNavigation().stop();

        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_AMBIENT, SoundSource.HOSTILE, 0.85F, 0.55F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1.1, m.getZ(), 18, 0.3, 0.7, 0.3, 0.02);
        showScreenTitle(player, "§5§oРаз...");
    }

    public static void tickHideAndSeek(MonsieurEntity m, ServerLevel level, Player player, MonsieurMemory memory) {
        m.chaseTimer--;
        m.setTarget(null);

        // Фаза отсчёта (первые 4.5 секунды: тики 589 -> 500) — Мсье стоит и считает!
        if (m.chaseTimer > 500) {
            m.getNavigation().stop();
            m.lastKnownPlayerPos = player.position();

            if (m.chaseTimer == 560) {
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 0.85F, 0.8F);
                showScreenTitle(player, "§5§oДва...");
            } else if (m.chaseTimer == 530) {
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0F, 1.0F);
                showScreenTitle(player, "§c§oТри...");
            } else if (m.chaseTimer == 501) {
                m.sendRemark(player, "§5§o«Прячьтесь... Я иду искать.»");
            }
            return;
        }

        double dist = m.distanceTo(player);

        int heartInterval = dist < 5.0 ? 12 : (dist < 10.0 ? 20 : 32);
        if (m.tickCount % heartInterval == 0 && dist < 18.0) {
            float vol = (float) Math.max(0.25, 1.1 - (dist / 18.0));
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, vol, 0.9F);
        }

        if (m.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + 0.9, m.getZ(), 3, 0.2, 0.5, 0.2, 0.01);
        }

        boolean canSee = m.hasLineOfSight(player);
        if (canSee) {
            m.lastKnownPlayerPos = player.position();
            m.hiddenTicks = 0;
            m.getNavigation().moveTo(player, 1.15);

            // Поймал! Оставляет ровно 1 сердце и отпускает
            if (dist <= 1.85) {
                float hp = player.getHealth();
                if (hp > 2.0F) {
                    player.setHealth(2.0F);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 0.9F, 0.6F);
                level.sendParticles(ParticleTypes.SQUID_INK, m.getX(), m.getY() + 1.1, m.getZ(), 16, 0.3, 0.6, 0.3, 0.03);
                m.sendRemark(player, "§c§o«Поймал. Какой славный ритм у вашего сердца...»");
                endHideAndSeek(m, false);
                return;
            }
        } else {
            if (player.isShiftKeyDown()) {
                m.hiddenTicks++;
            } else {
                m.hiddenTicks = Math.max(0, m.hiddenTicks - 1);
            }

            if (m.lastKnownPlayerPos != null) {
                m.getNavigation().moveTo(m.lastKnownPlayerPos.x, m.lastKnownPlayerPos.y, m.lastKnownPlayerPos.z, 1.05);
            }

            if (m.hiddenTicks >= 80) {
                memory.addAffection(25);
                m.syncFromMemory(memory);
                level.playSound(null, m.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.7F, 0.85F);
                m.sendRemark(player, "§d§o«Хм... Браво. Вы умеете исчезать.»");
                endHideAndSeek(m, true);
                return;
            }
        }

        if (m.chaseTimer <= 0) {
            m.sendRemark(player, "§7§o«Время вышло. На сегодня хватит.»");
            endHideAndSeek(m, true);
        }
    }

    public static void endHideAndSeek(MonsieurEntity m, boolean calmDown) {
        m.chaseTimer = 0;
        m.hiddenTicks = 0;
        m.lastKnownPlayerPos = null;
        m.chaseCooldown = 2400;
        m.setTarget(null);
        m.getNavigation().stop();
        if (calmDown) {
            m.setMood(MonsieurEntity.MOOD_CALM);
        }
    }
        // Гашение ближайшего факела и фантомные шаги / скрипы дверей
    public static void triggerParanoiaEffect(MonsieurEntity m, ServerLevel level, Player player) {
        if (m.getRandom().nextBoolean()) {
            // Ищем факел в радиусе 6 блоков от Мсье или игрока
            BlockPos center = m.getRandom().nextBoolean() ? m.blockPosition() : player.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -2, -5), center.offset(5, 3, 5))) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof TorchBlock || state.is(Blocks.WALL_TORCH) || state.is(Blocks.SOUL_TORCH) || state.is(Blocks.SOUL_WALL_TORCH)) {
                    level.destroyBlock(pos, true);
                    level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.75F);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.15, 0.2, 0.15, 0.01);
                    return;
                }
            }
        }

        // Фантомный звук шагов или скрипа двери прямо за спиной игрока
        Vec3 behind = player.position().subtract(player.getLookAngle().scale(2.8));
        BlockPos soundPos = BlockPos.containing(behind.x, player.getY(), behind.z);
        if (m.getRandom().nextBoolean()) {
            level.playSound(null, soundPos, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 0.45F, 0.65F);
        } else {
            level.playSound(null, soundPos, SoundEvents.WOOD_STEP, SoundSource.PLAYERS, 0.75F, 0.7F);
        }
    }

    // Подкидывание улики/подарка в сундук, который осматривает Мсье
    public static void plantClueInChest(MonsieurEntity m, ServerLevel level, Player player, BlockPos chestPos) {
        BlockEntity be = level.getBlockEntity(chestPos);
        if (!(be instanceof ChestBlockEntity chest)) return;

        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            if (chest.getItem(slot).isEmpty()) {
                ItemStack clue;
                int r = m.getRandom().nextInt(3);
                if (r == 0) clue = new ItemStack(MonsieurItems.MONSIEUR_NOTE);
                else if (r == 1) clue = new ItemStack(Items.BLUE_ORCHID);
                else clue = new ItemStack(m.getRandom().nextBoolean() ? MonsieurItems.THEATRE_FEATHER : MonsieurFlowers.ROSE.asItem());

                // Помечаем тегом подарка, чтобы игрок не переподарил его обратно
                CompoundTag tag = new CompoundTag();
                tag.putBoolean("MonsieurGiftItem", true);
                clue.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

                chest.setItem(slot, clue);
                chest.setChanged();
                level.playSound(null, chestPos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.35F, 0.75F);
                m.sendRemark(player, "§7§o«Я оставил кое-что на память в ваших вещах...»");
                return;
            }
        }
    }

    // Призрачная тень на краю леса или за окном ночью
    public static void spawnShadowPhantom(MonsieurEntity m, ServerLevel level, Player player) {
        if (m.shadowPos == null) {
            double angle = m.getRandom().nextDouble() * Math.PI * 2;
            double dist = 12.0 + m.getRandom().nextDouble() * 5.0;
            double sx = player.getX() + Math.cos(angle) * dist;
            double sz = player.getZ() + Math.sin(angle) * dist;
            m.shadowPos = new Vec3(sx, player.getY(), sz);
            m.shadowTimer = 70; // 3.5 секунды
            level.playSound(null, BlockPos.containing(m.shadowPos), SoundEvents.ENDERMAN_AMBIENT, SoundSource.HOSTILE, 0.4F, 0.5F);
        }
    }

    public static void tickShadowPhantom(MonsieurEntity m, ServerLevel level, Player player) {
        if (m.shadowPos == null) return;
        m.shadowTimer--;

        // Силуэт из тёмного дыма и два горящих красных глаза
        level.sendParticles(ParticleTypes.SQUID_INK, m.shadowPos.x, m.shadowPos.y + 1.1, m.shadowPos.z, 5, 0.18, 0.75, 0.18, 0.01);
        DustParticleOptions redEye = new DustParticleOptions(new Vector3f(0.95F, 0.08F, 0.12F), 1.1F);
        level.sendParticles(redEye, m.shadowPos.x, m.shadowPos.y + 1.85, m.shadowPos.z, 2, 0.12, 0.03, 0.12, 0.0);

        // Если игрок подошёл ближе 7 блоков или время вышло — тень рассыпается в дым
        if (player.position().distanceTo(m.shadowPos) < 7.0 || m.shadowTimer <= 0) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, m.shadowPos.x, m.shadowPos.y + 1.1, m.shadowPos.z, 14, 0.25, 0.6, 0.25, 0.02);
            m.shadowPos = null;
            m.shadowTimer = 0;
        }
    }
}
