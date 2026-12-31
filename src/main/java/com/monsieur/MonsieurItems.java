package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class MonsieurItems {
    public static final Item MONSIEUR_NOTE = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "monsieur_note"),
            new MonsieurNoteItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))
    );

    public static final Item THEATRE_FEATHER = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "theatre_feather"),
            new Item(new Item.Properties().stacksTo(64).rarity(Rarity.RARE))
    );

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(MONSIEUR_NOTE);
            entries.accept(THEATRE_FEATHER);
        });
    }

    public static class MonsieurNoteItem extends Item {
        private static final String[] NOTES = new String[]{
                "§7§o«Не торопитесь. Я люблю наблюдать за тем, как вы обустраиваете этот мир...»",
                "§7§o«Вы слишком много шумите в темноте. Но в этом есть своё очарование.»",
                "§7§o«Цветы здесь вянут быстро, но я запомнил те, что нравятся вам.»",
                "§7§o«Закрытая дверь — лишь вежливая пауза, а не преграда для джентльмена.»",
                "§d§o«Я всегда рядом. Даже когда вам кажется, что в комнате никого нет.»"
        };

        public MonsieurNoteItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9F, 0.95F);
                int idx = level.random.nextInt(NOTES.length);
                player.displayClientMessage(Component.literal(NOTES[idx]), false);

                if (player instanceof ServerPlayer sp) {
                    MonsieurAdvancements.grant(sp, "read_note");
                }

                MonsieurMemory memory = MonsieurMemory.get(serverLevel);
                memory.addAffection(15);

                AABB box = player.getBoundingBox().inflate(48.0);
                List<MonsieurEntity> list = serverLevel.getEntitiesOfClass(MonsieurEntity.class, box);
                if (!list.isEmpty()) {
                    list.get(0).syncFromMemory(memory);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    }
}
