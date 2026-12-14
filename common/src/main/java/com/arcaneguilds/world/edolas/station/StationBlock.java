package com.arcaneguilds.world.edolas.station;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A building's service station. It looks like the furniture it stands in for (a barrel, an oven, a winch...), with
 * a faint golden glint, and gives each player something when they use it (see {@link Stations}).
 */
public class StationBlock extends Block {
    public enum KindProp implements StringRepresentable {
        GUILD_TAP, ROYAL_FOUNTAIN, ROYAL_THRONE, PALACE_ARCHIVE, TOWER_LOOKOUT, EXCEED_OVEN, MINING_WINCH, FARM_STALL;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public StationRules.Kind kind() {
            return StationRules.Kind.valueOf(name());
        }
    }

    public static final EnumProperty<KindProp> KIND = EnumProperty.create("kind", KindProp.class);

    public StationBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(KIND, KindProp.GUILD_TAP));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(StationBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) Stations.use(sp, state.getValue(KIND).kind(), pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) != 0) return;
        level.addParticle(ParticleTypes.WAX_ON, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 1.05,
                pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.02, 0);
    }
}
