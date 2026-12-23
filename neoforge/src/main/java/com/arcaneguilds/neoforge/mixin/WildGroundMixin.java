package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.quest.WildLands;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The ground, plants and rocks of the biomes round the quest landmarks in the wild. */
@Mixin(ChunkGenerator.class)
abstract class WildGroundMixin {
    @Inject(method = "applyBiomeDecoration", at = @At("HEAD"))
    private void dressWildBiome(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        WildLands.dress((ChunkGenerator) (Object) this, level, chunk);
    }
}
