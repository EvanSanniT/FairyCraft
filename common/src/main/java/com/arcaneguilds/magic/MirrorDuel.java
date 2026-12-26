package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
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
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A duel-local snapshot. Reflected casts only resolve against the student or the demon itself. */
final class MirrorDuel {
    /**
     * Evan (Dec 12): the Mirror Demon is your father. At half health its mask cracks (one short line) and it casts
     * faster; beaten once, it turns Ice Devil Slayer and fights again with that kit at this share of its health.
     */
    static final double CRACK_AT = 0.5, DEVIL_HEALTH = 0.75, CRACKED_GAP = 0.6, CRACKED_WINDUP = 0.7;
    /** Ticks after the student's movement tap before the demon answers with the same tap. */
    static final int TAP_ECHO_TICKS = 8;
    static final List<String> DEVIL_MOVES = List.of("arcaneguilds:ice_devils_zeroth_long_sword",
            "arcaneguilds:ice_devils_rage", "arcaneguilds:ice_devils_zeroth_destruction_fist",
            "arcaneguilds:glittering_ice");
    private static final net.minecraft.resources.ResourceLocation TRAVEL_SPEED =
            com.arcaneguilds.core.ArcaneGuilds.id("mirror_travel_speed"),
            SCALE = com.arcaneguilds.core.ArcaneGuilds.id("mirror_scale");

    private School school;
    private final boolean reflecting;
    private final MageRank rank;
    private List<MoveDef> moves;
    private boolean cracked, devil;
    /** The student's full form and held movement form the demon is copying (null: none). */
    private MoveDef form;
    private TravelModes.Mode travel;
    private TravelModes.Mode tap;
    private long tapAt;
    private final EnumMap<Stat, Integer> points = new EnumMap<>(Stat.class);
    private final Map<String, Long> readyAt = new HashMap<>();
    private double mana;
    private int nextSlot;
    private long nextCast;
    private Cast cast;
    private final List<Shot> shots = new ArrayList<>();
    private MoveDef aura;
    private long auraUntil;
    private final int prestige;

    private record Cast(MoveDef move, long release, Vec3 aim) {}
    private record Shot(MoveDef move, Vec3 start, Vec3 end, double speed, long release) {}

    MirrorDuel(LostTeacher demon, ServerPlayer student) {
        this(demon, student, null);
    }

    /** A teacher can use its own elemental starters through the same duel casting path. */
    MirrorDuel(LostTeacher demon, ServerPlayer student, School taught) {
        var data = PlayerStore.INSTANCE.magic(student);
        reflecting = taught == null;
        school = reflecting ? data.school : taught;
        prestige = reflecting ? data.prestige() : 0;
        MageRank current = data.rank();
        rank = !reflecting || current == MageRank.S ? current : MageRank.values()[current.ordinal() + 1];
        var config = Stats.config();
        var studentAuto = Stats.allocateFor(data.level(), school, config);
        var promotedAuto = Stats.allocateFor(Math.max(rank.minLevel, data.level()), school, config);
        for (Stat stat : Stat.values()) {
            int old = data.stat(stat);
            points.put(stat, !reflecting ? studentAuto.get(stat) : current == MageRank.S ? (int) Math.round(old * 1.1)
                    : old + Math.max(0, promotedAuto.get(stat) - studentAuto.get(stat)));
        }
        moves = reflecting ? bar(student) : taught.starterDefs();
        mana = maxMana();
        if (!reflecting) return;
        demon.getAttribute(Attributes.MAX_HEALTH).setBaseValue(
                data.hasChosen() ? Stats.maxHealth(points::get, prestige, Power.config(), config) : 20);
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

    boolean cracked() {
        return cracked;
    }

    boolean devil() {
        return devil;
    }

    School school() {
        return school;
    }

    private static List<MoveDef> bar(ServerPlayer student) {
        var data = PlayerStore.INSTANCE.magic(student);
        var bar = new ArrayList<MoveDef>();
        for (int slot = 1; slot <= LoadoutRules.slots(data); slot++) {
            var move = Casting.slotDef(student, data, slot);
            if (move != null) bar.add(move);
        }
        return List.copyOf(bar);
    }

    /**
     * Copies the student's full form (its look, its size and its own loadout) and held movement form (its look and
     * speed) as they change. Taps are answered by {@link #echoTap}. The Devil Slayer phase copies nothing.
     */
    private void mirrorForms(LostTeacher demon, ServerPlayer student) {
        if (devil) return;
        MoveDef held = Casting.heldForm(student);
        if (held != form) {
            Vec3 at = demon.position(), ahead = at.add(demon.getLookAngle());
            if (form != null) Casting.mirrorFx(demon, form, "end", at, ahead, 1, 1);
            form = held;
            setScale(demon, held == null ? 1 : held.behavior().num("scale", 1));
            if (held != null) Casting.mirrorFx(demon, held, "form", at, ahead, 24000, 1);
            moves = bar(student);
            nextSlot = 0;
        }
        TravelModes.Mode mode = TravelModes.activeMode(student);
        if (mode != travel) {
            travel = mode;
            var data = PlayerStore.INSTANCE.magic(student);
            ModNetwork.broadcastTravel(demon, mode == null ? "" : TravelModes.look(data.schoolId(), mode));
            setTravelSpeed(demon, mode == null ? 0 : travelSpeed(mode, TravelModes.growth(student)));
            if (form == null) setScale(demon, mode != null && mode.kind() == TravelModes.Kind.GIANT
                    ? TravelModes.lerp(TravelModes.GIANT_START, TravelModes.GIANT_FULL, TravelModes.growth(student)) : 1);
        }
    }

    /** The run speed bonus a held movement form gives (the same numbers {@code TravelModes} gives the student). */
    static double travelSpeed(TravelModes.Mode mode, double growth) {
        return switch (mode.kind()) {
            case RUN, SURF -> mode.distance(growth);
            case RIDE -> TravelModes.lerp(TravelModes.RIDE_START, TravelModes.RIDE_FULL, growth);
            case GIANT -> TravelModes.lerp(TravelModes.GIANT_SPEED_START, TravelModes.GIANT_SPEED, growth);
            default -> 0;
        };
    }

    private static void setTravelSpeed(LostTeacher demon, double bonus) {
        var speed = demon.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(TRAVEL_SPEED);
        if (bonus > 0) speed.addTransientModifier(new AttributeModifier(TRAVEL_SPEED, bonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void setScale(LostTeacher demon, double scale) {
        var attr = demon.getAttribute(Attributes.SCALE);
        if (attr == null) return;
        attr.removeModifier(SCALE);
        if (Math.abs(scale - 1) > 1e-3) attr.addTransientModifier(new AttributeModifier(SCALE, scale - 1,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    /** The student tapped a movement form: the demon answers with the same tap a moment later. */
    void echoTap(TravelModes.Mode mode, long now) {
        if (devil || mode == null || mode.kind().held()) return;
        tap = mode;
        tapAt = now + TAP_ECHO_TICKS;
    }

    /**
     * The answering tap: toward the student from afar, sideways when close (dodging like you would). Stops short of
     * blocks and magic walls; never changes terrain.
     */
    private void tapNow(LostTeacher demon, ServerPlayer student) {
        var mode = tap;
        tap = null;
        Vec3 from = demon.position();
        Vec3 toStudent = student.position().subtract(from);
        Vec3 flat = new Vec3(toStudent.x, 0, toStudent.z);
        if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
        flat = flat.normalize();
        Vec3 dir = flat.lengthSqr() > 0 && toStudent.horizontalDistanceSqr() > 36 ? flat
                : new Vec3(-flat.z, 0, flat.x).scale(demon.getRandom().nextBoolean() ? 1 : -1);
        Vec3 to = from;
        int steps = (int) Math.round(mode.distance(TravelModes.growth(student)) / 0.25);
        for (int i = 1; i <= steps; i++) {
            Vec3 step = dir.scale(i * 0.25);
            if (!demon.level().noCollision(demon, demon.getBoundingBox().move(step))
                    || Casting.mirrorClip(demon, demon.getEyePosition(), demon.getEyePosition().add(step))
                            .distanceToSqr(demon.getEyePosition().add(step)) > .01) break;
            to = from.add(step);
        }
        if (to.distanceTo(from) < .5) return;
        if (mode.kind() == TravelModes.Kind.THRUST) {
            Vec3 v = dir.scale(to.distanceTo(from) * TravelModes.THRUST_PER_BLOCK);
            demon.setDeltaMovement(v.x, Math.max(demon.getDeltaMovement().y, 0) + TravelModes.lift(mode), v.z);
            demon.hurtMarked = true;
        } else {
            demon.teleportTo(to.x, to.y, to.z);
        }
        demon.resetFallDistance();
        ModNetwork.broadcastTravelTap(demon, TravelModes.look(PlayerStore.INSTANCE.magic(student).schoolId(), mode), from, to);
    }

    /** Evan (Dec 12): at half health the mask cracks: one line from your father, then faster casts. */
    private void crack(LostTeacher demon, ServerPlayer student) {
        cracked = true;
        demon.setMirrorPhase(1);
        demon.level().playSound(null, demon.getX(), demon.getY(), demon.getZ(),
                net.minecraft.sounds.SoundEvents.GLASS_BREAK, net.minecraft.sounds.SoundSource.HOSTILE, 1.2f, .6f);
        student.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "lost.arcaneguilds.trial.mirror_crack", demon.getDisplayName()), false);
    }

    /**
     * Evan (Dec 12): beat him once and he turns Ice Devil Slayer on the spot (black marks, a burst of ice) and
     * fights with that kit; he copies none of your forms any more. The caller refills his health.
     */
    void becomeDevil(LostTeacher demon, ServerPlayer student) {
        devil = true;
        cracked = true;
        Vec3 at = demon.position(), ahead = at.add(demon.getLookAngle());
        if (form != null) Casting.mirrorFx(demon, form, "end", at, ahead, 1, 1);
        if (travel != null) ModNetwork.broadcastTravel(demon, "");
        form = null;
        travel = null;
        tap = null;
        setTravelSpeed(demon, 0);
        setScale(demon, 1);
        cast = null;
        shots.clear();
        aura = null;
        school = School.ICE_DEVIL_SLAYER;
        var kit = new ArrayList<MoveDef>();
        for (String id : DEVIL_MOVES) {
            var move = MagicKits.def(id);
            if (move != null) kit.add(move);
        }
        moves = List.copyOf(kit);
        nextSlot = 0;
        mana = maxMana();
        demon.setMirrorPhase(2);
        var burst = MagicKits.def("arcaneguilds:glittering_ice");
        if (burst != null) Casting.mirrorFx(demon, burst, "strike", at, ahead, 16, 4);
        demon.level().playSound(null, demon.getX(), demon.getY(), demon.getZ(),
                net.minecraft.sounds.SoundEvents.WARDEN_ROAR, net.minecraft.sounds.SoundSource.HOSTILE, 1.4f, 1.3f);
        student.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "lost.arcaneguilds.trial.mirror_devil", demon.getDisplayName()), false);
    }

    /** The duel ended: drop every copied look and modifier. */
    void end(LostTeacher demon) {
        Vec3 at = demon.position(), ahead = at.add(demon.getLookAngle());
        if (form != null) Casting.mirrorFx(demon, form, "end", at, ahead, 1, 1);
        if (travel != null) ModNetwork.broadcastTravel(demon, "");
        form = null;
        travel = null;
        setTravelSpeed(demon, 0);
        setScale(demon, 1);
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
        if (reflecting) {
            if (!cracked && demon.getHealth() <= demon.getMaxHealth() * CRACK_AT) crack(demon, student);
            mirrorForms(demon, student);
        }
        if (tap != null && now >= tapAt && !Casting.isPinned(demon)) tapNow(demon, student);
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
            int windup = Stats.windupTicks(move.windupTicks(), points.get(Stat.FOCUS), points.get(Stat.SPEED),
                    school == null ? null : school.id, Stats.config());
            if (cracked) windup = (int) Math.round(windup * CRACKED_WINDUP);
            nextSlot = (slot + 1) % moves.size();
            Vec3 eye = demon.getEyePosition();
            Vec3 aim = student.getBoundingBox().getCenter();
            cast = new Cast(move, now + Math.max(1, windup), aim);
            Casting.mirrorFx(demon, move, "tell", eye, aim, windup, 1);
            return;
        }
    }

    private boolean canCast(LostTeacher demon, ServerPlayer student, MoveDef move) {
        var behavior = move.behavior();
        if (behavior.integer("memory_ticks", 0) > 0 || behavior.flag("break_guard", false)
                || behavior.num("slow_fraction", 0) > 0
                || (move.school().equals(School.ARC_OF_TIME.id) && behavior.type().equals(KnownBehaviors.DELAYED_BURST))
                || behavior.text("kind", "").equals("sentinel")) return false;
        if (behavior.type().equals(KnownBehaviors.AURA)) {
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
        int gap = Math.max(16, move.cooldownTicks());
        nextCast = now + (cracked ? Math.round(gap * CRACKED_GAP) : gap);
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
        float damage = SlayerPassives.mirrorDamage(school, student, (float) move.damage()
                * com.arcaneguilds.magic.progress.StatPower.spell(points::get, 0,
                        school == null ? null : school.id, Stats.config()) * role);
        if (damage > 0) {
            if (!student.hurt(demon.damageSources().indirectMagic(demon, demon), damage)) return;
            PowerUps.ateSpell(demon, school, student, move);
            Casting.rememberEnemyMove(student, move, now);
        }
        if (!student.isAlive()) return;
        Casting.applyEffects(student, b.text("effects", ""), move.id());
        int slow = b.integer("slow_ticks", 0);
        if (slow > 0) {
            SlowBreak.slow(student, slow, b.integer("slow_amp", 0), demon);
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
