package com.arcaneguilds.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.world.level.block.HalfTransparentBlock;

public class ShapedIceBlock extends HalfTransparentBlock {
    public static final MapCodec<ShapedIceBlock> CODEC = simpleCodec(ShapedIceBlock::new);

    public ShapedIceBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HalfTransparentBlock> codec() {
        return CODEC;
    }
}
