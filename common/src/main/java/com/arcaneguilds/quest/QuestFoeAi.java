package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
 * Phase 4 Part 5 item 5 + Story Battles Part 2A: quest foes fight back smarter with themed body-tell specials.
 * No warning circles; zero block changes.
 * <ul>
 *   <li>Side-step: when the mage it fights starts a cast wind-up, a quest foe may hop sideways (bosses more often).</li>
 *   <li>Keep distance: ranged foes back off from a mage closer than 4 blocks.</li>
 *   <li>Special: mini-bosses, bosses, and styled minions wind up (a second of stillness, gathering sparks and a growl),
 *       then unleash their {@code style} attack (or default ground shockwave slam). Never changes terrain.</li>
 * </ul>
 */
public final class QuestFoeAi {
    static final String FOE_ROLE = "arcaneguilds.quest_role";
    static final String FOE_STYLE = "arcaneguilds.quest_style";
    public static final int SPECIAL_EVERY = 200, SPECIAL_WINDUP = 20, FIRST_SPECIAL = 100;
    public static final double SLAM_RADIUS = 4.0, KEEP_AWAY = 4.0, LUNGE_FROM = 28;
    private static final int LUNGE_EVERY = 60;
    private static final List<WeakReference<Mob>> FOES = new ArrayList<>();
    private static final Map<UUID, Long> dodgeReady = new HashMap<>(), specialReady = new HashMap<>(),
            specialFire = new HashMap<>(), lungeReady = new HashMap<>(), staggered = new HashMap<>();
    /** The special of a boss that throws a mage's own spell back. */
    private static final String MIRROR = "mirror";
    private static final Map<UUID, Integer> castCount = new HashMap<>();
    private static final Map<UUID, String> activeSpell = new HashMap<>();

    private QuestFoeAi() {}

    /** Called when a quest foe is raised. */
    public static void track(Mob mob, QuestCatalog.Role role) {
        track(mob, role, "");
    }

    /** Called when a quest foe is raised with an optional themed special {@code style}. */
    public static void track(Mob mob, QuestCatalog.Role role, String style) {
        var extra = PlayerStore.INSTANCE.extra(mob);
        extra.putString(FOE_ROLE, role.name());
        if (style != null && !style.isBlank()) extra.putString(FOE_STYLE, style);
        FOES.add(new WeakReference<>(mob));
    }

    /** A teacher of Lost Magic fights with a boss's big attacks while a serious duel lasts. */
    public static void duel(Mob teacher, String style) {
        track(teacher, QuestCatalog.Role.MINIBOSS, style);
    }

    public static void endDuel(Mob teacher) {
        var extra = PlayerStore.INSTANCE.extra(teacher);
        extra.remove(FOE_ROLE);
        extra.remove(FOE_STYLE);
        forget(teacher.getUUID());
    }

    static boolean big(Mob mob) {
        String r = PlayerStore.INSTANCE.extra(mob).getString(FOE_ROLE);
        return r.equals("BOSS") || r.equals("MINIBOSS");
    }

    public static String styleOf(Mob mob) {
        return PlayerStore.INSTANCE.extra(mob).getString(FOE_STYLE);
    }

    static void tick(MinecraftServer server) {
        var it = FOES.iterator();
        while (it.hasNext()) {
            var mob = it.next().get();
            if (mob == null || !mob.isAlive() || mob.isRemoved() || !PlayerStore.INSTANCE.extra(mob).contains(FOE_ROLE)) {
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
        lungeReady.remove(id);
        castCount.remove(id);
        activeSpell.remove(id);
        staggered.remove(id);
    }

    /** Knocks a foe out of whatever it was doing: it stands dazed for so many ticks, and its big attack starts over. */
    static void stagger(Mob mob, int ticks) {
        UUID id = mob.getUUID();
        long until = mob.level().getGameTime() + ticks;
        staggered.put(id, until);
        activeSpell.remove(id);
        specialFire.remove(id);
        specialReady.merge(id, until + 20, Math::max);
        mob.getNavigation().stop();
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, false));
        mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 99, false, false));
    }

    private static void tickFoe(ServerLevel level, Mob mob) {
        QuestFoes.keepToItsQuest(mob);
        long now = level.getGameTime();
        UUID id = mob.getUUID();
        Long fire = specialFire.get(id);
        if (fire != null) {
            windup(level, mob, fire - now);
            if (now >= fire) {
                String style = BossFights.mirrored(mob) ? MIRROR : styleOf(mob);
                String moveId = activeSpell.remove(id);
                if (moveId != null && mob.getTarget() != null) {
                    BossSpells.broadcast(level, mob, moveId, "release",
                            mob.getEyePosition(), mob.getTarget().getEyePosition(), 16, big(mob) ? 1.25 : 0.9);
                }
                executeSpecial(level, mob, style);
                if (moveId != null && mob.getTarget() != null) {
                    BossSpells.broadcast(level, mob, moveId, "impact",
                            mob.getTarget().position(), mob.getTarget().position(), 12, big(mob) ? 1.15 : 0.85);
                }
                specialFire.remove(id);
                specialReady.put(id, now + specialInterval(mob));
            }
            return;
        }
        if (now < staggered.getOrDefault(id, 0L)) {
            mob.getNavigation().stop();
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) return;
        double dist = mob.distanceTo(target);
        boolean big = big(mob);
        String style = styleOf(mob);
        if (target instanceof ServerPlayer p && Casting.windingUp(p) && dist < 24
                && now >= dodgeReady.getOrDefault(id, 0L)) {
            if (mob.getRandom().nextFloat() < (big ? .5f : .3f)) {
                sideStep(mob, target);
                dodgeReady.put(id, now + (big ? 40 : 80));
            } else dodgeReady.put(id, now + 20);
        }
        if (mob instanceof RangedAttackMob && dist < KEEP_AWAY && now % 10 == 0) {
            Vec3 away = mob.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(6);
            mob.getNavigation().moveTo(mob.getX() + away.x, mob.getY(), mob.getZ() + away.z, 1.25);
        }
        double triggerDist = switch (style) {
            case "sniper" -> 22.0;
            case "iron_dragon", "white_dragon", "shades", "ice", "holy" -> 14.0;
            case "burrow", "shadow_dragon", "wolves", "rat", "brawler" -> 12.0;
            default -> 8.0;
        };
        if ((big || !style.isBlank()) && dist < triggerDist
                && now >= specialReady.computeIfAbsent(id, k -> now + FIRST_SPECIAL)) {
            startSpecial(level, mob);
        } else if (big && dist > triggerDist * .75 && dist < LUNGE_FROM && mob.onGround() && StoryBattles.contains(mob)
                && !BossFights.grounded(mob) && now >= lungeReady.computeIfAbsent(id, k -> now + LUNGE_EVERY) && !Casting.isPinned(mob) && mob.hasLineOfSight(target)) {
            lunge(level, mob, target, dist);
            lungeReady.put(id, now + LUNGE_EVERY);
        }
    }

    /** In a story battle a big foe jumps after a mage who only ever shoots from afar. It does no damage by itself. */
    private static void lunge(ServerLevel level, Mob mob, LivingEntity target, double dist) {
        Vec3 dir = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(Math.clamp(dist * .11, .7, 1.7));
        mob.setDeltaMovement(dir.x, .4, dir.z);
        mob.hurtMarked = true;
        level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY() + .1, mob.getZ(), 14, mob.getBbWidth() / 2, .1, mob.getBbWidth() / 2, .04);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.GOAT_LONG_JUMP, SoundSource.HOSTILE, .8f, .8f);
    }

    private static int specialInterval(Mob mob) {
        int every = SPECIAL_EVERY;
        if (StoryFights.tuned(mob)) every = StoryFights.active().specialEvery(
                QuestCatalog.Role.valueOf(PlayerStore.INSTANCE.extra(mob).getString(FOE_ROLE)), mob.getHealth() / mob.getMaxHealth());
        every = (int) Math.round(every * BossFights.pace(mob));
        int rematch = PlayerStore.INSTANCE.extra(mob).getInt(StoryBattles.FOE_REMATCH);
        if (rematch <= 0) return every;
        return Math.max(40, (int) Math.round(every * BossRematchRules.active().specialCooldownMult(rematch)));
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

    /** Starts the special now (tests and the timer), emitting a real {@link BossSpells} wind-up packet. */
    public static void startSpecial(ServerLevel level, Mob mob) {
        UUID id = mob.getUUID();
        specialFire.put(id, level.getGameTime() + SPECIAL_WINDUP);
        int idx = castCount.merge(id, 1, Integer::sum) - 1;
        String copied = BossFights.mirror(mob, idx);
        String moveId = copied != null ? copied : BossSpells.pickSpell(mob, styleOf(mob), idx);
        activeSpell.put(id, moveId);
        Vec3 to = mob.getTarget() != null ? mob.getTarget().getEyePosition() : mob.getEyePosition().add(mob.getLookAngle().scale(4));
        BossSpells.broadcast(level, mob, moveId, "windup", mob.getEyePosition(), to, SPECIAL_WINDUP, big(mob) ? 1.1 : 0.8);
        SoundEvent cue = switch (styleOf(mob)) {
            case "wind_mail" -> SoundEvents.BREEZE_CHARGE;
            case "ice", "vulcan" -> SoundEvents.POWDER_SNOW_BREAK;
            case "holy", "white_dragon" -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case "time", "runes" -> SoundEvents.ENCHANTMENT_TABLE_USE;
            case "iron_dragon" -> SoundEvents.ANVIL_PLACE;
            case "sniper" -> SoundEvents.CROSSBOW_LOADING_END.value();
            case "shadow_dragon", "shades", "black_flame" -> SoundEvents.WITHER_SHOOT;
            default -> SoundEvents.WARDEN_ROAR;
        };
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), cue, SoundSource.HOSTILE, .7f, 1.3f);
    }

    /** Whether its big attack goes off within so many ticks, near enough to this mage to matter. */
    public static boolean strikesWithin(Mob mob, LivingEntity victim, int ticks) {
        Long fire = specialFire.get(mob.getUUID());
        return fire != null && fire - mob.level().getGameTime() <= ticks && (mob.getTarget() == victim || mob.distanceToSqr(victim) <= 36);
    }

    public static boolean windingUp(Mob mob) {
        return specialFire.containsKey(mob.getUUID());
    }

    /** The tell: the foe stops, faces its target, and themed sparks gather into its body. */
    private static void windup(ServerLevel level, Mob mob, long left) {
        mob.getNavigation().stop();
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        if (mob.getTarget() != null) mob.getLookControl().setLookAt(mob.getTarget());
        ParticleOptions p = switch (styleOf(mob)) {
            case "ice", "vulcan" -> ParticleTypes.SNOWFLAKE;
            case "ribbons", "time" -> ParticleTypes.PORTAL;
            case "wind_mail" -> ParticleTypes.CLOUD;
            case "holy", "white_dragon" -> ParticleTypes.END_ROD;
            case "runes" -> ParticleTypes.ENCHANT;
            case "hair" -> ParticleTypes.CRIMSON_SPORE;
            case "black_flame" -> ParticleTypes.SOUL_FIRE_FLAME;
            case "shades", "shadow_dragon" -> ParticleTypes.LARGE_SMOKE;
            default -> ParticleTypes.CRIT;
        };
        double h = mob.getBbHeight();
        for (int i = 0; i < 3; i++) {
            double a = mob.getRandom().nextDouble() * Math.PI * 2, r = .9 + mob.getBbWidth();
            double y = mob.getY() + h * (.3 + mob.getRandom().nextDouble() * .7);
            level.sendParticles(p, mob.getX() + Math.cos(a) * r, y, mob.getZ() + Math.sin(a) * r,
                    0, -Math.cos(a), 0, -Math.sin(a), .25);
        }
        if (left == 6) mob.setDeltaMovement(0, .35, 0);
    }

    private static float baseDamage(Mob mob, double mult) {
        var dmgAttr = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        return (float) ((dmgAttr != null ? dmgAttr.getValue() : 4.0) * mult);
    }

    private static void executeSpecial(ServerLevel level, Mob mob, String style) {
        LivingEntity target = mob.getTarget();
        switch (style) {
            case MIRROR -> beamAttack(level, mob, target, ParticleTypes.ENCHANTED_HIT, SoundEvents.ILLUSIONER_CAST_SPELL, 16.0, 1.3, 0, true);
            case "vulcan" -> leapBurst(level, mob, target, ParticleTypes.SNOWFLAKE, SoundEvents.POWDER_SNOW_BREAK, 1.25, 30);
            case "wolves" -> dashStrike(level, mob, target, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3);
            case "burrow" -> blinkUnder(level, mob, target, ParticleTypes.CAMPFIRE_COSY_SMOKE, SoundEvents.ROOTED_DIRT_BREAK, 1.35, 0.55);
            case "ribbons" -> pullLash(level, mob, target, ParticleTypes.PORTAL, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.2, 40);
            case "wind_mail" -> ringWave(level, mob, ParticleTypes.CLOUD, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 5.5, 1.2, 1.35, 0.45);
            case "rat" -> dashStrike(level, mob, target, ParticleTypes.ENCHANTED_HIT, SoundEvents.RAVAGER_STEP, 1.35);
            case "ice" -> beamAttack(level, mob, target, ParticleTypes.SNOWFLAKE, SoundEvents.GLASS_BREAK, 14.0, 1.3, 40, false);
            case "time" -> ringDebuff(level, mob, ParticleTypes.PORTAL, SoundEvents.BEACON_DEACTIVATE, 5.0, 1.0,
                    new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1),
                    new MobEffectInstance(MobEffects.WEAKNESS, 50, 0));
            case "shades" -> beamAttack(level, mob, target, ParticleTypes.SQUID_INK, SoundEvents.WITHER_SHOOT, 12.0, 1.15, 0, false);
            case "iron_dragon" -> beamAttack(level, mob, target, ParticleTypes.CRIT, SoundEvents.ANVIL_LAND, 13.0, 1.5, 0, true);
            case "holy" -> pillarTarget(level, mob, target, ParticleTypes.END_ROD, SoundEvents.BEACON_ACTIVATE, 1.4, 0.5);
            case "runes" -> ringDebuff(level, mob, ParticleTypes.ENCHANT, SoundEvents.ENCHANTMENT_TABLE_USE, 4.5, 1.15,
                    new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
            case "brawler" -> dashStrike(level, mob, target, ParticleTypes.CLOUD, SoundEvents.IRON_GOLEM_ATTACK, 1.5);
            case "hair" -> pullLash(level, mob, target, ParticleTypes.CRIMSON_SPORE, SoundEvents.PLAYER_ATTACK_CRIT, 1.3, 0);
            case "white_dragon" -> beamAttack(level, mob, target, ParticleTypes.END_ROD, SoundEvents.BEACON_POWER_SELECT, 14.0, 1.4, 0, false);
            case "shadow_dragon" -> blinkUnder(level, mob, target, ParticleTypes.LARGE_SMOKE, SoundEvents.ENDERMAN_TELEPORT, 1.4, 0.25);
            case "sniper" -> sniperShot(level, mob, target);
            case "crash" -> ringWave(level, mob, ParticleTypes.CLOUD, SoundEvents.GENERIC_EXPLODE.value(), 5.0, 1.65, 1.4, 0.55);
            case "black_flame" -> ringDebuff(level, mob, ParticleTypes.SOUL_FIRE_FLAME, SoundEvents.FIRECHARGE_USE, 4.8, 1.45,
                    new MobEffectInstance(MobEffects.WITHER, 50, 0));
            default -> slam(level, mob);
        }
    }

    private static void leapBurst(ServerLevel level, Mob mob, LivingEntity target, ParticleOptions p, SoundEvent snd,
                                  double mult, int slowTicks) {
        if (target != null) {
            Vec3 dir = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
            mob.setDeltaMovement(dir.x * 0.85, 0.42, dir.z * 0.85);
            mob.hurtMarked = true;
        }
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), snd, SoundSource.HOSTILE, .9f, 1.0f);
        level.sendParticles(p, mob.getX(), mob.getY() + 0.5, mob.getZ(), 20, 1.2, 0.5, 1.2, 0.08);
        float dmg = baseDamage(mob, mult);
        for (var pl : level.getEntitiesOfClass(ServerPlayer.class, mob.getBoundingBox().inflate(3.5))) {
            if (skip(pl, mob)) continue;
            if (pl.hurt(level.damageSources().mobAttack(mob), dmg) && slowTicks > 0) {
                pl.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 1));
            }
        }
    }

    private static void dashStrike(ServerLevel level, Mob mob, LivingEntity target, ParticleOptions p, SoundEvent snd, double mult) {
        if (target != null) {
            Vec3 dir = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
            mob.setDeltaMovement(dir.x * 1.15, 0.25, dir.z * 1.15);
            mob.hurtMarked = true;
        }
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), snd, SoundSource.HOSTILE, .9f, 1.0f);
        level.sendParticles(p, mob.getX(), mob.getY() + 0.8, mob.getZ(), 12, 0.8, 0.4, 0.8, 0.05);
        float dmg = baseDamage(mob, mult);
        for (var pl : level.getEntitiesOfClass(ServerPlayer.class, mob.getBoundingBox().inflate(3.8))) {
            if (skip(pl, mob)) continue;
            if (pl.hurt(level.damageSources().mobAttack(mob), dmg)) {
                Vec3 push = pl.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(0.85);
                pl.push(push.x, 0.3, push.z);
                pl.hurtMarked = true;
            }
        }
    }

    private static void blinkUnder(ServerLevel level, Mob mob, LivingEntity target, ParticleOptions p, SoundEvent snd,
                                   double mult, double popY) {
        level.sendParticles(p, mob.getX(), mob.getY() + 0.6, mob.getZ(), 18, 0.5, 0.5, 0.5, 0.06);
        if (target != null && !target.isRemoved()) {
            Vec3 back = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.6));
            mob.teleportTo(back.x, target.getY(), back.z);
        }
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), snd, SoundSource.HOSTILE, .9f, 1.0f);
        level.sendParticles(p, mob.getX(), mob.getY() + 0.4, mob.getZ(), 22, 0.9, 0.4, 0.9, 0.08);
        float dmg = baseDamage(mob, mult);
        for (var pl : level.getEntitiesOfClass(ServerPlayer.class, mob.getBoundingBox().inflate(3.2))) {
            if (skip(pl, mob)) continue;
            if (pl.hurt(level.damageSources().mobAttack(mob), dmg)) {
                pl.push(0, popY, 0);
                pl.hurtMarked = true;
            }
        }
    }

    private static void pullLash(ServerLevel level, Mob mob, LivingEntity target, ParticleOptions p, SoundEvent snd,
                                 double mult, int slowTicks) {
        if (target == null) return;
        drawLine(level, mob.getEyePosition(), target.getEyePosition(), p, 14);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), snd, SoundSource.HOSTILE, .9f, 1.0f);
        if (!skip(target, mob) && target.hurt(level.damageSources().mobAttack(mob), baseDamage(mob, mult))) {
            Vec3 pull = mob.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(0.8);
            target.push(pull.x, 0.25, pull.z);
            target.hurtMarked = true;
            if (slowTicks > 0) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 0));
        }
    }

    private static void beamAttack(ServerLevel level, Mob mob, LivingEntity target, ParticleOptions p, SoundEvent snd,
                                   double range, double mult, int slowTicks, boolean knock) {
        if (target == null) return;
        Vec3 from = mob.getEyePosition();
        Vec3 dir = target.getEyePosition().subtract(from).normalize();
        Vec3 end = from.add(dir.scale(Math.min(range, from.distanceTo(target.getEyePosition()) + 2.0)));
        drawLine(level, from, end, p, 20);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), snd, SoundSource.HOSTILE, .9f, 1.0f);
        float dmg = baseDamage(mob, mult);
        for (var pl : level.getEntitiesOfClass(ServerPlayer.class, mob.getBoundingBox().inflate(range))) {
            if (skip(pl, mob)) continue;
            Vec3 rel = pl.getEyePosition().subtract(from);
            double proj = rel.dot(dir);
            if (proj < 0 || proj > range) continue;
            double perp = rel.subtract(dir.scale(proj)).length();
            if (perp <= 1.8 && pl.hurt(level.damageSources().mobAttack(mob), dmg)) {
                if (slowTicks > 0) pl.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 1));
                if (knock) {
                    pl.push(dir.x * 1.0, 0.35, dir.z * 1.0);
                    pl.hurtMarked = true;
                }
            }
        }
    }

    private static void sniperShot(ServerLevel level, Mob mob, LivingEntity target) {
        if (target == null) return;
        drawLine(level, mob.getEyePosition(), target.getEyePosition(), ParticleTypes.CRIT, 24);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.HOSTILE, 1.0f, 1.2f);
        if (!skip(target, mob)) {
            target.hurt(level.damageSources().mobAttack(mob), baseDamage(mob, 1.6));
        }
    }

    private static void pillarTarget(ServerLevel level, Mob mob, LivingEntity target, ParticleOptions p, SoundEvent snd,
                                     double mult, double popY) {
        Vec3 at = target != null ? target.position() : mob.position();
        level.playSound(null, at.x, at.y, at.z, snd, SoundSource.HOSTILE, .9f, 1.1f);
        for (int y = 0; y < 8; y++) {
            level.sendParticles(p, at.x, at.y + y * 0.6, at.z, 6, 0.5, 0.2, 0.5, 0.03);
        }
        float dmg = baseDamage(mob, mult);
        var box = new net.minecraft.world.phys.AABB(at.x - 2.8, at.y - 1, at.z - 2.8, at.x + 2.8, at.y + 4, at.z + 2.8);
        for (var pl : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (skip(pl, mob)) continue;
            if (pl.hurt(level.damageSources().mobAttack(mob), dmg)) {
                pl.push(0, popY, 0);
                pl.hurtMarked = true;
            }
        }
    }

    private static void ringWave(ServerLevel level, Mob mob, ParticleOptions p, SoundEvent snd, double radius,
                                 double mult, double pushStr, double popY) {
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), snd, SoundSource.HOSTILE, .9f, 0.9f);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2 / 24;
            level.sendParticles(p, mob.getX() + Math.cos(a) * 1.2, mob.getY() + 0.3, mob.getZ() + Math.sin(a) * 1.2,
                    0, Math.cos(a), 0.04, Math.sin(a), 0.45);
        }
        float dmg = baseDamage(mob, mult);
        for (var pl : level.getEntitiesOfClass(ServerPlayer.class, mob.getBoundingBox().inflate(radius))) {
            if (skip(pl, mob) || pl.distanceTo(mob) > radius + 0.5) continue;
            if (pl.hurt(level.damageSources().mobAttack(mob), dmg)) {
                Vec3 push = pl.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(pushStr);
                pl.push(push.x, popY, push.z);
                pl.hurtMarked = true;
            }
        }
    }

    private static void ringDebuff(ServerLevel level, Mob mob, ParticleOptions p, SoundEvent snd, double radius,
                                   double mult, MobEffectInstance... effects) {
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), snd, SoundSource.HOSTILE, .9f, 1.0f);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2 / 24;
            level.sendParticles(p, mob.getX() + Math.cos(a) * radius * 0.6, mob.getY() + 0.4,
                    mob.getZ() + Math.sin(a) * radius * 0.6, 2, 0.2, 0.2, 0.2, 0.05);
        }
        float dmg = baseDamage(mob, mult);
        for (var pl : level.getEntitiesOfClass(ServerPlayer.class, mob.getBoundingBox().inflate(radius))) {
            if (skip(pl, mob) || pl.distanceTo(mob) > radius + 0.5) continue;
            if (pl.hurt(level.damageSources().mobAttack(mob), dmg)) {
                for (var ef : effects) pl.addEffect(new MobEffectInstance(ef));
            }
        }
    }

    private static void drawLine(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions p, int steps) {
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) Math.max(1, steps);
            level.sendParticles(p,
                    from.x + (to.x - from.x) * t,
                    from.y + (to.y - from.y) * t,
                    from.z + (to.z - from.z) * t,
                    1, 0.05, 0.05, 0.05, 0.01);
        }
    }

    private static boolean skip(LivingEntity e, Mob foe) {
        return e instanceof ServerPlayer p && (p.isSpectator() || p.isCreative() || !QuestFoes.mayFight(p, foe));
    }

    /** The default slam: hits and throws back players within SLAM_RADIUS. Particles only, no blocks change. */
    private static void slam(ServerLevel level, Mob mob) {
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, .8f, .8f);
        level.sendParticles(ParticleTypes.EXPLOSION, mob.getX(), mob.getY() + .3, mob.getZ(), 2, .4, .1, .4, 0);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2 / 24;
            level.sendParticles(ParticleTypes.CLOUD, mob.getX() + Math.cos(a), mob.getY() + .1, mob.getZ() + Math.sin(a),
                    0, Math.cos(a), .02, Math.sin(a), .45);
        }
        float dmg = baseDamage(mob, 1.5);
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
