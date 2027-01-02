package com.arcaneguilds.world.edolas.mobs;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.lacrima.MagicReserves;
import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import com.arcaneguilds.world.edolas.wanted.Wanted;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * E3.4: where Edolas's own creatures turn up. Every 10 s, around each player in Edolas:
 * <ul>
 *   <li>Lacrima Mites in dark caves and mines (underground, light 7 or less), up to 3.</li>
 *   <li>Drained Husks on mined-out land ({@link MinedLand}); more of them, more often, as the Magic Reserves fall.
 *   They also come, anywhere, for a player whose faction request is to defeat monsters.</li>
 *   <li>Mana Leeches, in swarms, in the same caves and on mined-out land. Like the rest they leave alone whoever has done no harm.</li>
 *   <li>Skyfin Rays circling under the islands in the Sky and Fallen Isles, up to 2.</li>
 *   <li>Legions roosting on the Sky Isles, up to 2.</li>
 *   <li>Exceed citizens around Extalia (the staff-set centre, E3.1), up to 6.</li>
 *   <li>Garrison patrols (a soldier, a lancer and a rifleman) walking Royal land, up to 3 soldiers near you.</li>
 * </ul>
 * Hostile mobs stay away on Peaceful. Real roosts, mines and Extalia itself are builds for later steps; this places
 * the creatures where those will be.
 */
public final class EdolasMobs {
    public static final int PERIOD = 200;

    private EdolasMobs() {}

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % PERIOD != 0) return;
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        if (level == null) return;
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) around(level, p);
    }

    /** One spawner pass around {@code p}. Returns how many creatures came. */
    public static int around(ServerLevel level, ServerPlayer p) {
        RandomSource r = level.random;
        BlockPos at = p.blockPosition();
        boolean hostile = level.getDifficulty() != Difficulty.PEACEFUL;
        int came = 0;
        // Mites: underground and dark.
        if (hostile && underground(level, at) && count(level, p, MobsRegistry.LACRIMA_MITE.get(), 32) < 3 && r.nextInt(2) == 0)
            came += cave(level, p, MobsRegistry.LACRIMA_MITE.get()) ? 1 : 0;
        boolean drained = MobRules.minedOut(MinedLand.get(level.getServer()).around(at));
        var leech = com.arcaneguilds.quest.WildMobs.beast(com.arcaneguilds.quest.WildBeast.Kind.MANA_LEECH);
        if (hostile && (underground(level, at) || drained) && count(level, p, leech, 40) == 0 && r.nextInt(4) == 0)
            for (int i = 3 + r.nextInt(4); i > 0; i--) came += underground(level, at) ? (cave(level, p, leech) ? 1 : 0) : (surface(level, p, leech, 14, 20) != null ? 1 : 0);
        // Husks: mined-out land, more as the reserves fall.
        double reserves = MagicReserves.get(level.getServer()).percent();
        // Somebody the Army sent after monsters finds them anywhere: nothing else of Edolas's walks the open land.
        boolean sent = hostile && Factions.hunting(p), mined = hostile && drained;
        int husks = Math.max(mined ? MobRules.huskCap(reserves) : 0, sent ? MobRules.JOB_HUSKS : 0);
        if (husks > 0 && count(level, p, MobsRegistry.DRAINED_HUSK.get(), 48) < husks
                && r.nextDouble() < Math.max(sent ? MobRules.JOB_CHANCE : 0, MobRules.huskChance(reserves)))
            came += underground(level, at) ? (cave(level, p, MobsRegistry.DRAINED_HUSK.get()) ? 1 : 0)
                    : (surface(level, p, MobsRegistry.DRAINED_HUSK.get(), 12, 24) != null ? 1 : 0);
        var biome = level.getBiome(at);
        boolean isles = biome.is(Edolas.SKY_ISLES) || biome.is(Edolas.FALLEN_ISLES);
        if (isles && count(level, p, MobsRegistry.SKYFIN_RAY.get(), 96) < 2 && r.nextInt(3) == 0)
            came += underIsland(level, p) ? 1 : 0;
        if (biome.is(Edolas.SKY_ISLES) && count(level, p, MobsRegistry.LEGION.get(), 96) < 2 && r.nextInt(4) == 0)
            came += surface(level, p, MobsRegistry.LEGION.get(), 20, 40) != null ? 1 : 0;
        if (Factions.nearExtalia(level, at) && count(level, p, MobsRegistry.EXCEED_CITIZEN.get(), 48) < 6 && r.nextInt(2) == 0) {
            var e = surface(level, p, MobsRegistry.EXCEED_CITIZEN.get(), 8, 24);
            if (e != null && !Factions.nearExtalia(level, e.blockPosition())) e.discard();
            else if (e != null) came++;
        }
        if (Factions.royalLand(level, at) && garrisonNear(level, p) < 3 && r.nextInt(3) == 0) came += garrison(level, p);
        return came;
    }

    static int count(ServerLevel level, ServerPlayer p, EntityType<?> type, double range) {
        return level.getEntities(type, p.getBoundingBox().inflate(range), e -> e.isAlive()).size();
    }

    static boolean underground(ServerLevel level, BlockPos at) {
        return at.getY() < level.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) - 6;
    }

    private static <T extends Mob> T finish(ServerLevel level, T m, BlockPos pos) {
        m.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null);
        level.addFreshEntity(m);
        return m;
    }

    /** A dark air spot with a floor, 8–20 blocks off and within 6 blocks of the player's height. */
    public static boolean cave(ServerLevel level, ServerPlayer p, EntityType<? extends Mob> type) {
        RandomSource r = level.random;
        for (int attempt = 0; attempt < 16; attempt++) {
            int x = p.getBlockX() + (r.nextBoolean() ? 1 : -1) * (8 + r.nextInt(13));
            int z = p.getBlockZ() + (r.nextBoolean() ? 1 : -1) * (8 + r.nextInt(13));
            for (int dy = -6; dy <= 6; dy++) {
                var pos = new BlockPos(x, p.getBlockY() + dy, z);
                if (!level.hasChunkAt(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP))
                    continue;
                if (!level.noCollision(type.getSpawnAABB(x + 0.5, pos.getY(), z + 0.5)) || !level.getFluidState(pos).isEmpty()) continue;
                if (level.getBrightness(LightLayer.BLOCK, pos) > 7 || level.getBrightness(LightLayer.SKY, pos) > 0) continue;
                var m = type.create(level);
                if (m == null) return false;
                finish(level, m, pos);
                return true;
            }
        }
        return false;
    }

    /** A dry surface spot {@code min}–{@code max} blocks off. */
    static <T extends Mob> T surface(ServerLevel level, ServerPlayer p, EntityType<T> type, int min, int max) {
        RandomSource r = level.random;
        for (int attempt = 0; attempt < 12; attempt++) {
            double a = r.nextDouble() * Math.PI * 2, d = min + r.nextDouble() * (max - min);
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            var probe = new BlockPos(x, 0, z);
            if (!level.hasChunkAt(probe)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            var pos = new BlockPos(x, y, z);
            if (y <= level.getMinBuildHeight() || !level.getFluidState(pos.below()).isEmpty()) continue;
            if (!level.noCollision(type.getSpawnAABB(x + 0.5, y, z + 0.5)) || com.arcaneguilds.world.Ground.building(level, pos)) continue;
            var m = type.create(level);
            if (m == null) return null;
            return finish(level, m, pos);
        }
        return null;
    }

    /** Under the nearest island overhead: 6 blocks below its underside, with open air beneath. */
    static boolean underIsland(ServerLevel level, ServerPlayer p) {
        RandomSource r = level.random;
        for (int attempt = 0; attempt < 10; attempt++) {
            int x = p.getBlockX() + r.nextInt(49) - 24, z = p.getBlockZ() + r.nextInt(49) - 24;
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            // Down through the island to its underside, then check for 10 blocks of open air below.
            int y = top - 1;
            while (y > level.getMinBuildHeight() + 12 && !level.getBlockState(new BlockPos(x, y, z)).isAir()) y--;
            if (y <= level.getMinBuildHeight() + 12 || top - y < 3) continue;
            boolean open = true;
            for (int k = 0; k < 10 && open; k++) open = level.getBlockState(new BlockPos(x, y - k, z)).isAir();
            if (!open) continue;
            var home = new BlockPos(x, y - 6, z);
            var ray = MobsRegistry.SKYFIN_RAY.get().create(level);
            if (ray == null) return false;
            ray.home(home);
            finish(level, ray, home);
            return true;
        }
        return false;
    }

    static int garrisonNear(ServerLevel level, ServerPlayer p) {
        return level.getEntitiesOfClass(RoyalSoldier.class, p.getBoundingBox().inflate(64), RoyalSoldier::garrison).size();
    }

    /** A garrison patrol of three: a soldier, a lancer and a rifleman, together, 24–40 blocks off. */
    public static int garrison(ServerLevel level, ServerPlayer p) {
        var lead = Wanted.place(level, WantedRegistry.ROYAL_SOLDIER.get(), p, 24, 40, 12);
        if (lead == null) return 0;
        lead.garrison(true);
        level.addFreshEntity(lead);
        int n = 1;
        for (int k = 1; k < 3; k++) {
            var s = Wanted.place(level, WantedRegistry.patrolType(k), lead, 1, 4, 3);
            if (s == null) continue;
            s.garrison(true);
            level.addFreshEntity(s);
            n++;
        }
        return n;
    }

    /** E3.1's ore hook also feeds the mined-out map. */
    public static void oreMined(ServerLevel level, BlockPos pos) {
        if (level.dimension() == Edolas.LEVEL) MinedLand.get(level.getServer()).oreMined(pos);
    }

    /** {@code /edolas mobs spawn|mined|clearmined}. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("mobs")
                .then(Commands.literal("spawn").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    int n = p.level().dimension() == Edolas.LEVEL ? around(p.serverLevel(), p) : 0;
                    c.getSource().sendSuccess(() -> Component.literal(n + " creature(s) came."), false);
                    return n;
                }))
                .then(Commands.literal("mined").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    int n = MinedLand.get(p.server).around(p.blockPosition());
                    double res = MagicReserves.get(p.server).percent();
                    c.getSource().sendSuccess(() -> Component.literal("Ore mined around here: " + n
                            + (MobRules.minedOut(n) ? " (mined out: husks rise, up to " + MobRules.huskCap(res) + ")" : " (not mined out)")), false);
                    return n;
                }))
                .then(Commands.literal("clearmined").executes(c -> {
                    MinedLand.get(c.getSource().getServer()).clear();
                    c.getSource().sendSuccess(() -> Component.literal("Forgot all mined-out land."), true);
                    return 1;
                }));
    }
}
