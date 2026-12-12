package com.arcaneguilds.magic;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.behavior.BehaviorMath;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MagicRole;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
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
    private MoveDef aura;
    private long auraUntil;

    private record Cast(MoveDef move, long release, Vec3 aim) {}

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
        Vec3 center = student.getBoundingBox().getCenter();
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
        Vec3 end = demon.level().clip(new ClipContext(eye, eye.add(look.scale(move.range())),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, demon)).getLocation();
        Casting.mirrorFx(demon, move, centered ? "burst" : "strike", centered ? demon.position() : eye,
                centered ? demon.position().add(look) : end, duration,
                cone ? b.num("half_angle_deg", 35) : centered ? move.radius() : 1);
        Vec3 offset = center.subtract(eye);
        boolean area = move.radius() > 0 && (centered || move.role() == com.arcaneguilds.magic.kit.MoveRole.AOE);
        boolean hits = cone ? BehaviorMath.inCone(offset.x, offset.y, offset.z, look.x, look.y, look.z,
                move.range(), b.num("half_angle_deg", 35))
                : centered ? demon.position().distanceToSqr(student.position()) <= move.radius() * move.radius()
                : area && (b.flag("aimed_ground", false) || b.flag("aimed_lane_spot", false)
                        || b.type().equals(KnownBehaviors.RAIN) || b.type().equals(KnownBehaviors.DELAYED_BURST))
                        ? center.distanceToSqr(aim) <= move.radius() * move.radius()
                        : student.getBoundingBox().inflate(b.num("width", .45)).clip(eye, end).isPresent();
        if (!hits || !demon.hasLineOfSight(student) || Casting.wallBetween(student, eye, center)
                || SlayerPassives.mirrorSpell(school, student, move)) return;
        float role = school != null && MagicKits.role(school.id) == MagicRole.ATTACKER ? MagicRole.ATTACK_BONUS : 1f;
        float damage = (float) move.damage()
                * Stats.magicPowerMultiplier(points.get(Stat.MAGIC_POWER), Stats.config()) * role;
        if (damage > 0 && !student.hurt(demon.damageSources().indirectMagic(demon, demon), damage)) return;
        if (!student.isAlive()) return;
        Casting.applyEffects(student, b.text("effects", ""), move.id());
        int burn = b.integer("burn_ticks", 0);
        if (burn > 0) student.igniteForTicks(burn);
        int pin = Math.max(b.integer("stun_ticks", 0), b.integer("pin_ticks", 0));
        if (b.type().equals(KnownBehaviors.BIND) && b.flag("pin", true)) pin = Math.max(pin, duration);
        if (pin > 0) Casting.pin(student, now + pin, false, move);
        double knockback = b.num("knockback", 0);
        if (knockback > 0) student.knockback(knockback, -look.x, -look.z);
    }
}
