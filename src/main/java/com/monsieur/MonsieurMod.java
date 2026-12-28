package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.List;

public class MonsieurMod implements ModInitializer {
    public static final String MOD_ID = "monsieur";

    public static final EntityType<MonsieurEntity> MONSIEUR = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "monsieur"),
            EntityType.Builder.of(MonsieurEntity::new, MobCategory.MONSTER)
                    .sized(0.65f, 2.38f)
                    .build()
    );

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(MONSIEUR, MonsieurEntity.createMonsieurAttributes());
        MonsieurFlowers.register();

        // Автоматически добавляем цветы и горшки в ванильные теги без лишних JSON-файлов
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            var blockRegistry = server.registryAccess().registryOrThrow(Registries.BLOCK);
            var roseHolder = blockRegistry.wrapAsHolder(MonsieurFlowers.ROSE);
            var lavenderHolder = blockRegistry.wrapAsHolder(MonsieurFlowers.LAVENDER);
            var pottedRoseHolder = blockRegistry.wrapAsHolder(MonsieurFlowers.POTTED_ROSE);
            var pottedLavenderHolder = blockRegistry.wrapAsHolder(MonsieurFlowers.POTTED_LAVENDER);

            blockRegistry.getTag(BlockTags.SMALL_FLOWERS).ifPresent(tag -> {
                var list = new java.util.ArrayList<>(tag.stream().toList());
                if (!list.contains(roseHolder)) list.add(roseHolder);
                if (!list.contains(lavenderHolder)) list.add(lavenderHolder);
                blockRegistry.bindTags(java.util.Map.of(BlockTags.SMALL_FLOWERS, list));
            });

            blockRegistry.getTag(BlockTags.FLOWER_POTS).ifPresent(tag -> {
                var list = new java.util.ArrayList<>(tag.stream().toList());
                if (!list.contains(pottedRoseHolder)) list.add(pottedRoseHolder);
                if (!list.contains(pottedLavenderHolder)) list.add(pottedLavenderHolder);
                blockRegistry.bindTags(java.util.Map.of(BlockTags.FLOWER_POTS, list));
            });
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            MonsieurCommand.register(dispatcher);
        });
        VillagerGossipHandler.register();
        MonsieurSpawner.register();
    }
}
