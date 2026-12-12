package com.arcaneguilds.magic;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.behavior.BehaviorMath;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MagicRole;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A duel-local snapshot. Reflected casts only resolve against the student or the demon itself. */
final class MirrorDuel {
    private final School school;
    private final MageRank rank;
    private final List<MoveDef> moves;
    private final EnumMap<Stat, Integer> points = new EnumMap<>(Stat.class);
    private final Map<String, Long> readyAt = new HashMap<>();
    private double mana;
    private int nextSlot;
    private long nextCast;
    private Cast cast;
    private final List<Shot> shots = new ArrayList<>();
    private MoveDef aura;
    private long auraUntil;

    private record Cast(MoveDef move, long release, Vec3 aim) {}
    private record Shot(MoveDef move, Vec3 start, Vec3 end, double speed, long release) {}

    MirrorDuel(LostTeacher demon, ServerPlayer student) {
        var data = PlayerStore.INSTANCE.magic(student);
        school = data.school;
        MageRank current = data.rank();
        rank = current == MageRank.S ? current : MageRank.values()[current.ordinal() + 1];
        var config = Stats.config();
        var studentAuto = Stats.allocateFor(data.level(), school, config);
        var promotedAuto = Stats.allocateFor(Math.max(rank.minLevel, data.level()), school, config);
        for (Stat stat : Stat.values()) {
            int old = data.stat(stat);
            points.put(stat, current == MageRank.S ? (int) Math.round(old * 1.1)
                    : old + Math.max(0, promotedAuto.get(stat) - studentAuto.get(stat)));
        }
        var bar = new ArrayList<MoveDef>();
        for (int slot = 1; slot <= LoadoutRules.slots(data); slot++) {
            var move = Casting.slotDef(student, data, slot);
            if (move != null) bar.add(move);
        }
        moves = List.copyOf(bar);
        mana = maxMana();
        demon.getAttribute(Attributes.MAX_HEALTH).setBaseValue(
                Stats.maxHealth(data.hasChosen(), points.get(Stat.HEALTH), Power.config(), config));
        demon.setHealth(demon.getMaxHealth());
        demon.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(
                4 * Stats.strengthMultiplier(points.get(Stat.STRENGTH), config));
        demon.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(
                .28 * (1 + Stats.speedBonus(points.get(Stat.SPEED), config)));
    }

    private float maxMana() {
        return Stats.maxMana(school != null, points.get(Stat.ETHERNANO), Power.config(), Stats.config());
    }

    MageRank rank() {
        return rank;
    }

    float reduceDamage(float amount, long now) {
        double reduction = Stats.defenseReduction(points.get(Stat.DEFENSE), Stats.config());
        if (aura != null && now < auraUntil) {
            amount *= 1 - Math.clamp(aura.behavior().flt("damage_reduction", 0), 0, 1);
        }
        if (school != null && MagicKits.role(school.id) == MagicRole.TANK) amount *= MagicRole.TANK_TAKEN;
        return amount * (float) (1 - reduction);
    }

    void tick(LostTeacher demon, ServerPlayer student) {
        // Refill continuously so a long duel reflects Focus and Ethernano as well as offensive stats.
        long now = student.server.overworld().getGameTime();
        mana = Math.min(maxMana(), mana + .12 * Stats.regenMultiplier(points.get(Stat.FOCUS), Stats.config()));
        shots.removeIf(shot -> advanceShot(demon, student, shot, now));
        if (!student.isAlive()) return;
        if (Casting.isPinned(demon)) {
            cast = null;
            return;
        }
        if (cast != null) {
            if (now >= cast.release()) {
                cast(demon, student, cast.move(), cast.aim(), now);
                cast = null;
            }
            return;
        }
        if (now < nextCast) return;
        for (int offset = 0; offset < moves.size(); offset++) {
            int slot = (nextSlot + offset) % moves.size();
            var move = moves.get(slot);
            if (move.cost() > mana || now < readyAt.getOrDefault(move.id(), 0L)
                    || !canCast(demon, student, move)) continue;
            int windup = Stats.windupTicks(move.windupTicks(), points.get(Stat.FOCUS), Stats.config());
            nextSlot = (slot + 1) % moves.size();
            Vec3 eye = demon.getEyePosition();
            Vec3 aim = student.getBoundingBox().getCenter();
            cast = new Cast(move, now + Math.max(1, windup), aim);
            Casting.mirrorFx(demon, move, "tell", eye, aim, windup, 1);
            return;
        }
    }

    private boolean canCast(LostTeacher demon, ServerPlayer student, MoveDef move) {
        if (move.behavior().type().equals(KnownBehaviors.AURA)) {
            return move.behavior().num("damage_reduction", 0) > 0
                    || move.behavior().num("heal_hp", 0) > 0 && !move.behavior().flag("ally_only", false)
                    && demon.getHealth() < demon.getMaxHealth();
        }
        if (move.damage() <= 0 && move.behavior().text("effects", "").isBlank()) return false;
        double reach = move.range() > 0 ? move.range() : move.radius();
        return demon.getEyePosition().distanceToSqr(student.getBoundingBox().getCenter()) <= reach * reach
                && demon.hasLineOfSight(student);
    }

    private void cast(LostTeacher demon, ServerPlayer student, MoveDef move, Vec3 aim, long now) {
        var b = move.behavior();
        mana -= move.cost();
        readyAt.put(move.id(), now + move.cooldownTicks());
        nextCast = now + Math.max(16, move.cooldownTicks());
        Vec3 eye = demon.getEyePosition();
        Vec3 look = aim.subtract(eye).normalize();
        demon.lookAt(student, 180, 180);
        int duration = b.integer("duration_ticks", 12);
        if (b.type().equals(KnownBehaviors.AURA)) {
            aura = move;
            auraUntil = now + duration;
            demon.heal(b.flt("heal_hp", 0));
            Casting.applyEffects(demon, b.text("self_effects", ""));
            Casting.mirrorFx(demon, move, "aura", demon.position(), demon.position().add(look), duration, 1);
            return;
        }

        boolean cone = b.type().equals(KnownBehaviors.CONE);
        boolean centered = move.range() <= 0 || b.flag("centered_on_caster", false);
        Vec3 end = Casting.mirrorClip(demon, eye, eye.add(look.scale(move.range())));
        boolean travels = b.type().equals(KnownBehaviors.PROJECTILE)
                || b.type().equals(KnownBehaviors.LANE) && b.text("kind", "shot").equals("shot");
        if (travels) {
            double speed = Math.max(.1, b.num("speed", 2));
            duration = Math.max(1, (int) Math.ceil(eye.distanceTo(end) / speed));
            shots.add(new Shot(move, eye, end, speed, now));
        }
        Casting.mirrorFx(demon, move, "strike", centered ? demon.position() : eye,
                centered ? demon.position().add(look) : end, duration,
                cone ? b.num("half_angle_deg", 35) : centered ? move.radius() : 1);
        if (!travels && hits(demon, student, move, aim, eye, look, end)) land(demon, student, move, now);
    }

    private boolean hits(LostTeacher demon, ServerPlayer student, MoveDef move, Vec3 aim,
                         Vec3 eye, Vec3 look, Vec3 end) {
        var b = move.behavior();
        Vec3 center = student.getBoundingBox().getCenter();
        if (Casting.mirrorClip(demon, eye, center).distanceToSqr(center) > .01) return false;
        if (b.type().equals(KnownBehaviors.CONE)) {
            Vec3 offset = center.subtract(eye);
            return BehaviorMath.inCone(offset.x, offset.y, offset.z, look.x, look.y, look.z,
                    move.range(), b.num("half_angle_deg", 35));
        }
        double radius = move.radius();
        if (move.range() <= 0 || b.flag("centered_on_caster", false)) {
            return demon.position().distanceToSqr(student.position()) <= radius * radius;
        }
        if (radius > 0 && move.role() == MoveRole.AOE
                && (b.flag("aimed_ground", false) || b.flag("aimed_lane_spot", false)
                    || b.type().equals(KnownBehaviors.RAIN) || b.type().equals(KnownBehaviors.DELAYED_BURST))) {
            return center.distanceToSqr(aim) <= radius * radius;
        }
        return crosses(student, move, eye, end);
    }

    private boolean crosses(ServerPlayer student, MoveDef move, Vec3 from, Vec3 to) {
        var box = student.getBoundingBox().inflate(move.behavior().num("width", .45));
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    private boolean advanceShot(LostTeacher demon, ServerPlayer student, Shot shot, long now) {
        double length = shot.start().distanceTo(shot.end());
        if (length < .01 || !student.isAlive()) return true;
        double next = (now - shot.release()) * shot.speed() / length;
        Vec3 from = shot.start().lerp(shot.end(), Math.max(0, next - shot.speed() / length));
        Vec3 to = shot.start().lerp(shot.end(), Math.min(1, next));
        Vec3 end = Casting.mirrorClip(demon, from, to);
        if (crosses(student, shot.move(), from, end)) {
            land(demon, student, shot.move(), now);
            return true;
        }
        return next >= 1 || to.distanceToSqr(end) > .01;
    }

    private void land(LostTeacher demon, ServerPlayer student, MoveDef move, long now) {
        if (SlayerPassives.mirrorSpell(school, student, move)) return;
        var b = move.behavior();
        float role = school != null && MagicKits.role(school.id) == MagicRole.ATTACKER ? MagicRole.ATTACK_BONUS : 1f;
        float damage = (float) move.damage()
                * Stats.magicPowerMultiplier(points.get(Stat.MAGIC_POWER), Stats.config()) * role;
        if (damage > 0 && !student.hurt(demon.damageSources().indirectMagic(demon, demon), damage)) return;
        if (!student.isAlive()) return;
        Casting.applyEffects(student, b.text("effects", ""), move.id());
        int slow = b.integer("slow_ticks", 0);
        if (slow > 0) {
            student.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow,
                    b.integer("slow_amp", 0)), demon);
        }
        int burn = b.integer("burn_ticks", 0);
        if (burn > 0) student.igniteForTicks(burn);
        int pin = Math.max(b.integer("stun_ticks", 0), b.integer("pin_ticks", 0));
        if (b.type().equals(KnownBehaviors.BIND) && b.flag("pin", true)) pin = Math.max(pin, b.integer("duration_ticks", 12));
        if (pin > 0) Casting.pin(student, now + pin, false, move);
        double knockback = b.num("knockback", 0);
        if (knockback > 0) student.knockback(knockback, demon.getX() - student.getX(), demon.getZ() - student.getZ());
        Vec3 impact = student.getBoundingBox().getCenter();
        Casting.mirrorFx(demon, move, "hit", impact, impact, 1, 1);
    }
}
