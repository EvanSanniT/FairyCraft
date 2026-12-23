package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/** Spreads the wild landmarks as Minecraft spreads villages, one to a square of the land, but on the spot in it that suits them ({@link WildLands#spot}). */
public final class WildSpread extends RandomSpreadStructurePlacement {
    public static final MapCodec<WildSpread> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            com.mojang.serialization.Codec.INT.fieldOf("spacing").forGetter(WildSpread::spacing),
            com.mojang.serialization.Codec.INT.fieldOf("separation").forGetter(WildSpread::separation),
            com.mojang.serialization.Codec.INT.fieldOf("salt").forGetter(WildSpread::salt)).apply(i, WildSpread::new));

    private WildSpread(int spacing, int separation, int salt) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, salt, Optional.empty(), spacing, separation, RandomSpreadType.LINEAR);
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
        var spot = WildLands.spot(Math.floorDiv(x, spacing()), Math.floorDiv(z, spacing()));
        return spot != null ? spot : super.getPotentialStructureChunk(seed, x, z);
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModRegistry.WILD_SPREAD.get();
    }
}
