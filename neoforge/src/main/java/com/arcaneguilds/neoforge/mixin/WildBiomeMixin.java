package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.quest.WildLands;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The biomes round the quest landmarks in the wild. */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class WildBiomeMixin {
    @Inject(method = "doCreateBiomes", at = @At("TAIL"))
    private void paintWildBiome(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk, CallbackInfo ci) {
        WildLands.paint((ChunkGenerator) (Object) this, chunk);
    }
}
