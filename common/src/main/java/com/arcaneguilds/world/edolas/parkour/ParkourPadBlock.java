package com.arcaneguilds.world.edolas.parkour;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * E2.5: a parkour pad, a thin plate you run over. The start pad starts (or restarts) your run, checkpoints (each
 * with its stage, 1-9) save your place, the finish pad stops the clock. A builder places them on any course; a
 * creative player right-clicks a checkpoint with an empty hand to change its stage.
 */
public class ParkourPadBlock extends Block {
    public enum Kind { START, CHECKPOINT, FINISH }

    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 1, 9);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 1, 15);
    public final Kind kind;

    public ParkourPadBlock(Kind kind, Properties props) {
        super(props);
        this.kind = kind;
        if (kind == Kind.CHECKPOINT) registerDefaultState(stateDefinition.any().setValue(STAGE, 1));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new ParkourPadBlock(kind, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        // Called from Block's constructor, before `kind` is set: every pad has the property; only checkpoints use it.
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer p)
            Parkour.onPad(p, kind, state.getValue(STAGE), pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (kind != Kind.CHECKPOINT || !player.getAbilities().instabuild) return InteractionResult.PASS;
        if (!level.isClientSide) {
            int next = state.getValue(STAGE) % 9 + 1;
            level.setBlockAndUpdate(pos, state.setValue(STAGE, next));
            player.displayClientMessage(Component.literal("Checkpoint for stage " + next), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
