package com.arcaneguilds.world.edolas.city;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.faction.Faction;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.lacrima.BlackMarket;
import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * E2.1 Phase C: the Royal City's people at their posts ({@link RoyalCityRules#POSTS}). Every ten seconds, while a
 * player is near a built city, each post whose spot is loaded is topped up: garrison guards (a soldier, a lancer and
 * a rifleman in turn) kept to their beat, the Royal Quartermaster by the barracks, the black market dealer in the
 * undercity vault. Guards are ordinary garrison soldiers: they ignore players who aren't Wanted, go after those who
 * are, and leave once nobody has been near for a while; the post sends new ones when players come back. A resident
 * is counted by its post's tag, so staff-placed traders elsewhere don't stop a post from being manned.
 */
public final class RoyalCityResidents {
    private RoyalCityResidents() {}

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 200 != 61) return;
        var data = RoyalCityData.get(server);
        if (data.state != RoyalCityData.State.BUILT) return;
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        BlockPos centre = RoyalCity.spot(server, "plaza");
        if (level == null || centre == null) return;
        boolean watched = !level.getPlayers(p -> !p.isSpectator()
                && p.blockPosition().distSqr(centre) < (double) RoyalCityRules.POST_WATCH * RoyalCityRules.POST_WATCH).isEmpty();
        if (!watched) return;
        for (var post : RoyalCityRules.POSTS) man(level, post);
    }

    /** Tops up one post; returns how many came. Public for staff (/edolas city residents). */
    public static int man(ServerLevel level, RoyalCityRules.Post post) {
        BlockPos at = RoyalCity.spot(level.getServer(), post.spot());
        if (at == null || !level.isLoaded(at) || !level.areEntitiesLoaded(ChunkPos.asLong(at))) return 0;
        String tag = RoyalCityRules.postTag(post);
        var box = new AABB(at).inflate(post.beat() + 24, 24, post.beat() + 24);
        var own = level.getEntitiesOfClass(Entity.class, box, e -> e.isAlive() && e.getTags().contains(tag));
        for (Entity e : own)  // a beat isn't saved with the mob: put it back after a reload
            if (e instanceof RoyalSoldier s && !s.hasRestriction()) s.restrictTo(at, post.beat());
        int need = RoyalCityRules.missing(post, own.size());
        int came = 0;
        for (int i = 0; i < need; i++) {
            Entity e = switch (post.kind()) {
                case GUARD -> guard(level, at, post, own.size() + i);
                case DEALER -> BlackMarket.spawnDealer(level, Vec3.atBottomCenterOf(at), 0);
                case QUARTERMASTER -> Factions.spawnNpc(level, Vec3.atBottomCenterOf(at), 180, Faction.ROYAL_ARMY);
            };
            if (e == null) continue;
            e.addTag(tag);
            came++;
        }
        return came;
    }

    private static Entity guard(ServerLevel level, BlockPos at, RoyalCityRules.Post post, int k) {
        var s = WantedRegistry.patrolType(k).create(level);
        if (s == null) return null;
        var r = level.random;
        double x = at.getX() + 0.5 + (r.nextDouble() - 0.5) * 4, z = at.getZ() + 0.5 + (r.nextDouble() - 0.5) * 4;
        s.moveTo(x, at.getY(), z, r.nextFloat() * 360, 0);
        if (!level.noCollision(s)) s.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360, 0);
        s.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        s.garrison(true);
        s.restrictTo(at, post.beat());
        level.addFreshEntity(s);
        return s;
    }
}
