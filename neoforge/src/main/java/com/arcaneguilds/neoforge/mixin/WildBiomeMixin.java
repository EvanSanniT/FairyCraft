package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.quest.WildLands;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The biomes round the quest landmarks in the wild, and the new land under Fiore's outer provinces. */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class WildBiomeMixin {
    @Inject(method = "doCreateBiomes", at = @At("TAIL"))
    private void paintWildBiome(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk, CallbackInfo ci) {
        WildLands.paint((ChunkGenerator) (Object) this, chunk);
    }

    @Inject(method = "doFill", at = @At("RETURN"))
    private void raiseProvinces(Blender blender, StructureManager structures, RandomState random, ChunkAccess chunk, int from, int cells, CallbackInfoReturnable<ChunkAccess> cir) {
        WildLands.raise((ChunkGenerator) (Object) this, chunk);
    }

    /** Structures ask for the ground's height before there is any. */
    @Inject(method = "getBaseHeight", at = @At("RETURN"), cancellable = true)
    private void heightOfProvinces(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random, CallbackInfoReturnable<Integer> cir) {
        int y = WildLands.height((ChunkGenerator) (Object) this, x, z, cir.getReturnValueI());
        if (y != cir.getReturnValueI()) cir.setReturnValue(y);
    }
}
