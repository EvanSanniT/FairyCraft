package com.arcaneguilds.magic;

import com.arcaneguilds.guild.GuildData;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Server-side targeting for casts: who may be hit, lines of sight, lock-on and max targets. */
final class CastTargets {
    private CastTargets() {}

    /**
     * Who a cast can hurt: any mob, hostile, neutral or passive (Evan, 2026-12-06), and players
     * with PvP on. Never the caster, their own pets or allies, villagers and other NPCs (Bellwake
     * quest actors are villagers), armor stands, invulnerable mobs, or anything in spawn protection.
     */
    public static boolean enemy(ServerPlayer p, LivingEntity e) {
        if (!e.isAlive()
                || e == p
                || e.isAlliedTo(p)
                || p.server.isUnderSpawnProtection(p.serverLevel(), e.blockPosition(), p))
            return false;
        if (e instanceof ServerPlayer mage) {
            if (mage.isCreative() || mage.isSpectator() || !p.server.isPvpAllowed()) return false;
            if (com.arcaneguilds.land.Duels.state(p, mage) > 0) return true;   // duellists, guild mates or not
            return com.arcaneguilds.core.config.ServerSettings.magicPvP(p.server)
                    && p.canHarmPlayer(mage)
                    && !GuildData.get(p.server).sameGuild(p.getUUID(), mage.getUUID())
                    && com.arcaneguilds.land.Land.pvp(p, mage);                // zones, the PvP setting, parties
        }
        return !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)
                && !(e instanceof net.minecraft.world.entity.npc.Npc)
                && !e.isInvulnerable()
                && com.arcaneguilds.quest.QuestFoes.mayFight(p, e);               // another player's quest foe
    }

    /** The foes a cast may hit: at most {@code maxTargets}, the nearest to the caster first. */
    static List<LivingEntity> nearest(ServerPlayer p, int maxTargets, Collection<? extends LivingEntity> found) {
        var list = new ArrayList<LivingEntity>(found);
        if (list.size() <= maxTargets) return list;
        list.sort(Comparator.comparingDouble(p::distanceToSqr));
        return new ArrayList<>(list.subList(0, maxTargets));
    }

    static Vec3 clip(ServerPlayer p, Vec3 a, Vec3 b) {
        return p.level()
                .clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p))
                .getLocation();
    }

    static Vec3 body(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    static LivingEntity lock(ServerPlayer p, double range) {
        Vec3 a = p.getEyePosition(), b = clip(p, a, a.add(p.getLookAngle().scale(range)));
        return targets(p, a, b, 0.45).stream()
                .min(Comparator.comparingDouble(p::distanceToSqr))
                .orElse(null);
    }

    static List<LivingEntity> targets(ServerPlayer p, Vec3 a, Vec3 b, double width) {
        return p.level()
                .getEntitiesOfClass(
                        LivingEntity.class,
                        new AABB(a, b).inflate(width + 1),
                        e ->
                                enemy(p, e)
                                        && (e.getBoundingBox().inflate(width).clip(a, b).isPresent()
                                                || e.getBoundingBox().inflate(width).contains(a))
                                        && clip(p, a, body(e)).distanceToSqr(body(e)) < 0.01);
    }

    static Vec3 ground(ServerPlayer p) {
        LivingEntity e = lock(p, 8);
        Vec3 a = e == null ? p.getEyePosition() : e.position().add(0, 0.65, 0);
        Vec3 b = e == null ? a.add(p.getLookAngle().scale(8)) : a.add(0, -2, 0);
        var hit =
                p.level()
                        .clip(
                                new ClipContext(
                                        a,
                                        b,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        p));
        return hit.getType() == HitResult.Type.BLOCK
                        && hit.getDirection() == net.minecraft.core.Direction.UP
                ? hit.getLocation()
                : null;
    }
}
