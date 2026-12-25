package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class MonsieurMod implements ModInitializer {
    public static final String MOD_ID = "monsieur";

    public static final EntityType<MonsieurEntity> MONSIEUR = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(MOD_ID, "monsieur"),
            EntityType.Builder.create(MonsieurEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.65f, 2.85f)
                    .build()
    );

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(MONSIEUR, MonsieurEntity.createMonsieurAttributes());
    }
}
