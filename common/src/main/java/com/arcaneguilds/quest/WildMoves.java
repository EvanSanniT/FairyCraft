package com.arcaneguilds.quest;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * How the twelve newer monsters fight, one class each. What they share: a heavy blow is shown before it lands and goes
 * where it was shown, so it can be dodged; none of them breaks a block or takes an item. {@link WildBeast} holds the
 * body and asks its move what a hit does to it ({@link Move#taken}).
 */
final class WildMoves {
    private WildMoves() {}

    /** A Bramble Stag minds the trees round it. */
    static void init() {
        BlockEvent.BREAK.register((level, pos, state, p, xp) -> {
            if (p != null && !p.isCreative() && level instanceof ServerLevel && state.is(BlockTags.LOGS))
                for (var b : level.getEntitiesOfClass(WildBeast.class, new AABB(pos).inflate(14), b -> b.kind == WildBeast.Kind.BRAMBLE_STAG && b.getTarget() == null)) b.setTarget(p);
            return EventResult.pass();
        });
    }

    /** The move of a kind, or null for the older beasts, whose moves are in {@link WildBeast}. */
    static @Nullable Move of(WildBeast b) {
        return switch (b.kind) {
            case POWDER_IMP -> new Fuse(b);
            case HOLLOW_MAIL -> new Shield(b);
            case BONE_PIPER -> new Tune(b);
            case LANTERN_LURKER -> new Ambush(b);
            case PRISM_SPINNER -> new Prism(b);
            case RUNE_SENTRY -> new Lanes(b);
            case CINDER_WRAITH -> new Coals(b);
            case FROST_MOTH -> new Frost(b);
            case DUST_DJINN -> new Sand(b);
            case BRAMBLE_STAG -> new Grove(b);
            case MANA_LEECH -> new Leech(b);
            case VEIL_STRIDER -> new Veil(b);
            default -> null;
        };
    }

    abstract static class Move extends Goal {
        final WildBeast b;
        int clock, next;

        Move(WildBeast b) {
            this.b = b;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        /** Whether this is all it does. Otherwise it also walks up to people and strikes them like any beast. */
        boolean whole() {
            return false;
        }

        /** Whether it goes for people by itself. */
        boolean hunts(LivingEntity who) {
            return true;
        }

        /** What is left of a hit, which may also upset its plans. {@code element}: of the spell, or "". */
        float taken(DamageSource source, String element, float amount) {
            return amount;
        }

        void died(DamageSource source, String element) {}

        /** It struck somebody in the ordinary way. */
        void struck() {}

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean canUse() {
            return whole();
        }

        @Override
        public boolean canContinueToUse() {
            return whole();
        }

        // ---- what they have in common ----

        final @Nullable LivingEntity prey() {
            var t = b.getTarget();
            return t != null && t.isAlive() ? t : null;
        }

        final boolean prey(double near, double far) {
            var t = prey();
            return t != null && b.tickCount >= next && b.distanceTo(t) >= near && b.distanceTo(t) < far && Math.abs(t.getY() - b.getY()) < 5 && b.hasLineOfSight(t);
        }

        final ServerLevel level() {
            return (ServerLevel) b.level();
        }

        final void rest(int ticks, int more) {
            next = b.tickCount + ticks + b.getRandom().nextInt(more);
        }

        final void show(ParticleOptions what, Vec3 at, int n, double wide, double fast) {
            level().sendParticles(what, at.x, at.y, at.z, n, wide, wide * .5, wide, fast);
        }

        /** The edge of where a blow will land. */
        final void ring(ParticleOptions what, Vec3 at, double r) {
            int n = Mth.clamp((int) (r * 7), 10, 40);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                level().sendParticles(what, at.x + Math.cos(a) * r, at.y + .1, at.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }

        final void line(ParticleOptions what, Vec3 from, Vec3 to, double every) {
            double far = from.distanceTo(to);
            for (double d = 0; d <= far; d += every) {
                var p = from.lerp(to, far == 0 ? 0 : d / far);
                level().sendParticles(what, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }

        /** As far as the first wall. */
        final Vec3 until(Vec3 from, Vec3 way, double far) {
            return level().clip(new ClipContext(from, from.add(way.normalize().scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, b)).getLocation();
        }

        /** Strikes along a line {@code wide} to each side, and says who was hit. */
        final List<LivingEntity> along(Vec3 from, Vec3 to, double wide, float times, boolean magic) {
            var hit = new ArrayList<LivingEntity>();
            for (var e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(wide), e -> e.isAlive() && (e instanceof Player || e == b.getTarget())))
                if (e.getBoundingBox().inflate(wide).clip(from, to).isPresent() || e.getBoundingBox().inflate(wide).contains(from))
                    if (e.hurt(magic ? b.damageSources().indirectMagic(b, b) : b.damageSources().mobAttack(b), b.power() * times)) hit.add(e);
            return hit;
        }

        final List<LivingEntity> round(Vec3 at, double r, float times, double push) {
            var out = new ArrayList<LivingEntity>();
            for (var e : level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, 2, r), e -> e.distanceToSqr(at.x, e.getY(), at.z) > r * r)) out.add(e);
            int before = out.size();
            b.strike(new AABB(at, at).inflate(r, 2, r), times, push, out);
            return out.subList(before, out.size());
        }

        final void give(LivingEntity e, net.minecraft.core.Holder<MobEffect> what, int ticks, int strength) {
            e.addEffect(new MobEffectInstance(what, ticks, strength), b);
        }

        /** Can't walk off for a moment. */
        final void hold(LivingEntity e, int ticks) {
            give(e, MobEffects.MOVEMENT_SLOWDOWN, ticks, 6);
        }

        final void sound(SoundEvent what, float loud, float pitch) {
            b.playSound(what, loud, pitch);
        }

        final Vec3 flat(Vec3 to) {
            var v = to.subtract(b.position()).multiply(1, 0, 1);
            return v.lengthSqr() < 1e-4 ? b.getLookAngle().multiply(1, 0, 1).normalize() : v.normalize();
        }

        /** Keeps about this far from somebody. */
        final void keep(LivingEntity t, double near, double far, double fast) {
            double d = b.distanceTo(t);
            if (d < near) {
                if (b.getNavigation().isDone() || b.tickCount % 20 == 0) {
                    var away = b.position().add(flat(t.position()).scale(-7));
                    b.getNavigation().moveTo(away.x, away.y, away.z, fast);
                }
            } else if (d > far || !b.hasLineOfSight(t)) {
                if (b.tickCount % 10 == 0) b.getNavigation().moveTo(t, fast);
            } else b.getNavigation().stop();
            b.getLookControl().setLookAt(t, 30, 30);
        }

        /** Walks about when there is nobody to fight. */
        final void stroll() {
            if (b.getNavigation().isDone() && b.getRandom().nextInt(120) == 0) {
                var to = net.minecraft.world.entity.ai.util.LandRandomPos.getPos(b, 9, 5);
                if (to != null) b.getNavigation().moveTo(to.x, to.y, to.z, .75);
            }
        }

        final void hover(Vec3 to, double fast, double ease) {
            var way = to.subtract(b.position());
            var v = b.getDeltaMovement().lerp(way.lengthSqr() < .01 ? Vec3.ZERO : way.normalize().scale(Math.min(fast, way.length() * .15)), ease);
            if (b.horizontalCollision) v = v.add(0, .1, 0);
            b.setDeltaMovement(v);
        }

        /** The ground under a place, at most a few blocks down. */
        final Vec3 floor(Vec3 at) {
            var hit = level().clip(new ClipContext(at.add(0, 1.2, 0), at.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, b));
            return hit.getLocation();
        }

        final boolean from(DamageSource source, double angle) {
            var at = source.getSourcePosition();
            return at != null && flat(at).dot(Vec3.directionFromRotation(0, b.yBodyRot)) > angle;
        }
    }

    /** A move that is used now and then and lasts {@link #length} ticks. */
    private abstract static class Blow extends Move {
        final int length;

        Blow(WildBeast b, int length) {
            super(b);
            this.length = length;
        }

        @Override
        public boolean canContinueToUse() {
            return clock < length;
        }

        @Override
        public void start() {
            clock = 0;
            b.getNavigation().stop();
            b.mode(WildBeast.GATHER);
        }

        @Override
        public void stop() {
            b.mode(WildBeast.CALM);
        }
    }

    /** Powder Imp: squats beside you and lights its keg. A spell of water or ice, or a soaking, puts the fuse out. */
    private static final class Fuse extends Blow {
        private static final int LIT = 30;
        private boolean out;

        Fuse(WildBeast b) {
            super(b, LIT + 50);
        }

        private double reach() {
            return 2.6 + b.getScale() * .8;
        }

        @Override
        public boolean canUse() {
            return prey(0, reach() * .8) && !b.isInWaterRainOrBubble();
        }

        @Override
        public void start() {
            super.start();
            out = false;
            sound(SoundEvents.TNT_PRIMED, 1, 1.2f);
        }

        @Override
        public void stop() {
            super.stop();
            rest(70, 50);
        }

        @Override
        public void tick() {
            clock++;
            if (clock >= LIT && !out) {
                out = true;
                b.mode(WildBeast.SPENT);                                    // sits there, singed
                blast();
                round(b.position(), reach(), 2.2f, 1.7);
            }
            if (out) return;
            if (b.isInWaterRainOrBubble()) douse();
            show(ParticleTypes.SMOKE, b.position().add(0, b.getBbHeight() * .9, 0), 1, .1, .01);
            if (clock % 4 == 0) {
                ring(ParticleTypes.FLAME, b.position(), reach());
                sound(SoundEvents.FIRECHARGE_USE, .25f, 1.4f + clock * .02f);
            }
        }

        private void blast() {
            show(ParticleTypes.EXPLOSION, b.position().add(0, .6, 0), 5, 1.2, 0);
            show(ParticleTypes.LARGE_SMOKE, b.position().add(0, .6, 0), 24, 1.2, .05);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1.3f);
        }

        private void douse() {
            out = true;
            b.mode(WildBeast.SPENT);
            show(ParticleTypes.CLOUD, b.position().add(0, .8, 0), 10, .3, .02);
            sound(SoundEvents.FIRE_EXTINGUISH, .8f, 1.2f);
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            if (b.mode() == WildBeast.GATHER && !out && (element.equals("water") || element.equals("ice"))) douse();
            return amount;
        }

        /** Fire on the powder: it goes off among its friends. */
        @Override
        void died(DamageSource source, String element) {
            if (!element.equals("fire")) return;
            blast();
            for (var m : level().getEntitiesOfClass(Monster.class, b.getBoundingBox().inflate(reach()), m -> m != b && m.isAlive() && WildMobs.wild(m)))
                if (m.hurt(source.getEntity() instanceof Player p ? b.damageSources().playerAttack(p) : b.damageSources().magic(), 8)) m.knockback(1, b.getX() - m.getX(), b.getZ() - m.getZ());
        }
    }

    /** Hollow Mail: a tower shield that no spell passes from the front, and after two strokes one overhead along a marked line. Then the sword is stuck and the shield down. */
    private static final class Shield extends Blow {
        private static final int WIND_UP = 26, STUCK = 40;
        private int strokes;
        private Vec3 way = Vec3.ZERO;

        Shield(WildBeast b) {
            super(b, WIND_UP + STUCK);
        }

        private double reach() {
            return 3.6 + b.getScale() * 1.6;
        }

        @Override
        void struck() {
            strokes++;
        }

        @Override
        public boolean canUse() {
            return (strokes >= 2 || b.tickCount > next + 120) && prey(0, reach() * .85) && b.onGround();
        }

        @Override
        public void start() {
            super.start();
            strokes = 0;
            way = flat(prey().position());
            sound(SoundEvents.ANVIL_USE, .6f, .6f);
        }

        @Override
        public void stop() {
            super.stop();
            rest(40, 30);
        }

        @Override
        public void tick() {
            clock++;
            if (clock > WIND_UP) return;
            b.face(way);
            var from = b.position().add(0, .15, 0);
            var to = from.add(way.scale(reach()));
            if (clock % 4 == 0) line(ParticleTypes.CRIT, from, to, .35);
            if (clock < WIND_UP) return;
            b.mode(WildBeast.SPENT);
            for (var e : along(from.add(0, .5, 0), to.add(0, .5, 0), .7, 1.8f, false)) e.knockback(.8, -way.x, -way.z);
            line(new BlockParticleOption(ParticleTypes.BLOCK, b.getBlockStateOn().isAir() ? Blocks.STONE.defaultBlockState() : b.getBlockStateOn()), from, to, .15);
            sound(SoundEvents.ANVIL_LAND, .7f, .7f);
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            if (source.isDirect() && element.isEmpty() || b.mode() == WildBeast.SPENT || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !from(source, .25)) return amount;
            sound(SoundEvents.SHIELD_BLOCK, 1, .8f);
            show(ParticleTypes.CRIT, b.position().add(b.getLookAngle().scale(.8)).add(0, 1.2, 0), 8, .3, .1);
            return 0;
        }
    }

    /** Bone Piper: keeps back and plays, and the other monsters near it are quicker and stronger for it. Any hit breaks the tune. */
    private static final class Tune extends Move {
        private static final double HEARD = 10;
        private int broken;

        Tune(WildBeast b) {
            super(b);
        }

        @Override
        boolean whole() {
            return true;
        }

        private List<Monster> band() {
            return level().getEntitiesOfClass(Monster.class, b.getBoundingBox().inflate(HEARD), m -> m != b && m.isAlive() && WildMobs.wild(m) && !(m instanceof WildBeast w && w.kind == b.kind));
        }

        @Override
        public void tick() {
            clock++;
            var t = prey();
            if (broken > 0) broken--;
            if (t == null) {
                b.mode(WildBeast.CALM);
                stroll();
                return;
            }
            var band = clock % 10 == 0 || b.mode() == WildBeast.GATHER ? band() : List.<Monster>of();
            if (broken > 0 || band.isEmpty()) {                             // nobody to play for: the pipe makes a fair club
                if (broken <= 0 && clock % 10 != 0) return;
                b.mode(broken > 0 ? WildBeast.SPENT : WildBeast.CALM);
                if (broken > 0) keep(t, 7, 14, 1.15);
                else {
                    b.getNavigation().moveTo(t, 1.1);
                    b.getLookControl().setLookAt(t, 30, 30);
                    if (b.isWithinMeleeAttackRange(t) && b.hasLineOfSight(t)) {
                        b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                        b.doHurtTarget(t);
                    }
                }
                return;
            }
            b.mode(WildBeast.GATHER);
            keep(t, 8, 16, 1);
            if (clock % 7 == 0) level().playSound(null, b.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), b.getSoundSource(), 1, (float) Math.pow(2, new int[]{0, 3, 7, 3, 8, 7, 3, 5}[clock / 7 % 8] / 12.0) * .7f);
            if (clock % 10 == 0) for (var m : band) {
                give(m, MobEffects.MOVEMENT_SPEED, 30, 0);
                give(m, MobEffects.DAMAGE_BOOST, 30, 0);
                level().sendParticles(ParticleTypes.NOTE, m.getX(), m.getY() + m.getBbHeight() + .4, m.getZ(), 0, (clock / 10 % 24) / 24.0, 0, 0, 1);
            }
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            if (source.getEntity() != null) {
                if (broken <= 0 && b.mode() == WildBeast.GATHER) level().playSound(null, b.blockPosition(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), b.getSoundSource(), 1, .6f);
                broken = 60;
            }
            return amount;
        }
    }

    /** Lantern Lurker: dug in, with only its lantern showing. Step close and the jaws close on you. A shot at the lantern from afar stuns it. */
    private static final class Ambush extends Move {
        private static final int OPEN = 14, HOLD = 40, TIRED = 70, PATIENCE = 200;
        /** 0 dug in, 1 the jaws open, 2 holding somebody, 3 above ground. */
        private int part = 3, waited;
        private @Nullable LivingEntity held;

        Ambush(WildBeast b) {
            super(b);
            clock = -100;
        }

        @Override
        boolean whole() {
            return true;
        }

        private void part(int part, int mode) {
            this.part = part;
            clock = 0;
            b.mode(mode);
        }

        private double reach() {
            return 2.4 + b.getScale() * 1.3;
        }

        @Override
        public void tick() {
            clock++;
            var t = prey();
            switch (part) {
                case 0 -> {
                    b.getNavigation().stop();
                    waited = t != null && b.distanceTo(t) < 16 ? waited + 1 : 0;
                    if (clock % 30 == 0) show(ParticleTypes.GLOW, b.position().add(0, .8, 0), 2, .2, 0);
                    if (t != null && b.distanceTo(t) < reach()) {
                        part(1, WildBeast.GATHER);
                        b.face(flat(t.position()));
                        sound(SoundEvents.WARDEN_ATTACK_IMPACT, .8f, .5f);
                    } else if (waited > PATIENCE) part(3, WildBeast.CALM);  // nobody fell for it: it comes out
                }
                case 1 -> {
                    if (t != null) b.face(flat(t.position()));
                    if (clock % 3 == 0) {
                        ring(ParticleTypes.GLOW, b.position(), reach());
                        b.dust(.8, 8);
                    }
                    if (clock < OPEN) return;
                    sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.2f, .6f);
                    var hit = round(b.position(), reach(), 1.3f, 0);
                    held = hit.isEmpty() ? null : hit.getFirst();
                    part(held == null ? 3 : 2, WildBeast.STRIKE);
                }
                case 2 -> {
                    if (held == null || !held.isAlive() || clock > HOLD || b.distanceTo(held) > reach() + 2) {
                        held = null;
                        part(3, WildBeast.CALM);
                        return;
                    }
                    hold(held, 5);
                    if (clock % 20 == 0) held.hurt(b.damageSources().mobAttack(b), b.power() * .35f);
                }
                default -> {
                    if (clock > 10 && b.mode() == WildBeast.STRIKE) b.mode(WildBeast.CALM);
                    if (b.mode() == WildBeast.SPENT) {
                        if (clock > 80) part(3, WildBeast.CALM);
                        return;
                    }
                    if (t != null && clock > 20) {
                        b.getLookControl().setLookAt(t, 20, 20);
                        if (clock % 10 == 0) b.getNavigation().moveTo(t, 1);
                        if (b.distanceTo(t) < reach() * .8 && clock > TIRED) part(1, WildBeast.GATHER);
                        else if (b.distanceTo(t) > 11 && clock > 160 && soft()) dig();
                    } else if (t == null && clock > 40 && soft()) dig();
                }
            }
        }

        private boolean soft() {
            return b.onGround() && !b.getBlockStateOn().is(BlockTags.MINEABLE_WITH_PICKAXE);
        }

        private void dig() {
            waited = 0;
            b.getNavigation().stop();
            b.dust(1, 40);
            part(0, WildBeast.HIDDEN);
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            if (part != 0 || source.getEntity() == null) return amount;
            if (b.distanceTo(source.getEntity()) < 6) {
                part(3, WildBeast.CALM);
                return amount;
            }
            part(3, WildBeast.SPENT);
            show(ParticleTypes.ELECTRIC_SPARK, b.position().add(0, 1, 0), 16, .5, .1);
            sound(SoundEvents.GLASS_BREAK, 1, .8f);
            return amount * 1.5f;
        }
    }

    /** Prism Spinner: lifts its fan of glass, draws a thin light, then sends the whole light along that line. Break the fan and it can only bite. */
    private static final class Prism extends Blow {
        private static final int AIM = 20, FIRE = 32;
        private float cracks;
        private Vec3 aim = Vec3.ZERO;
        private boolean broken;

        Prism(WildBeast b) {
            super(b, FIRE + 22);
        }

        @Override
        public boolean canUse() {
            return !broken && prey(3.5, 17);
        }

        @Override
        public boolean canContinueToUse() {
            return !broken && super.canContinueToUse();
        }

        @Override
        public void start() {
            super.start();
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, .7f);
        }

        @Override
        public void stop() {
            b.mode(broken ? WildBeast.SPENT : WildBeast.CALM);
            rest(50, 40);
        }

        @Override
        public void tick() {
            clock++;
            var t = prey();
            if (clock <= AIM && t != null) aim = t.getBoundingBox().getCenter();
            var from = b.position().add(0, b.getBbHeight() * .9, 0);
            if (clock <= FIRE) b.face(aim.subtract(from));
            if (clock < FIRE) {
                if (clock % 2 == 0) line(ParticleTypes.END_ROD, from, until(from, aim.subtract(from), 20), .9);
            } else if (clock == FIRE) {
                b.mode(WildBeast.STRIKE);
                var to = until(from, aim.subtract(from), 20);
                line(ParticleTypes.FIREWORK, from, to, .25);
                sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, .6f);
                for (var e : along(from, to, .45, 1.5f, true)) give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);    // threads of light
            } else if (clock == FIRE + 8) b.mode(WildBeast.CALM);
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            if (broken || !from(source, 0) && b.mode() != WildBeast.GATHER) return amount;
            cracks += amount * (b.mode() == WildBeast.GATHER ? 1.6f : 1);
            if (cracks > b.getMaxHealth() * .4f) {
                broken = true;
                b.mode(WildBeast.SPENT);
                sound(SoundEvents.GLASS_BREAK, 1.4f, .7f);
                show(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState()), b.position().add(0, 1.2, 0), 40, .6, .1);
            }
            return amount;
        }
    }

    /** Rune Sentry: never leaves its place. Its tablets mark three lanes, and a second later light runs down them. While they are out every hit counts twice. */
    private static final class Lanes extends Move {
        private static final int SHOWN = 22, BACK = 50;
        private static final double FAR = 15;
        private final Vec3[] lanes = {Vec3.ZERO, Vec3.ZERO, Vec3.ZERO};
        private boolean out;

        Lanes(WildBeast b) {
            super(b);
        }

        @Override
        boolean whole() {
            return true;
        }

        @Override
        public void tick() {
            b.getNavigation().stop();
            b.setDeltaMovement(0, b.getDeltaMovement().y, 0);
            clock++;
            var t = prey();
            if (!out) {
                if (t == null) return;
                b.getLookControl().setLookAt(t, 20, 20);
                if (!prey(0, FAR)) return;
                out = true;
                clock = 0;
                b.mode(WildBeast.GATHER);
                var way = flat(t.position());
                for (int i = 0; i < 3; i++) lanes[i] = way.yRot((i - 1) * .5f);
                sound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.4f, .6f);
                return;
            }
            var from = b.position().add(0, .3, 0);
            if (clock < SHOWN && clock % 4 == 1) for (var w : lanes) line(ParticleTypes.ENCHANT, from, until(from.add(0, .6, 0), w, FAR).add(0, -.6, 0), .3);
            if (clock < SHOWN && clock % 6 == 1) for (var w : lanes) line(ParticleTypes.ELECTRIC_SPARK, from, until(from.add(0, .6, 0), w, FAR).add(0, -.6, 0), .8);
            if (clock == SHOWN) {
                b.mode(WildBeast.STRIKE);
                var hit = new ArrayList<LivingEntity>();
                for (var w : lanes) {
                    var to = until(from.add(0, .6, 0), w, FAR);
                    line(ParticleTypes.END_ROD, from.add(0, .6, 0), to, .3);
                    hit.addAll(along(from.add(0, .6, 0), to, .6, 1, true));
                }
                sound(SoundEvents.BEACON_DEACTIVATE, 1.4f, 1.5f);
            }
            if (clock >= BACK) {
                out = false;
                b.mode(WildBeast.CALM);
                rest(25, 25);
            }
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            return out ? amount * 2 : amount;
        }

        /** Once in a while a scroll lies in what is left of it. */
        @Override
        void died(DamageSource source, String element) {
            if (!(source.getEntity() instanceof Player) || b.getRandom().nextInt(8) != 0) return;
            var s = level();
            var table = s.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, com.arcaneguilds.core.ArcaneGuilds.id("pool_scrolls/temple_chest")));
            table.getRandomItems(new net.minecraft.world.level.storage.loot.LootParams.Builder(s).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, b.position())
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST)).forEach(b::spawnAtLocation);
        }
    }

    /** Cinder Wraith: hovers and throws its six coals one by one, then must draw them back. Water and ice put its core out for a moment. */
    private static final class Coals extends Move {
        private static final int ALL = 6;
        private static final class Coal {
            Vec3 at, way;
            int age;
        }

        private final List<Coal> flying = new ArrayList<>();
        private int left = ALL, cold, throwing;
        private double turn;
        private @Nullable Vec3 to;
        private boolean drawing;

        Coals(WildBeast b) {
            super(b);
            b.amount(ALL);
        }

        @Override
        boolean whole() {
            return true;
        }

        @Override
        public void tick() {
            clock++;
            fly();
            b.setNoGravity(cold <= 0 && !b.isInWater());
            if (cold > 0) {
                if (--cold == 0) b.mode(WildBeast.CALM);
                return;
            }
            if (b.isInWater()) hover(b.position().add(0, 3, 0), .3, .2);
            var t = prey();
            if (t == null) {
                if (to == null || clock % 100 == 0) {
                    var near = b.position().add((b.getRandom().nextDouble() - .5) * 16, 0, (b.getRandom().nextDouble() - .5) * 16);
                    to = floor(near.add(0, 2, 0)).add(0, 2, 0);
                }
                hover(to, .14, .1);
                b.face(b.getDeltaMovement().multiply(1, 0, 1));
                if (left < ALL && clock % 20 == 0) b.amount(++left);
                return;
            }
            b.face(flat(t.position()));
            if (drawing) {                                                  // sinks low, and the coals come back to it one at a time
                hover(floor(b.position()).add(0, .4, 0), .2, .15);
                if (clock % 14 == 0) {
                    b.amount(++left);
                    show(ParticleTypes.FLAME, b.position().add(0, 1, 0), 8, .7, .03);
                    sound(SoundEvents.FIRECHARGE_USE, .4f, .6f + left * .12f);
                }
                if (left >= ALL) {
                    drawing = false;
                    b.mode(WildBeast.CALM);
                    rest(20, 20);
                }
                return;
            }
            turn += .03;
            hover(t.position().add(Math.cos(turn) * 7, 2.6, Math.sin(turn) * 7), .3, .12);
            if (throwing > 0) {
                show(ParticleTypes.FLAME, b.getEyePosition(), 2, .2, .02);
                if (--throwing == 0) {
                    var coal = new Coal();
                    coal.at = b.getEyePosition();
                    coal.way = t.getBoundingBox().getCenter().subtract(coal.at).normalize().scale(.75);
                    flying.add(coal);
                    b.amount(--left);
                    b.mode(WildBeast.CALM);
                    sound(SoundEvents.BLAZE_SHOOT, .8f, 1.2f);
                    rest(12, 8);
                    if (left <= 0) {
                        drawing = true;
                        b.mode(WildBeast.SPENT);
                    }
                }
            } else if (prey(0, 18)) {
                throwing = 10;
                b.mode(WildBeast.GATHER);
            }
        }

        private void fly() {
            flying.removeIf(c -> {
                var to = c.at.add(c.way);
                var stop = until(c.at, c.way, c.way.length());
                level().sendParticles(ParticleTypes.FLAME, c.at.x, c.at.y, c.at.z, 3, .08, .08, .08, .005);
                level().sendParticles(ParticleTypes.SMOKE, c.at.x, c.at.y, c.at.z, 1, .05, .05, .05, 0);
                boolean hit = false;
                for (var e : along(c.at, stop, .3, 1, true)) {
                    e.igniteForSeconds(2);
                    hit = true;
                }
                c.at = to;
                if (!hit && ++c.age < 40 && stop.distanceToSqr(to) < .01) return false;
                level().sendParticles(ParticleTypes.LAVA, stop.x, stop.y, stop.z, 4, .1, .1, .1, 0);
                return true;
            });
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            if (cold > 0 || !element.equals("water") && !element.equals("ice")) return element.equals("fire") ? 0 : amount;
            cold = 50;
            throwing = 0;
            b.mode(WildBeast.SPENT);
            sound(SoundEvents.FIRE_EXTINGUISH, 1, .8f);
            show(ParticleTypes.CLOUD, b.position().add(0, 1, 0), 14, .4, .02);
            return amount * 1.5f;
        }

        /** Once the core is out it must light it again with what it has. */
        @Override
        public void stop() {
            flying.clear();
        }
    }

    /** Frost Moth: harmless until it is hurt, and fond of lights. Then the frost off its wings falls on you: three layers and you freeze for a second. */
    private static final class Frost extends Move {
        private double turn;
        private @Nullable Vec3 to, lamp;
        private int layers, fresh, rest;

        Frost(WildBeast b) {
            super(b);
        }

        @Override
        boolean whole() {
            return true;
        }

        @Override
        boolean hunts(LivingEntity who) {
            return false;
        }

        @Override
        public void tick() {
            clock++;
            b.setNoGravity(true);
            if (fresh > 0 && --fresh == 0) layers = 0;
            var t = prey();
            if (t == null) {
                b.mode(WildBeast.CALM);
                if (clock % 100 == 1) lamp = light();
                turn += .05;
                if (lamp != null) hover(lamp.add(Math.cos(turn) * 3, 2 + Math.sin(turn * .7), Math.sin(turn) * 3), .22, .12);
                else {
                    if (to == null || b.position().distanceToSqr(to) < 6 || clock % 200 == 0) {
                        double x = b.getX() + (b.getRandom().nextDouble() - .5) * 24, z = b.getZ() + (b.getRandom().nextDouble() - .5) * 24;
                        if (!level().hasChunkAt(BlockPos.containing(x, 0, z))) return;
                        to = new Vec3(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) + 3 + b.getRandom().nextInt(4), z);
                    }
                    hover(to, .2, .12);
                }
                b.face(b.getDeltaMovement().multiply(1, 0, 1));
                return;
            }
            turn += .06;
            if (rest > 0) {                                                 // tired: it drifts off and low
                rest--;
                b.mode(WildBeast.CALM);
                hover(t.position().add(Math.cos(turn) * 7, 1.5, Math.sin(turn) * 7), .26, .14);
            } else {                                                        // comes over you; the snow under it shows where the frost falls
                hover(t.position().add(Math.cos(turn) * 1.2, 3.2, Math.sin(turn) * 1.2), .3, .14);
                var under = floor(b.position());
                b.mode(WildBeast.GATHER);
                show(ParticleTypes.SNOWFLAKE, b.position(), 4, .8, .02);
                if (clock % 5 == 0) ring(ParticleTypes.SNOWFLAKE, under, 2.4);
                if (clock % 24 == 0) shed(under);
            }
            b.face(flat(t.position()));
        }

        private void shed(Vec3 under) {
            b.mode(WildBeast.STRIKE);
            sound(SoundEvents.POWDER_SNOW_BREAK, 1, 1.4f);
            for (var e : round(under, 2.4, 1, 0)) {
                layers++;
                fresh = 120;
                if (layers < 3) give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, layers - 1);
                else {
                    layers = 0;
                    rest = 80;
                    hold(e, 20);
                    show(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), e.position().add(0, 1, 0), 30, .4, .05);
                    level().playSound(null, e.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, b.getSoundSource(), 1, 1);
                }
            }
        }

        /** A flame or lamp to go round: in somebody's hand, or a block. */
        private @Nullable Vec3 light() {
            for (var p : level().players())
                if (p.distanceTo(b) < 20 && !p.isSpectator() && (glows(p.getMainHandItem()) || glows(p.getOffhandItem()) || p.isOnFire())) return p.position();
            BlockPos best = null;
            for (var at : BlockPos.betweenClosed(b.blockPosition().offset(-8, -7, -8), b.blockPosition().offset(8, 2, 8)))
                if (level().getBlockState(at).getLightEmission() > 9 && level().getFluidState(at).isEmpty() && (best == null || at.distSqr(b.blockPosition()) < best.distSqr(b.blockPosition()))) best = at.immutable();
            return best == null ? null : Vec3.atCenterOf(best);
        }

        private static boolean glows(ItemStack s) {
            return s.getItem() instanceof net.minecraft.world.item.BlockItem i && i.getBlock().defaultBlockState().getLightEmission() > 9;
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            return element.equals("fire") ? amount * 1.5f : amount;
        }
    }

    /** Dust Djinn: sinks into loose ground, comes up under a marked spot, and swings both fists after. On stone it can only walk. */
    private static final class Sand extends Blow {
        private static final int SINK = 16, UP = 46, SWING = 66;
        private Vec3 at = Vec3.ZERO;

        Sand(WildBeast b) {
            super(b, SWING + 30);
        }

        private boolean soft(Vec3 at) {
            return level().getBlockState(BlockPos.containing(at.x, at.y - .2, at.z)).is(BlockTags.MINEABLE_WITH_SHOVEL);
        }

        @Override
        public boolean canUse() {
            return prey(2, 18) && b.onGround() && soft(b.position()) && soft(floor(prey().position()));
        }

        @Override
        public void start() {
            super.start();
            sound(SoundEvents.SAND_BREAK, 1.5f, .5f);
        }

        @Override
        public void stop() {
            super.stop();
            rest(70, 50);
        }

        private double reach() {
            return 1.4 + b.getScale() * .8;
        }

        @Override
        public void tick() {
            clock++;
            var t = prey();
            var dust = new BlockParticleOption(ParticleTypes.BLOCK, b.getBlockStateOn().isAir() ? Blocks.SAND.defaultBlockState() : b.getBlockStateOn());
            if (clock < SINK) b.dust(.7, 10);
            else if (clock == SINK) {
                b.mode(WildBeast.HIDDEN);
                at = t == null ? b.position() : floor(t.position());
                if (!soft(at) || !level().noCollision(b, b.getType().getDimensions().scale(b.getScale()).makeBoundingBox(at).deflate(.05))) at = b.position();
            } else if (clock < UP) {
                if (clock == SINK + 2) b.teleportTo(at.x, at.y, at.z);
                show(dust, at.add(0, .1, 0), 6, reach() * .4, .05);
                if (clock % 3 == 0) ring(ParticleTypes.CRIT, at, reach());
                if (clock % 8 == 0) sound(SoundEvents.SAND_STEP, 1.4f, .5f);
            } else if (clock == UP) {
                b.mode(WildBeast.STRIKE);
                b.dust(reach() * .5, 80);
                sound(SoundEvents.HUSK_CONVERTED_TO_ZOMBIE, 1, .6f);
                for (var e : round(at, reach(), 1, 0)) {
                    e.setDeltaMovement(e.getDeltaMovement().x, .95, e.getDeltaMovement().z);
                    e.hurtMarked = true;
                }
            } else if (clock < SWING) {
                if (clock == UP + 6) b.mode(WildBeast.GATHER);
                if (t != null && clock < SWING - 6) b.face(flat(t.position()));
                if (clock % 4 == 0) ring(ParticleTypes.CRIT, b.position().add(front().scale(2)), 2.2);
            } else if (clock == SWING) {
                b.mode(WildBeast.STRIKE);
                round(b.position().add(front().scale(2)), 2.2, 1.3f, 1.3);
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, .5f);
                b.dust(1, 30);
            } else if (clock == SWING + 8) b.mode(WildBeast.CALM);
        }

        private Vec3 front() {
            return Vec3.directionFromRotation(0, b.yBodyRot);
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            return b.mode() == WildBeast.HIDDEN && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? 0 : amount;
        }
    }

    /** Bramble Stag: peaceful until it or a tree near it is hurt. It charges, and close by it stamps up a ring of roots. A charge into a tree lays its heart open. */
    private static final class Grove extends Move {
        private static final int WIND_UP = 24, RUN = 28, STAMP = 26, OPEN = 60;
        private final List<LivingEntity> done = new ArrayList<>();
        private Vec3 way = Vec3.ZERO;
        private boolean charge;
        private int until, open;

        Grove(WildBeast b) {
            super(b);
        }

        @Override
        boolean hunts(LivingEntity who) {
            return false;
        }

        @Override
        public boolean canUse() {
            return b.onGround() && prey(0, 18) && (charge = b.distanceTo(prey()) > 4.5) | true;
        }

        @Override
        public boolean canContinueToUse() {
            return clock < until;
        }

        @Override
        public void start() {
            clock = 0;
            open = 0;
            until = charge ? WIND_UP + RUN + 24 : STAMP + 24;
            done.clear();
            b.getNavigation().stop();
            b.mode(WildBeast.GATHER);
            sound(SoundEvents.HORSE_ANGRY, 1.2f, .5f);
        }

        @Override
        public void stop() {
            open = 0;
            b.mode(WildBeast.CALM);
            rest(45, 45);
        }

        @Override
        public void tick() {
            clock++;
            if (open > 0) {
                if (--open % 8 == 0) show(ParticleTypes.HAPPY_VILLAGER, b.position().add(0, b.getBbHeight() * .5, 0), 4, .6, 0);
                return;
            }
            if (charge) charge();
            else stamp();
        }

        private void charge() {
            var t = prey();
            if (clock < WIND_UP) {
                if (t != null && clock < WIND_UP - 6) way = flat(t.position());
                b.face(way);
                if (clock % 5 == 0) {
                    b.dust(.4, 6);
                    line(ParticleTypes.CRIT, b.position().add(0, .2, 0), b.position().add(way.scale(9)).add(0, .2, 0), .6);
                }
                return;
            }
            if (clock == WIND_UP) b.mode(WildBeast.STRIKE);
            if (clock < WIND_UP + RUN) {
                b.face(way);
                b.setDeltaMovement(way.x * .62, b.getDeltaMovement().y, way.z * .62);
                if (clock % 2 == 0) b.dust(.5, 5);
                b.strike(b.getBoundingBox().inflate(.35, 0, .35), 1.4f, 1.6, done);
                if (!b.horizontalCollision || clock <= WIND_UP + 2) return;
                clock = WIND_UP + RUN;
                sound(SoundEvents.RAVAGER_STUNNED, .8f, 1.1f);
                if (tree()) {
                    open = OPEN;
                    until = clock + OPEN + 5;
                    b.mode(WildBeast.SPENT);
                    sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, .8f, .8f);
                    return;
                }
            }
            b.mode(WildBeast.CALM);
        }

        private boolean tree() {
            for (var at : BlockPos.betweenClosed(BlockPos.containing(b.getBoundingBox().inflate(.6).getMinPosition()), BlockPos.containing(b.getBoundingBox().inflate(.6).getMaxPosition())))
                if (level().getBlockState(at).is(BlockTags.LOGS)) return true;
            return false;
        }

        private double reach() {
            return 3.4 + b.getScale();
        }

        private void stamp() {
            var root = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState());
            if (clock < STAMP) {
                if (clock % 3 == 0) ring(root, b.position(), reach());
            } else if (clock == STAMP) {
                b.mode(WildBeast.STRIKE);
                for (double r = 1.5; r <= reach(); r += .8) for (int h = 0; h < 4; h++) ring(root, b.position().add(0, h * .3, 0), r);
                sound(SoundEvents.MANGROVE_ROOTS_BREAK, 1.6f, .6f);
                for (var e : round(b.position(), reach(), .8f, 0)) hold(e, 30);
            } else if (clock == STAMP + 10) b.mode(WildBeast.CALM);
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            return amount * (element.equals("fire") ? 2 : 1) * (open > 0 ? 2 : 1);
        }
    }

    /** Mana Leech: leaps, holds on and drinks Mana, and glows as it fills. A dodge shakes it off; beating it gives the Mana back. */
    static final class Leech extends Move {
        private static final int FULL = 4;
        private boolean on;
        private int fill, tries;
        private float drunk;
        private @Nullable ServerPlayer from;
        private Vec3 last = Vec3.ZERO;

        Leech(WildBeast b) {
            super(b);
        }

        @Override
        public boolean canUse() {
            return fill < FULL && prey(0, 4.5) && b.onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return prey() != null && (on || clock < 24);
        }

        @Override
        public void start() {
            clock = 0;
            on = false;
            b.mode(WildBeast.GATHER);
            b.getNavigation().stop();
        }

        @Override
        public void stop() {
            on = false;
            b.setNoGravity(false);
            b.mode(WildBeast.CALM);
            rest(30, 30);
        }

        @Override
        public void tick() {
            clock++;
            var t = prey();
            if (t == null) return;
            if (!on) {
                b.face(flat(t.position()));
                if (clock == 9) {                                           // it drew itself up; now it springs
                    b.mode(WildBeast.STRIKE);
                    var way = flat(t.position());
                    b.setDeltaMovement(way.x * .6, .38, way.z * .6);
                    sound(SoundEvents.SLIME_JUMP_SMALL, 1, .8f);
                }
                if (clock > 9 && b.getBoundingBox().inflate(.25).intersects(t.getBoundingBox())) {
                    if (t instanceof ServerPlayer p && Casting.isPhasingShots(p) || !b.doHurtTarget(t)) {
                        clock = 24;
                        return;
                    }
                    on = true;
                    clock = 0;
                    last = t.position();
                }
                return;
            }
            boolean shaken = t instanceof ServerPlayer p && Casting.isPhasingShots(p) || t.position().distanceToSqr(last) > 1 || clock > 100;
            last = t.position();
            if (shaken || b.hurtTime > 0 && clock > 5) {
                off(t);
                return;
            }
            var side = Vec3.directionFromRotation(0, t.yBodyRot + 60 + b.getId() * 47 % 240).scale(t.getBbWidth() * .5 + .1);
            b.setNoGravity(true);
            b.setDeltaMovement(Vec3.ZERO);
            b.setPos(t.getX() + side.x, t.getY() + t.getBbHeight() * .45, t.getZ() + side.z);
            b.face(side.scale(-1));
            if (clock % 15 != 0) return;
            drink(t);
            if (fill >= FULL) off(t);
        }

        private void drink(LivingEntity t) {
            sound(SoundEvents.HONEY_DRINK, .7f, 1.5f);
            if (t instanceof ServerPlayer p) {
                var d = PlayerStore.INSTANCE.magic(p);
                float sip = Math.min(d.mana(), d.maxMana() * .05f);
                if (sip > 0) {
                    d.bleed(sip);
                    drunk += sip;
                    from = p;
                    ModNetwork.sync(p);
                    b.amount(++fill);
                    show(ParticleTypes.GLOW, b.position(), 4, .2, .02);
                    return;
                }
            }
            t.hurt(b.damageSources().mobAttack(b), b.power() * .5f);        // nothing to drink, so it bites
            if (++tries > 3) fill = 0;
        }

        private void off(LivingEntity t) {
            var away = flat(t.position()).scale(-.45);
            b.setNoGravity(false);
            b.setDeltaMovement(away.x, .3, away.z);
            on = false;
            clock = 24;
            sound(SoundEvents.SLIME_SQUISH_SMALL, 1, 1);
        }

        boolean full() {
            return fill >= FULL;
        }

        /** What it drank goes back to whoever it was, and a full one may leave a shard. */
        @Override
        void died(DamageSource source, String element) {
            if (from != null && from.isAlive() && !from.hasDisconnected() && from.level() == b.level() && drunk > 0) {
                PlayerStore.INSTANCE.magic(from).regen(drunk);
                ModNetwork.sync(from);
                line(ParticleTypes.GLOW, b.position().add(0, .3, 0), from.position().add(0, 1, 0), .5);
            }
            if (full() && source.getEntity() instanceof Player && b.getRandom().nextInt(5) == 0) b.spawnAtLocation(new ItemStack(com.arcaneguilds.world.edolas.lacrima.EdolasRegistry.LACRIMA_SHARD.get()));
        }
    }

    /** Veil Strider: keeps its distance, then steps through the dark to a place behind you, where its shards gather first. Light magic stops the stepping. */
    private static final class Veil extends Move {
        private static final int GATHERING = 26, CUT = 34, BACK = 60;
        private boolean stepping;
        private int lit;
        private @Nullable Vec3 at;

        Veil(WildBeast b) {
            super(b);
        }

        @Override
        boolean whole() {
            return true;
        }

        @Override
        public void tick() {
            clock++;
            if (lit > 0 && --lit == 0) b.mode(WildBeast.CALM);
            var t = prey();
            if (t == null) {
                end();
                stroll();
                return;
            }
            if (lit > 0) {                                                  // in the light it can only claw at you
                if (clock % 10 == 0) b.getNavigation().moveTo(t, .9);
                b.getLookControl().setLookAt(t, 30, 30);
                if (clock % 20 == 0 && b.isWithinMeleeAttackRange(t)) b.doHurtTarget(t);
                return;
            }
            if (!stepping) {
                keep(t, 7, 13, 1);
                if (!prey(0, 20)) return;
                var behind = Vec3.directionFromRotation(0, t.getYRot()).scale(-1.7);
                at = spot(t.position().add(behind));
                if (at == null) at = spot(t.position().subtract(behind));
                if (at == null) {
                    rest(20, 10);
                    return;
                }
                stepping = true;
                clock = 0;
                b.mode(WildBeast.GATHER);
                level().playSound(null, BlockPos.containing(at), SoundEvents.ENDERMAN_STARE, b.getSoundSource(), .5f, 1.4f);
            }
            if (at == null) return;
            if (clock < GATHERING) {
                b.getNavigation().stop();
                show(ParticleTypes.REVERSE_PORTAL, at.add(0, 1, 0), 5, .5, .02);
                if (clock % 4 == 0) ring(ParticleTypes.WITCH, at, 2.3);
            } else if (clock == GATHERING) {
                show(ParticleTypes.PORTAL, b.position().add(0, 1, 0), 30, .4, .4);
                b.teleportTo(at.x, at.y, at.z);
                sound(SoundEvents.ENDERMAN_TELEPORT, 1, .8f);
                b.face(flat(t.position()));
            } else if (clock == CUT) {
                b.mode(WildBeast.STRIKE);
                round(at, 2.3, 1.3f, .5);
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, .6f);
                show(ParticleTypes.SWEEP_ATTACK, b.getEyePosition(), 2, .5, 0);
            } else if (clock == CUT + 8) b.mode(WildBeast.CALM);
            else if (clock >= BACK) end();
        }

        private void end() {
            if (!stepping) return;
            stepping = false;
            b.mode(WildBeast.CALM);
            rest(35, 35);
        }

        private @Nullable Vec3 spot(Vec3 near) {
            var f = floor(near);
            return level().getFluidState(BlockPos.containing(f)).isEmpty() && Math.abs(f.y - near.y) < 3
                    && level().noCollision(b, b.getType().getDimensions().scale(b.getScale()).makeBoundingBox(f).deflate(.05)) ? f : null;
        }

        @Override
        float taken(DamageSource source, String element, float amount) {
            if (!element.equals("light") && !element.equals("celestial")) return amount;
            stepping = false;
            lit = 160;
            b.mode(WildBeast.SPENT);
            sound(SoundEvents.ENDERMAN_SCREAM, .8f, 1.2f);
            return amount * 1.25f;
        }
    }
}
