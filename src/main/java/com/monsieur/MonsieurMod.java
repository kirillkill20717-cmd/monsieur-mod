package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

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
        MonsieurItems.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            MonsieurCommand.register(dispatcher);
        });
        VillagerGossipHandler.register();
        MonsieurSpawner.register();
    }
}
