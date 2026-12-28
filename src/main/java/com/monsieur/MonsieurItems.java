package com.monsieur;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class MonsieurItems {
    public static class MonsieurNoteItem extends Item {
        private static final String[] NOTES = {
                "«Вы слишком громко ступаете по чужой сцене... но мне любопытно.»",
                "«Я запомнил ваш дом. Окна по ночам лучше не оставлять открытыми.»",
                "«Вы принесли мне цветок? Какая трогательная попытка подружиться.»",
                "«Не оборачивайтесь сразу. Шаги за спиной — лишь тень вашей памяти.»",
                "«Я видел, как вы сражаетесь. Клинок в ваших руках говорит громче слов.»",
                "«Вы так хрупки в этом мире... Позвольте мне присмотреть за вами.»",
                "«Пьеса почти окончена. Скоро занавес закроется для нас двоих.»"
        };

        public MonsieurNoteItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide()) {
                int idx = Math.abs((player.getUUID().hashCode() + (int) (level.getDayTime() / 200L))) % NOTES.length;
                player.displayClientMessage(Component.literal("§7§o" + NOTES[idx]), false);
                level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 0.9F);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
            tooltipComponents.add(Component.literal("Нажмите ПКМ, чтобы прочесть послание").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }

    public static final Item MONSIEUR_NOTE = registerItem("monsieur_note",
            new MonsieurNoteItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final Item THEATRE_FEATHER = registerItem("theatre_feather",
            new Item(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
                    tooltipComponents.add(Component.literal("Холодное перо из театра 1661 года").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
                }
            });

    private static Item registerItem(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, name), item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(MONSIEUR_NOTE);
            entries.accept(THEATRE_FEATHER);
        });
    }
}
