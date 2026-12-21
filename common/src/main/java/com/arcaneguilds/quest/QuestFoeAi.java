package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phase 4 Part 5 item 5: quest foes fight back smarter. No warning circles: every tell is on the foe's body.
 * <ul>
 *   <li>Side-step: when the mage it fights starts a cast wind-up, a quest foe may hop sideways (bosses more often).</li>
 *   <li>Keep distance: ranged foes back off from a mage closer than 4 blocks.</li>
 *   <li>Special: mini-bosses and bosses wind up (a second of stillness, gathering sparks and a growl), then slam the
 *       ground with a shockwave that hits and throws back players close by. Never changes terrain.</li>
 * </ul>
 */
public final class QuestFoeAi {
    static final String FOE_ROLE = "arcaneguilds.quest_role";
    public static final int SPECIAL_EVERY = 200, SPECIAL_WINDUP = 20, FIRST_SPECIAL = 100;
    public static final double SLAM_RADIUS = 4.0, KEEP_AWAY = 4.0;
    private static final List<WeakReference<Mob>> FOES = new ArrayList<>();
    private static final Map<UUID, Long> dodgeReady = new HashMap<>(), specialReady = new HashMap<>(),
            specialFire = new HashMap<>();

    private QuestFoeAi() {}

    /** Called when a quest foe is raised. */
    public static void track(Mob mob, QuestCatalog.Role role) {
        PlayerStore.INSTANCE.extra(mob).putString(FOE_ROLE, role.name());
        FOES.add(new WeakReference<>(mob));
    }

    static boolean big(Mob mob) {
        String r = PlayerStore.INSTANCE.extra(mob).getString(FOE_ROLE);
        return r.equals("BOSS") || r.equals("MINIBOSS");
    }

    static void tick(MinecraftServer server) {
        var it = FOES.iterator();
        while (it.hasNext()) {
            var mob = it.next().get();
            if (mob == null || !mob.isAlive() || mob.isRemoved()) {
                if (mob != null) forget(mob.getUUID());
                it.remove();
                continue;
            }
            if (mob.level() instanceof ServerLevel level) tickFoe(level, mob);
        }
    }

    private static void forget(UUID id) {
        dodgeReady.remove(id);
        specialReady.remove(id);
        specialFire.remove(id);
    }

    private static void tickFoe(ServerLevel level, Mob mob) {
        long now = level.getGameTime();
        UUID id = mob.getUUID();
        Long fire = specialFire.get(id);
        if (fire != null) {
            windup(level, mob, fire - now);
            if (now >= fire) {
                slam(level, mob);
                specialFire.remove(id);
                specialReady.put(id, now + SPECIAL_EVERY);
            }
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) return;
        double dist = mob.distanceTo(target);
        boolean big = big(mob);
        if (target instanceof ServerPlayer p && Casting.windingUp(p) && dist < 24
                && now >= dodgeReady.getOrDefault(id, 0L)) {
            // One roll per wind-up: a failed roll waits out the cast instead of rolling every tick.
            if (mob.getRandom().nextFloat() < (big ? .5f : .3f)) {
                sideStep(mob, target);
                dodgeReady.put(id, now + (big ? 40 : 80));
            } else dodgeReady.put(id, now + 20);
        }
        if (mob instanceof RangedAttackMob && dist < KEEP_AWAY && now % 10 == 0) {
            Vec3 away = mob.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(6);
            mob.getNavigation().moveTo(mob.getX() + away.x, mob.getY(), mob.getZ() + away.z, 1.25);
        }
        if (big && dist < 8 && now >= specialReady.computeIfAbsent(id, k -> now + FIRST_SPECIAL)) startSpecial(level, mob);
    }

    /** A quick hop to one side of the line to the target. */
    public static void sideStep(Mob mob, LivingEntity from) {
        Vec3 toward = from.position().subtract(mob.position()).multiply(1, 0, 1);
        if (toward.lengthSqr() < 1e-4) toward = new Vec3(1, 0, 0);
        Vec3 side = new Vec3(-toward.z, 0, toward.x).normalize().scale(mob.getRandom().nextBoolean() ? 1 : -1);
        mob.setDeltaMovement(side.x * .9, mob.onGround() ? .3 : mob.getDeltaMovement().y, side.z * .9);
        mob.hurtMarked = true;
        if (mob.level() instanceof ServerLevel level)
            level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY() + .1, mob.getZ(), 6, .3, .05, .3, .02);
    }

    /** Starts the special now (tests and the timer). */
    public static void startSpecial(ServerLevel level, Mob mob) {
        specialFire.put(mob.getUUID(), level.getGameTime() + SPECIAL_WINDUP);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, .7f, 1.4f);
    }

    public static boolean windingUp(Mob mob) {
        return specialFire.containsKey(mob.getUUID());
    }

    /** The tell: the foe stops, faces its target, and sparks gather into its body. */
    private static void windup(ServerLevel level, Mob mob, long left) {
        mob.getNavigation().stop();
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        if (mob.getTarget() != null) mob.getLookControl().setLookAt(mob.getTarget());
        double h = mob.getBbHeight();
        for (int i = 0; i < 3; i++) {
            double a = mob.getRandom().nextDouble() * Math.PI * 2, r = .9 + mob.getBbWidth();
            double y = mob.getY() + h * (.3 + mob.getRandom().nextDouble() * .7);
            level.sendParticles(ParticleTypes.CRIT, mob.getX() + Math.cos(a) * r, y, mob.getZ() + Math.sin(a) * r,
                    0, -Math.cos(a), 0, -Math.sin(a), .25);
        }
        if (left == 6) mob.setDeltaMovement(0, .35, 0);  // rises for the slam
    }

    /** The slam: hits and throws back players within SLAM_RADIUS. Particles only, no blocks change. */
    private static void slam(ServerLevel level, Mob mob) {
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, .8f, .8f);
        level.sendParticles(ParticleTypes.EXPLOSION, mob.getX(), mob.getY() + .3, mob.getZ(), 2, .4, .1, .4, 0);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2 / 24;
            level.sendParticles(ParticleTypes.CLOUD, mob.getX() + Math.cos(a), mob.getY() + .1, mob.getZ() + Math.sin(a),
                    0, Math.cos(a), .02, Math.sin(a), .45);
        }
        var dmgAttr = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        float dmg = (float) (dmgAttr != null ? dmgAttr.getValue() * 1.5 : 6.0);
        for (var p : level.getEntitiesOfClass(ServerPlayer.class, mob.getBoundingBox().inflate(SLAM_RADIUS))) {
            if (p.isSpectator() || p.isCreative() || p.distanceTo(mob) > SLAM_RADIUS + .5) continue;
            if (p.hurt(level.damageSources().mobAttack(mob), dmg)) {
                Vec3 push = p.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(1.1);
                p.push(push.x, .45, push.z);
                p.hurtMarked = true;
            }
        }
    }
}
