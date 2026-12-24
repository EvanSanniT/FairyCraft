package com.arcaneguilds.block;

import com.arcaneguilds.land.Land;
import com.arcaneguilds.quest.GuildBoard;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Guild Quest Board: three blocks wide and two high, with the guild's requests pinned on it ({@link GuildBoard}).
 * A guild gets one when it is founded. One item places all six blocks, and breaking any of them takes the whole board
 * down and drops one item.
 */
public class QuestBoardBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<QuestBoardBlock> CODEC = simpleCodec(QuestBoardBlock::new);
    /** 0 is on the left of whoever reads the board. */
    public static final IntegerProperty COLUMN = IntegerProperty.create("column", 0, 2);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    private static final VoxelShape NORTH = Block.box(0, 0, 12, 16, 16, 16), SOUTH = Block.box(0, 0, 0, 16, 16, 4),
            WEST = Block.box(12, 0, 0, 16, 16, 16), EAST = Block.box(0, 0, 0, 4, 16, 16);

    public QuestBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COLUMN, 1).setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COLUMN, HALF);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    /** The left lower block of the board that the block at {@code pos} belongs to. */
    private static BlockPos corner(BlockState s, BlockPos pos) {
        return pos.relative(s.getValue(FACING).getCounterClockWise(), -s.getValue(COLUMN)).below(s.getValue(HALF) == DoubleBlockHalf.UPPER ? 1 : 0);
    }

    private static BlockPos part(BlockPos corner, Direction facing, int column, DoubleBlockHalf half) {
        return corner.relative(facing.getCounterClockWise(), column).above(half == DoubleBlockHalf.UPPER ? 1 : 0);
    }

    /** The clicked block becomes the board's middle, or one of its ends where the middle doesn't fit. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getClickedFace().getAxis().isHorizontal() ? ctx.getClickedFace() : ctx.getHorizontalDirection().getOpposite();
        for (int column : new int[]{1, 0, 2}) {
            var state = defaultBlockState().setValue(FACING, facing).setValue(COLUMN, column);
            if (room(ctx, corner(state, ctx.getClickedPos()), facing)) return state;
        }
        if (ctx.getPlayer() instanceof ServerPlayer p)
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.arcaneguilds.board.no_room"), true);
        return null;
    }

    private static boolean room(BlockPlaceContext ctx, BlockPos corner, Direction facing) {
        var level = ctx.getLevel();
        for (int c = 0; c < 3; c++) for (var half : DoubleBlockHalf.values()) {
            var p = part(corner, facing, c, half);
            if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p) || !level.getBlockState(p).canBeReplaced(ctx)) return false;
            // the game only asks about the clicked block, so nobody hangs the rest of a board over their neighbour's land
            if (ctx.getPlayer() != null && Land.blocksPlace(level, p, ctx.getPlayer())) return false;
        }
        return true;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        var corner = corner(state, pos);
        for (int c = 0; c < 3; c++) for (var half : DoubleBlockHalf.values()) {
            var p = part(corner, state.getValue(FACING), c, half);
            if (!p.equals(pos)) level.setBlock(p, state.setValue(COLUMN, c).setValue(HALF, half), UPDATE_ALL);
        }
    }

    /** A part goes when the one beside, over or under it is gone, so the whole board comes down together. */
    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        var corner = corner(state, pos);
        for (int c = 0; c < 3; c++) for (var half : DoubleBlockHalf.values())
            if (part(corner, state.getValue(FACING), c, half).equals(otherPos)
                    && !other.equals(state.setValue(COLUMN, c).setValue(HALF, half))) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, side, other, level, pos, otherPos);
    }

    /** The blocks have no loot of their own: the player who takes a board down gets it back once. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !player.isCreative()) popResource(level, pos, new ItemStack(this));
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) GuildBoard.open(sp, pos);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
