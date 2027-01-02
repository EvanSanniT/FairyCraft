package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * The beasts of Earth Land that roam the wilds. Each kind fights its own way: goblins mob you, Sand Beasts and Doscadons
 * charge, a Rollidillo rolls, a golem slams the ground, Wyverns swoop, harpies throw wind, and
 * sea serpents bite and turn away. Dire wolves hunt in packs, a scorpion's sting poisons and a mandragora calls up roots. Every heavy blow is shown
 * beforehand and goes where you stood, so it can be sidestepped, and none of them harms the land.
 */
public class WildBeast extends Monster {
    /** How it fights: bites and blows only, leaping at its prey, a straight charge, a blow to the ground, from the air, in the water, or with roots that burst from the ground. */
    enum Style { MELEE, POUNCE, CHARGE, SLAM, SWOOP, GUST, SWIM, ROOTS,
        /** Its own way, in {@link WildMoves}: on foot, or hovering. */
        OWN, HOVER }

    public enum Kind {
        GOBLIN(.65f, 1.15f, .85f, 14, 3, .3, 0, 0, 6, false, Style.MELEE, "field", "horned"),
        LIZARDMAN(.8f, 2, 1.7f, 32, 6, .28, 8, .2, 12, false, Style.MELEE, "spiked", "crocodile"),
        WERETIGER(.8f, 2.1f, 1.8f, 30, 6, .36, 2, .1, 14, false, Style.POUNCE, "tawny", "snow", "dusk"),
        SAND_BEAST(1.4f, 2.6f, 2.2f, 60, 9, .27, 4, .7, 18, true, Style.CHARGE, "desert", "canyon"),
        ROLLIDILLO(1.4f, 1.3f, .8f, 40, 7, .24, 14, .6, 14, true, Style.CHARGE, "jungle", "dune"),
        DOSCADON(2, 3.1f, 2.7f, 110, 11, .3, 6, .9, 30, true, Style.CHARGE, "tenrou", "rust"),
        GOLEM(1.6f, 2.8f, 2.4f, 80, 10, .2, 12, 1, 22, true, Style.SLAM, "stone", "lacrima", "ash", "frost"),
        HARPY(.7f, 1.7f, 1.5f, 22, 4, .25, 0, 0, 10, false, Style.GUST, "black", "green"),
        WYVERN(2.2f, 2, 1.7f, 70, 9, .25, 6, .5, 26, true, Style.SWOOP, "green", "blizzard", "dusk"),
        SEA_SERPENT(1.6f, 1.2f, .7f, 50, 7, .3, 4, .4, 20, true, Style.SWIM, "sunlit", "storm"),
        DIRE_WOLF(1, 1.3f, 1, 26, 5, .36, 0, .1, 11, false, Style.POUNCE, "frost", "ember", "shade"),
        GIANT_SCORPION(1.5f, 1.2f, .7f, 45, 7, .3, 12, .4, 16, true, Style.MELEE, "sand", "red"),
        HORNED_TOAD(1.4f, 1.4f, 1.1f, 36, 6, .26, 2, .4, 12, false, Style.POUNCE, "green", "violet"),
        REEF_CRAB(1.7f, 1.2f, .8f, 55, 8, .23, 16, .8, 17, true, Style.SLAM, "coral", "storm"),
        MANDRAGORA(.7f, 1.7f, 1.2f, 28, 5, .22, 4, .5, 13, false, Style.ROOTS, "rose", "ghost", "ember"),
        IRON_BOAR(1.4f, 1.5f, 1, 50, 8, .29, 10, .6, 15, true, Style.CHARGE, "bristle", "frost"),
        CRYSTAL_BEETLE(1.6f, 1.5f, .9f, 65, 8, .25, 16, .8, 19, true, Style.CHARGE, "amethyst", "azure"),
        OGRE(1.8f, 3.2f, 2.7f, 130, 12, .23, 4, .9, 34, true, Style.SLAM, "moss", "clay"),
        // The twelve that came in January 2027; how they fight is in WildMoves.
        POWDER_IMP(.7f, 1.3f, 1, 16, 4, .32, 0, 0, 9, false, Style.OWN, "wild"),
        HOLLOW_MAIL(.95f, 2.3f, 1.95f, 54, 8, .24, 14, .7, 20, true, Style.OWN, "wild"),
        BONE_PIPER(.7f, 2.1f, 1.75f, 28, 4, .27, 0, 0, 14, false, Style.OWN, "wild"),
        LANTERN_LURKER(1.7f, 1.5f, 1, 70, 8, .2, 6, .7, 22, true, Style.OWN, "wild"),
        PRISM_SPINNER(1.5f, 1.4f, .8f, 34, 6, .28, 6, .3, 16, false, Style.OWN, "wild"),
        RUNE_SENTRY(1.1f, 2.3f, 1.3f, 60, 7, 0, 10, 1, 20, true, Style.OWN, "wild"),
        CINDER_WRAITH(.9f, 1.8f, 1.2f, 32, 5, .25, 2, .2, 16, false, Style.HOVER, "wild"),
        FROST_MOTH(1.1f, 1.1f, .7f, 22, 3, .25, 0, 0, 10, false, Style.HOVER, "wild"),
        DUST_DJINN(1.2f, 2.5f, 2, 64, 9, .26, 4, .7, 22, true, Style.OWN, "wild"),
        BRAMBLE_STAG(1.4f, 2.2f, 1.9f, 90, 10, .28, 6, .8, 26, true, Style.OWN, "wild"),
        MANA_LEECH(.6f, .6f, .35f, 10, 3, .32, 0, 0, 5, false, Style.OWN, "wild"),
        VEIL_STRIDER(.7f, 2.6f, 2.2f, 46, 8, .3, 2, .2, 20, false, Style.OWN, "wild");

        public final float width, height, eye;
        final double health, damage, speed, armor, steady;
        final int xp;
        /** Big, dangerous ones keep apart from each other. */
        final boolean heavy;
        final Style style;
        public final String[] coats;

        Kind(float width, float height, float eye, double health, double damage, double speed, double armor, double steady, int xp, boolean heavy, Style style, String... coats) {
            this.width = width;
            this.height = height;
            this.eye = eye;
            this.health = health;
            this.damage = damage;
            this.speed = speed;
            this.armor = armor;
            this.steady = steady;
            this.xp = xp;
            this.heavy = heavy;
            this.style = style;
            this.coats = coats;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public boolean flies() {
            return style == Style.SWOOP || style == Style.GUST || style == Style.HOVER;
        }

        AttributeSupplier.Builder attributes() {
            return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.ARMOR, armor)
                    .add(Attributes.KNOCKBACK_RESISTANCE, steady).add(Attributes.ATTACK_KNOCKBACK, heavy ? 1.2 : 0).add(Attributes.FOLLOW_RANGE, 26).add(Attributes.SAFE_FALL_DISTANCE, 12)
                    .add(Attributes.STEP_HEIGHT, heavy ? 1 : .6);
        }
    }

    /** What it is in the middle of, for its looks: nothing much, gathering for a blow, in the blow itself, out of sight, or spent (stunned, stuck, out of coals). */
    public static final int CALM = 0, GATHER = 1, STRIKE = 2, HIDDEN = 3, SPENT = 4;
    private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(WildBeast.class, EntityDataSerializers.INT), MODE = SynchedEntityData.defineId(WildBeast.class, EntityDataSerializers.INT),
            AMOUNT = SynchedEntityData.defineId(WildBeast.class, EntityDataSerializers.INT);
    public final Kind kind;
    /** Its own way of fighting, on the server, for the kinds that have one. */
    private @Nullable WildMoves.Move move;
    /** The element of the spell that is about to hurt it. */
    private String element = "";

    public WildBeast(EntityType<? extends WildBeast> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        xpReward = kind.xp;
        if (level != null && !level.isClientSide) goals();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(COAT, 0);
        data.define(MODE, CALM);
        data.define(AMOUNT, 0);
    }

    public String coat() {
        return kind.coats[Mth.clamp(entityData.get(COAT), 0, kind.coats.length - 1)];
    }

    public int mode() {
        return entityData.get(MODE);
    }

    void mode(int mode) {
        entityData.set(MODE, mode);
    }

    /** How many coals a Cinder Wraith still has, or how full a Mana Leech is. */
    public int amount() {
        return entityData.get(AMOUNT);
    }

    void amount(int n) {
        entityData.set(AMOUNT, n);
    }

    float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** A spell of this element is about to hurt it. */
    public void spell(String element) {
        this.element = element;
    }

    public void spellOver() {
        element = "";
    }

    /** Called once the kind is known (Minecraft's registerGoals comes too early for that). */
    private void goals() {
        move = WildMoves.of(this);
        if (move != null) goalSelector.addGoal(1, move);
        if (move != null && move.whole()) {
            if (!kind.flies()) goalSelector.addGoal(0, new FloatGoal(this));
        } else if (kind.flies()) goalSelector.addGoal(1, new Flight());
        else if (kind.style == Style.SWIM) goalSelector.addGoal(1, new Swim());
        else {
            goalSelector.addGoal(0, new FloatGoal(this));
            if (kind.style == Style.CHARGE) goalSelector.addGoal(1, new Charge());
            if (kind.style == Style.SLAM) goalSelector.addGoal(1, new Slam());
            if (kind.style == Style.ROOTS) goalSelector.addGoal(1, new Roots());
            if (kind.style == Style.POUNCE) goalSelector.addGoal(1, new LeapAtTargetGoal(this, .45f));
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
            goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .75));
            goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12));
            goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        }
        var back = new HurtByTargetGoal(this, WildBeast.class);
        targetSelector.addGoal(1, kind.heavy ? back : back.setAlertOthers());
        // A Wyvern only guards its ground: it leaves you alone until you come close.
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> (kind != Kind.WYVERN || distanceTo(p) < 16) && (move == null || move.hunts(p)) && fair(p)));
    }

    /** In Edolas nothing attacks somebody who has done no harm. */
    private boolean fair(LivingEntity p) {
        return level().dimension() != com.arcaneguilds.world.edolas.Edolas.LEVEL || com.arcaneguilds.world.edolas.wanted.Wanted.fairGame(p);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType why, @Nullable SpawnGroupData group) {
        entityData.set(COAT, pick(level.getBiome(blockPosition()), level.getRandom()));
        WildSize.set(this, WildSize.fit(this, level, WildSize.beast(level.getRandom())));
        WildMobs.arrived(this, why);
        return super.finalizeSpawn(level, difficulty, why, group);
    }

    /** The coat for where it lives. */
    private int pick(Holder<Biome> biome, RandomSource r) {
        boolean cold = biome.value().coldEnoughToSnow(blockPosition()), dry = !biome.value().hasPrecipitation();
        boolean ash = biome.is(ArcaneGuilds.id("ashen_wastes")), glow = biome.is(ArcaneGuilds.id("lacrima_vale")) || biome.is(ArcaneGuilds.id("moonlit_glade"));
        return switch (kind) {
            case WERETIGER -> cold ? 1 : glow || ash || biome.is(ArcaneGuilds.id("worth_woodsea")) ? 2 : 0;
            case GOLEM -> cold ? 3 : ash ? 2 : glow ? 1 : 0;
            case WYVERN -> cold ? 1 : dry ? 2 : 0;
            case DIRE_WOLF -> cold ? 0 : ash ? 1 : 2;
            case IRON_BOAR -> cold ? 1 : 0;
            case MANDRAGORA -> ash || dry ? 2 : glow || biome.is(ArcaneGuilds.id("worth_woodsea")) ? 1 : 0;
            case GIANT_SCORPION -> biome.is(ArcaneGuilds.id("clover_canyonlands")) || ash ? 1 : 0;
            case HORNED_TOAD -> glow || biome.is(ArcaneGuilds.id("worth_woodsea")) ? 1 : 0;
            case CRYSTAL_BEETLE -> cold ? 1 : r.nextInt(2);
            case REEF_CRAB, SEA_SERPENT -> biome.value().getBaseTemperature() < .6f ? 1 : 0;
            case SAND_BEAST, ROLLIDILLO, DOSCADON -> (kind == Kind.SAND_BEAST ? biome.is(ArcaneGuilds.id("clover_canyonlands")) : dry) ? 1 : 0;
            default -> r.nextInt(kind.coats.length);
        };
    }

    /** At home in daylight: other monsters can't appear where it is bright. */
    @Override
    public float getWalkTargetValue(BlockPos at, LevelReader level) {
        return 0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (move != null && !level().isClientSide) {
            amount = move.taken(source, kindOf(source), amount);
            if (amount <= 0) return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && coat().equals("spiked") && source.isDirect() && source.getEntity() instanceof LivingEntity e && distanceTo(e) < 5) e.hurt(damageSources().thorns(this), 2);
        return hurt;
    }

    private String kindOf(DamageSource source) {
        return !element.isEmpty() ? element : source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) ? "fire" : source.is(net.minecraft.tags.DamageTypeTags.IS_FREEZING) ? "ice" : "";
    }

    @Override
    public void die(DamageSource source) {
        boolean first = !dead;
        super.die(source);
        if (first && dead && move != null && !level().isClientSide) move.died(source, kindOf(source));
    }

    /** What is dug in can't be walked into or pushed about. */
    @Override
    public boolean isPushable() {
        return mode() != HIDDEN && kind != Kind.RUNE_SENTRY && super.isPushable();
    }

    @Override
    public boolean fireImmune() {
        return kind == Kind.CINDER_WRAITH || super.fireImmune();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return !kind.flies() && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    protected int getBaseExperienceReward() {
        return super.getBaseExperienceReward() * WildSize.worth(this);
    }

    /** Some leave more than a bruise: a wolf's bite burns or chills, a scorpion's sting poisons. */
    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity e) {
        if (!super.doHurtTarget(e)) return false;
        if (move != null) move.struck();
        if (e instanceof LivingEntity who) {
            if (coat().equals("ember") && kind == Kind.DIRE_WOLF) who.igniteForSeconds(2);
            if (coat().equals("frost") && kind == Kind.DIRE_WOLF) who.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 0), this);
            if (kind == Kind.GIANT_SCORPION) who.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 70, 0), this);
        }
        return true;
    }

    // ---- the special blows ----

    /** Digs its hands in; the ground stirs where its target stands, and roots burst out there. Whoever has stepped away is safe. */
    private final class Roots extends Goal {
        private static final int WIND_UP = 26, REST = 20;
        private Vec3 at = Vec3.ZERO;
        private int clock, next;

        Roots() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            var t = getTarget();
            return t != null && t.isAlive() && tickCount >= next && onGround() && t.onGround() && distanceTo(t) > 3 && distanceTo(t) < 16 && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            return clock < WIND_UP + REST;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            clock = 0;
            getNavigation().stop();
            mode(GATHER);
            at = getTarget().position();
            playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.2f, .6f);
        }

        @Override
        public void stop() {
            mode(CALM);
            next = tickCount + 40 + getRandom().nextInt(40);
        }

        @Override
        public void tick() {
            clock++;
            face(at.subtract(position()));
            if (!(level() instanceof ServerLevel s)) return;
            var root = new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.MANGROVE_ROOTS.defaultBlockState());
            if (clock < WIND_UP) {
                if (clock % 3 == 0) for (int i = 0; i < 10; i++) {          // a ring where they will come up
                    double a = Math.PI * i / 5 + clock;
                    s.sendParticles(root, at.x + Math.cos(a) * 1.8, at.y + .1, at.z + Math.sin(a) * 1.8, 1, .05, 0, .05, 0);
                }
            } else if (clock == WIND_UP) {
                mode(STRIKE);
                for (int i = 0; i < 9; i++) {
                    double a = Math.PI * 2 * i / 9, r = i % 3 * .8;
                    for (double y = 0; y < 2.4; y += .3) s.sendParticles(root, at.x + Math.cos(a) * r, at.y + y, at.z + Math.sin(a) * r, 2, .08, .05, .08, .02);
                }
                s.playSound(null, BlockPos.containing(at), SoundEvents.MANGROVE_ROOTS_BREAK, getSoundSource(), 1.6f, .6f);
                var hit = new ArrayList<LivingEntity>();
                strike(new AABB(at, at).inflate(1.8, 0, 1.8).expandTowards(0, 1.5, 0), 1.2f, 0, hit);
                for (var e : hit) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 50, 1), WildBeast.this);
            } else if (clock == WIND_UP + 10) mode(CALM);
        }
    }

    /** Strikes everyone in a box who is not already in the list: players, and whoever it is after. */
    void strike(AABB box, float times, double push, List<LivingEntity> done) {
        for (var e : level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && (e instanceof Player || e == getTarget()) && !done.contains(e))) {
            done.add(e);
            if (e.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * times)) e.knockback(push, getX() - e.getX(), getZ() - e.getZ());
        }
    }

    void dust(double wide, int n) {
        if (level() instanceof ServerLevel s) {
            var ground = getBlockStateOn();
            if (!ground.isAir()) s.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + .1, getZ(), n, wide, .1, wide, .15);
        }
    }

    /** Paws the ground, then runs straight at where its target was. A wall stops it. */
    private final class Charge extends Goal {
        private static final int WIND_UP = 24, RUN = 26, REST = 24;
        private final List<LivingEntity> done = new ArrayList<>();
        private int clock, next;
        private Vec3 way = Vec3.ZERO;

        Charge() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            var t = getTarget();
            if (t == null || !t.isAlive() || tickCount < next || !onGround()) return false;
            double far = distanceTo(t);
            return far > 4 && far < 17 && Math.abs(t.getY() - getY()) < 4 && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            return clock < WIND_UP + RUN + REST;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            clock = 0;
            done.clear();
            getNavigation().stop();
            mode(GATHER);
            playSound(voice(0), 1.4f, getVoicePitch() * .8f);
        }

        @Override
        public void stop() {
            mode(CALM);
            next = tickCount + 70 + getRandom().nextInt(60);
        }

        @Override
        public void tick() {
            var t = getTarget();
            if (++clock < WIND_UP) {
                if (t != null && clock < WIND_UP - 6) {
                    getLookControl().setLookAt(t, 30, 30);
                    way = t.position().subtract(position()).multiply(1, 0, 1).normalize();
                }
                face(way);
                if (clock % 5 == 0) dust(.4, 6);
                return;
            }
            if (clock == WIND_UP) mode(STRIKE);
            if (clock < WIND_UP + RUN) {
                face(way);
                double fast = kind == Kind.ROLLIDILLO ? .68 : .6;
                setDeltaMovement(way.x * fast, getDeltaMovement().y, way.z * fast);
                if (clock % 2 == 0) dust(.5, 5);
                strike(getBoundingBox().inflate(.35, 0, .35), 1.4f, 1.6, done);
                if (horizontalCollision && clock > WIND_UP + 2 || isInWater()) {
                    clock = WIND_UP + RUN;
                    dust(.8, 30);
                    playSound(SoundEvents.RAVAGER_STUNNED, .8f, 1);
                }
            }
            if (clock >= WIND_UP + RUN) mode(CALM);
        }
    }

    void face(Vec3 way) {
        if (way.lengthSqr() < 1e-6) return;
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.rotLerp(.35f, getYRot(), yaw));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** Lifts both fists and brings them down: everyone standing near is thrown back, but not someone in mid-jump. */
    private final class Slam extends Goal {
        private static final int WIND_UP = 28, REST = 22;
        private int clock, next;

        Slam() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private double reach() {
            return 3.6 * getScale() + 1;
        }

        @Override
        public boolean canUse() {
            var t = getTarget();
            return t != null && t.isAlive() && tickCount >= next && onGround() && distanceTo(t) < reach() * .85 && Math.abs(t.getY() - getY()) < 3;
        }

        @Override
        public boolean canContinueToUse() {
            return clock < WIND_UP + REST;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            clock = 0;
            getNavigation().stop();
            mode(GATHER);
            playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.2f, .5f);
        }

        @Override
        public void stop() {
            mode(CALM);
            next = tickCount + 30 + getRandom().nextInt(40);
        }

        @Override
        public void tick() {
            if (++clock < WIND_UP) {
                if (getTarget() != null) getLookControl().setLookAt(getTarget(), 20, 20);
                return;
            }
            if (clock == WIND_UP) {
                mode(STRIKE);
                double r = reach();
                var done = new ArrayList<LivingEntity>();
                for (var e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 1, r), e -> e.distanceTo(WildBeast.this) > r || !e.onGround() && !e.isInWater())) done.add(e);
                strike(getBoundingBox().inflate(r, 1, r), 1.3f, 1.3, done);
                dust(r * .5, 90);
                playSound(SoundEvents.GENERIC_EXPLODE.value(), .7f, .7f);
            }
            if (clock == WIND_UP + 10) mode(CALM);
        }
    }

    /** Circles overhead. A Wyvern then dives at where you stood and sits a moment on the ground; a harpy throws gusts and rests after three. */
    private final class Flight extends Goal {
        private final List<LivingEntity> done = new ArrayList<>();
        private int clock = 40, step, casts;
        private double turn;
        private @Nullable Vec3 to;
        private Vec3 aim = Vec3.ZERO;
        /** 0 circling, 1 gathering, 2 diving, 3 resting on the ground. */
        private int part;

        Flight() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void part(int part, int mode) {
            this.part = part;
            step = 0;
            mode(mode);
        }

        @Override
        public void tick() {
            step++;
            boolean dives = kind == Kind.WYVERN;
            setNoGravity(part != 3 && !isInWater());
            var t = getTarget();
            if (part == 3) {
                if (t != null) face(t.position().subtract(position()));
                if (step > (dives ? 38 : 45)) {
                    clock = 40 + getRandom().nextInt(40);
                    part(0, CALM);
                }
                return;
            }
            if (t == null || !t.isAlive()) {
                if (part != 0) part(0, CALM);
                wander();
                return;
            }
            var eye = t.position().add(0, t.getBbHeight() * .6, 0);
            if (part == 0) {
                turn += dives ? .05 : .07;
                double r = dives ? 10 : 8, up = dives ? 7 : 4;
                steer(t.position().add(Math.cos(turn) * r, up, Math.sin(turn) * r), dives ? .5 : .42);
                if (--clock <= 0 && distanceTo(t) < 22 && hasLineOfSight(t)) {
                    part(1, GATHER);
                    playSound(voice(0), 1.6f, getVoicePitch() * 1.2f);
                }
            } else if (part == 1) {
                setDeltaMovement(getDeltaMovement().scale(.7));
                face(eye.subtract(position()));
                if (step < 12) aim = eye;
                if (step < 18) return;
                if (dives) {
                    done.clear();
                    part(2, STRIKE);
                } else {
                    gust(aim);
                    clock = 30 + getRandom().nextInt(25);
                    part(++casts % 3 == 0 ? 3 : 0, CALM);
                }
            } else {
                var way = aim.subtract(position().add(0, getBbHeight() * .4, 0));
                if (step == 1) to = way.normalize();
                setDeltaMovement(to.scale(.95));
                face(to);
                strike(getBoundingBox().inflate(.3), 1.2f, 1.4, done);
                if (step > 3 && (way.dot(to) < 0 || horizontalCollision || verticalCollision) || step > 34) {
                    to = null;
                    dust(1, 12);
                    part(3, CALM);
                }
            }
        }

        private void wander() {
            if (to == null || position().distanceToSqr(to) < 9 || step > 160) {
                step = 0;
                double x = getX() + (getRandom().nextDouble() - .5) * 40, z = getZ() + (getRandom().nextDouble() - .5) * 40;
                if (!level().hasChunkAt(BlockPos.containing(x, 0, z))) return;
                to = new Vec3(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) + 5 + getRandom().nextInt(9), z);
            }
            steer(to, .28);
        }

        private void steer(Vec3 to, double fast) {
            var way = to.subtract(position());
            var v = getDeltaMovement().lerp(way.normalize().scale(Math.min(fast, way.length() * .15)), .16);
            if (horizontalCollision) v = v.add(0, .12, 0);
            setDeltaMovement(v);
            face(part == 0 && getTarget() != null && kind == Kind.HARPY ? getTarget().position().subtract(position()) : v.multiply(1, 0, 1));
        }
    }

    /** Winds through the water, bites what swims there, and turns away for another pass. Out of the water it can only flop about. */
    private final class Swim extends Goal {
        private final List<LivingEntity> done = new ArrayList<>();
        private @Nullable Vec3 to;
        private int clock, away;

        Swim() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            setNoGravity(isInWater());
            if (!isInWater()) {
                if (onGround()) setDeltaMovement((getRandom().nextDouble() - .5) * .3, .35, (getRandom().nextDouble() - .5) * .3);
                return;
            }
            clock++;
            var t = getTarget();
            boolean hunt = t != null && t.isAlive() && (t.isInWater() || t.getVehicle() != null || !level().getFluidState(t.blockPosition()).isEmpty()) && away <= 0;
            if (away > 0) away--;
            if (hunt) {
                to = t.position().add(0, t.getVehicle() == null ? .4 : -.6, 0);
                mode(distanceTo(t) < 7 ? STRIKE : CALM);
                done.clear();
                strike(getBoundingBox().inflate(.35), 1, .6, done);
                if (!done.isEmpty()) {
                    away = 45;
                    to = null;
                    playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1, .6f);
                }
            } else mode(CALM);
            if (to == null || !hunt && (position().distanceToSqr(to) < 6 || clock > 140 || horizontalCollision)) {
                clock = 0;
                var p = blockPosition().offset(getRandom().nextInt(25) - 12, getRandom().nextInt(9) - 5, getRandom().nextInt(25) - 12);
                to = level().getFluidState(p).isEmpty() ? null : Vec3.atCenterOf(p);
                if (to == null) return;
            }
            var way = to.subtract(position());
            var v = getDeltaMovement().lerp(way.normalize().scale(hunt ? .42 : .16), .14);
            if (v.y > 0 && level().getFluidState(blockPosition().above()).isEmpty()) v = v.multiply(1, 0, 1);
            setDeltaMovement(v);
            face(v.multiply(1, 0, 1));
        }
    }

    @Override
    public boolean isPushedByFluid() {
        return kind != Kind.SEA_SERPENT;
    }

    /** A harpy's blast of wind, in a line that the first wall stops. */
    private void gust(Vec3 aim) {
        if (!(level() instanceof ServerLevel s)) return;
        var from = getEyePosition();
        var to = from.add(aim.subtract(from).normalize().scale(24));
        to = s.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        double far = to.distanceTo(from);
        for (double d = 1; d < far; d += .8) {
            var p = from.lerp(to, d / far);
            s.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 1, .12, .12, .12, .01);
            if ((int) (d / .8) % 4 == 0) s.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        playSound(SoundEvents.BREEZE_SHOOT, 1, 1.1f);
        for (var e : s.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1), e -> e.isAlive() && (e instanceof Player || e == getTarget())))
            if (e.getBoundingBox().inflate(.4).clip(from, to).isPresent() && e.hurt(damageSources().indirectMagic(this, this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE)))
                e.knockback(1.1, from.x - e.getX(), from.z - e.getZ());
    }

    // ---- saving and sounds ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("coat", entityData.get(COAT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(COAT, tag.getInt("coat"));
    }

    /** 0: its call, 1: hurt, 2: dying. */
    private SoundEvent voice(int n) {
        return switch (kind) {
            case GOBLIN -> n == 0 ? SoundEvents.PIGLIN_AMBIENT : n == 1 ? SoundEvents.PIGLIN_HURT : SoundEvents.PIGLIN_DEATH;
            case LIZARDMAN -> n == 0 ? SoundEvents.ZOGLIN_AMBIENT : n == 1 ? SoundEvents.ZOGLIN_HURT : SoundEvents.ZOGLIN_DEATH;
            case WERETIGER -> n == 0 ? SoundEvents.POLAR_BEAR_WARNING : n == 1 ? SoundEvents.POLAR_BEAR_HURT : SoundEvents.POLAR_BEAR_DEATH;
            case SAND_BEAST -> n == 0 ? SoundEvents.HOGLIN_ANGRY : n == 1 ? SoundEvents.HOGLIN_HURT : SoundEvents.HOGLIN_DEATH;
            case ROLLIDILLO -> n == 0 ? SoundEvents.ARMADILLO_AMBIENT : n == 1 ? SoundEvents.ARMADILLO_HURT : SoundEvents.ARMADILLO_DEATH;
            case DOSCADON -> n == 0 ? SoundEvents.RAVAGER_ROAR : n == 1 ? SoundEvents.RAVAGER_HURT : SoundEvents.RAVAGER_DEATH;
            case GOLEM -> n == 0 ? SoundEvents.STONE_BREAK : n == 1 ? SoundEvents.IRON_GOLEM_HURT : SoundEvents.IRON_GOLEM_DEATH;
            case SEA_SERPENT -> n == 0 ? SoundEvents.ELDER_GUARDIAN_AMBIENT : n == 1 ? SoundEvents.ELDER_GUARDIAN_HURT : SoundEvents.ELDER_GUARDIAN_DEATH;
            case DIRE_WOLF -> n == 0 ? SoundEvents.WOLF_GROWL : n == 1 ? SoundEvents.WOLF_HURT : SoundEvents.WOLF_DEATH;
            case GIANT_SCORPION, CRYSTAL_BEETLE -> n == 0 ? SoundEvents.SPIDER_AMBIENT : n == 1 ? SoundEvents.SPIDER_HURT : SoundEvents.SPIDER_DEATH;
            case HORNED_TOAD -> n == 0 ? SoundEvents.FROG_AMBIENT : n == 1 ? SoundEvents.FROG_HURT : SoundEvents.FROG_DEATH;
            case REEF_CRAB -> n == 0 ? SoundEvents.TURTLE_SHAMBLE : n == 1 ? SoundEvents.TURTLE_HURT : SoundEvents.TURTLE_DEATH;
            case MANDRAGORA -> n == 0 ? SoundEvents.WITCH_AMBIENT : n == 1 ? SoundEvents.WITCH_HURT : SoundEvents.WITCH_DEATH;
            case IRON_BOAR -> n == 0 ? SoundEvents.HOGLIN_AMBIENT : n == 1 ? SoundEvents.HOGLIN_HURT : SoundEvents.HOGLIN_DEATH;
            case OGRE -> n == 0 ? SoundEvents.PIGLIN_BRUTE_AMBIENT : n == 1 ? SoundEvents.PIGLIN_BRUTE_HURT : SoundEvents.PIGLIN_BRUTE_DEATH;
            case POWDER_IMP -> n == 0 ? SoundEvents.VEX_AMBIENT : n == 1 ? SoundEvents.VEX_HURT : SoundEvents.VEX_DEATH;
            case HOLLOW_MAIL -> n == 0 ? SoundEvents.ARMOR_EQUIP_CHAIN.value() : n == 1 ? SoundEvents.IRON_GOLEM_DAMAGE : SoundEvents.ITEM_BREAK;
            case BONE_PIPER -> n == 0 ? SoundEvents.SKELETON_AMBIENT : n == 1 ? SoundEvents.SKELETON_HURT : SoundEvents.SKELETON_DEATH;
            case LANTERN_LURKER -> n == 0 ? SoundEvents.FROG_LONG_JUMP : n == 1 ? SoundEvents.ZOGLIN_HURT : SoundEvents.ZOGLIN_DEATH;
            case PRISM_SPINNER -> n == 0 ? SoundEvents.AMETHYST_BLOCK_CHIME : n == 1 ? SoundEvents.SPIDER_HURT : SoundEvents.SPIDER_DEATH;
            case RUNE_SENTRY -> n == 0 ? SoundEvents.BEACON_AMBIENT : n == 1 ? SoundEvents.DEEPSLATE_BREAK : SoundEvents.BEACON_DEACTIVATE;
            case CINDER_WRAITH -> n == 0 ? SoundEvents.BLAZE_AMBIENT : n == 1 ? SoundEvents.BLAZE_HURT : SoundEvents.BLAZE_DEATH;
            case FROST_MOTH -> n == 0 ? SoundEvents.SNOW_STEP : n == 1 ? SoundEvents.BAT_HURT : SoundEvents.BAT_DEATH;
            case DUST_DJINN -> n == 0 ? SoundEvents.HUSK_AMBIENT : n == 1 ? SoundEvents.HUSK_HURT : SoundEvents.HUSK_DEATH;
            case BRAMBLE_STAG -> n == 0 ? SoundEvents.CHERRY_LEAVES_STEP : n == 1 ? SoundEvents.HORSE_HURT : SoundEvents.HORSE_DEATH;
            case MANA_LEECH -> n == 0 ? SoundEvents.SLIME_SQUISH_SMALL : n == 1 ? SoundEvents.SLIME_HURT_SMALL : SoundEvents.SLIME_DEATH_SMALL;
            case VEIL_STRIDER -> n == 0 ? SoundEvents.ENDERMAN_AMBIENT : n == 1 ? SoundEvents.ENDERMAN_HURT : SoundEvents.ENDERMAN_DEATH;
            case HARPY, WYVERN -> n == 0 ? SoundEvents.PHANTOM_AMBIENT : n == 1 ? SoundEvents.PHANTOM_HURT : SoundEvents.PHANTOM_DEATH;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return voice(0);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return voice(1);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return voice(2);
    }

    @Override
    public float getVoicePitch() {
        float own = switch (kind) {
            case GOBLIN -> 1.5f;
            case WERETIGER -> 1.35f;
            case ROLLIDILLO, WYVERN, HORNED_TOAD, OGRE, CRYSTAL_BEETLE -> .6f;
            case MANDRAGORA, POWDER_IMP -> 1.6f;
            case SAND_BEAST, DOSCADON, GOLEM, SEA_SERPENT, DIRE_WOLF, GIANT_SCORPION, REEF_CRAB, HOLLOW_MAIL, DUST_DJINN, BRAMBLE_STAG, LANTERN_LURKER -> .75f;
            default -> 1;
        };
        return Mth.clamp(super.getVoicePitch() * own / Mth.sqrt(getScale()), .4f, 2);
    }
}
