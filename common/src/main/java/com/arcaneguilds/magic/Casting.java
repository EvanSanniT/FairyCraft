package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.config.ServerSettings;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.behavior.BehaviorContext;
import com.arcaneguilds.magic.behavior.BehaviorMath;
import com.arcaneguilds.magic.behavior.BehaviorRegistry;
import com.arcaneguilds.magic.behavior.SpellBehavior;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.Elements;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import dev.architectury.networking.NetworkManager;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static com.arcaneguilds.magic.CastTargets.*;

/**
 * Server-side spell cast runtime: wind-ups, data-driven {@link BehaviorRegistry} dispatch,
 * active shields/walls/forms/holds, travelling {@link SpellShot} clashes & struggles, and trap
 * break-free handling.
 */
public final class Casting {
    private Casting() {}

    private record Tell(MoveDef move, long start, int windup, int revision, LivingEntity target, Vec3 floor) {}

    private static final class Form {
        final MoveDef move;
        final long until;
        boolean spent;

        Form(MoveDef move, long until) {
            this.move = move;
            this.until = until;
        }
    }

    /** A solid magic wall: Ice-Make: Shield's floating ice, or standing rock/script walls. */
    private static final class Guard {
        final ServerPlayer owner;
        final MoveDef move;
        final Vec3 center, normal;
        final double radius, halfHeight;
        final long until;
        final List<IceWallPart> parts;
        final int maxHits;
        int hits;

        Guard(ServerPlayer owner, MoveDef move, Vec3 center, Vec3 normal, double radius, double halfHeight,
              long until, int hits, List<IceWallPart> parts) {
            this.owner = owner;
            this.move = move;
            this.center = center;
            this.normal = normal;
            this.radius = radius;
            this.halfHeight = halfHeight;
            this.until = until;
            this.maxHits = hits;
            this.hits = hits;
            this.parts = parts;
        }

        boolean covers(double horizontal, double vertical) {
            return Math.abs(horizontal) <= radius && Math.abs(vertical) <= halfHeight;
        }
    }

    /** Timed damage-over-time hold (Water Lock, Dark Écriture: Pain, Sensory Link). */
    private static final class Hold {
        final MoveDef move;
        final LivingEntity target;
        final int interval;
        final long until;
        final boolean resetImmunity, linkShare;
        final float spellMult;
        long next;

        Hold(MoveDef move, LivingEntity target, int interval, long next, long until,
             boolean resetImmunity, boolean linkShare, float spellMult) {
            this.move = move;
            this.target = target;
            this.interval = interval;
            this.next = next;
            this.until = until;
            this.resetImmunity = resetImmunity;
            this.linkShare = linkShare;
            this.spellMult = spellMult;
        }
    }

    /** Multi-wave rain burst (Maguilty Rays). */
    private static final class Rain {
        final MoveDef move;
        final Vec3 at;
        final double radius;
        final float damagePerWave, spellMult;
        final int interval;
        final boolean resetImmunity;
        int wavesLeft;
        long nextDue;

        Rain(MoveDef move, Vec3 at, double radius, float damagePerWave, int waves, int interval,
             long nextDue, boolean resetImmunity, float spellMult) {
            this.move = move;
            this.at = at;
            this.radius = radius;
            this.damagePerWave = damagePerWave;
            this.wavesLeft = waves;
            this.interval = interval;
            this.nextDue = nextDue;
            this.resetImmunity = resetImmunity;
            this.spellMult = spellMult;
        }
    }

    /** A fast-moving bolt or lane wave that crosses the battlefield tick-by-tick and can clash mid-air. */
    private static final class SpellShot {
        final MoveDef move;
        final ServerPlayer owner;
        final long stamp;
        final Vec3 origin;
        Vec3 direction;
        int bounces;
        final double speed, width, maxDistance, domeRadius;
        final LivingEntity target;
        final int homingDuration;
        /** Step 2.16: where the target stood at the cast, and how hard the shot turns after it (1 = fully). */
        final Vec3 lockAt;
        final double turn;
        final boolean pierce, domeOnEnd, perTickFx, resetImmunity;
        final int maxTargets;
        final float spellMult;
        final Set<LivingEntity> struck;
        final Map<LivingEntity, Integer> castHits;
        Vec3 pos;
        double traveled;
        int age;
        float damage;
        boolean struggling;
        WeaponArts.Round weaponRound;

        SpellShot(MoveDef move, ServerPlayer owner, long stamp, Vec3 origin, Vec3 direction, double speed,
                  double width, double maxDistance, LivingEntity target, int homingDuration, boolean pierce,
                  boolean domeOnEnd, double domeRadius, int maxTargets, float damage, float spellMult,
                  Map<LivingEntity, Integer> castHits) {
            this.move = move;
            this.owner = owner;
            this.stamp = stamp;
            this.origin = origin;
            this.pos = origin;
            this.direction = direction;
            this.speed = speed;
            this.width = width;
            this.maxDistance = maxDistance;
            this.target = target;
            this.homingDuration = homingDuration;
            this.lockAt = target == null ? null : body(target);
            this.turn = target == null ? 1.0
                    : com.arcaneguilds.magic.progress.Mastery.homingTurn(move,
                            com.arcaneguilds.magic.progress.Mastery.level(state(owner), move));
            this.pierce = pierce;
            this.domeOnEnd = domeOnEnd;
            this.domeRadius = domeRadius;
            this.maxTargets = maxTargets;
            this.damage = damage;
            this.spellMult = spellMult;
            this.struck = Collections.newSetFromMap(new IdentityHashMap<>());
            this.castHits = castHits;
            this.perTickFx = move.behavior().flag("per_tick_fx", false);
            this.resetImmunity = move.behavior().flag("reset_immunity", false);
            this.bounces = target == null ? Math.clamp(move.behavior().integer("ricochets", 0), 0, 1) : 0;
        }
    }

    private record Roar(Context cast, ServerLevel level, double power) {
        boolean valid() {
            return cast.p.isAlive() && !cast.p.isSpectator() && cast.p.serverLevel() == level
                    && cast.d.revision == cast.t.revision;
        }

        void land(double remaining) {
            if (valid() && power > 0 && remaining > 0)
                com.arcaneguilds.magic.behavior.ConeBehavior.land(cast, remaining / power);
        }

        SpellShot contender() {
            return new SpellShot(cast.m, cast.p, cast.time, cast.a, cast.dir, 0, 0, 0, null, 0,
                    false, false, 0, cast.m.maxTargets(), (float) power, 1, null);
        }
    }

    /** Head-on clash struggle frozen for 10 ticks while casters may recast moves to add power. */
    private static final class Struggle {
        final SpellShot a, b;
        final Vec3 point;
        final long endsAt;
        final Roar roarA, roarB;
        float powerA, powerB;

        Struggle(SpellShot a, SpellShot b, Vec3 point, long endsAt) {
            this(a, b, point, endsAt, null, null);
        }

        Struggle(SpellShot a, SpellShot b, Vec3 point, long endsAt, Roar roarA, Roar roarB) {
            this.a = a;
            this.b = b;
            this.point = point;
            this.endsAt = endsAt;
            this.roarA = roarA;
            this.roarB = roarB;
            this.powerA = a.damage;
            this.powerB = b.damage;
        }
    }

    /** Second pulse queued slightly after release (Storm Shred's follow-up wind crescent). */
    private record QueuedShot(MoveDef move, Vec3 origin, Vec3 direction, double width, float damage, float spellMult,
                              long due, Map<LivingEntity, Integer> sharedHits) {}

    private static final class CasterState {
        Tell pending;
        Form form;
        Guard guard;
        Aura aura;
        Long fizzled;
        List<Hold> holds;
        List<Delayed> delayed;
        List<Rain> rains;
        List<Sweep> sweeps;
        List<Landing> landings;
        List<SpellShot> shots;
        List<QueuedShot> queued;
        ArrayDeque<HealthLoss> healthLoss;
        float healthBeforeHit = -1;
        long sampledAt;
        long memoryUntil, enemyMoveUntil;
        String enemyMove;
        UUID kegTarget, tollTarget;
        long kegUntil, tollUntil;
        /** The copied move whose icon everyone currently sees over this Memory-Make mage's hand. */
        String memoryShown;
        long originUntil;
        float originRegen;
        int originDiscount;

        boolean empty() {
            return kegTarget == null && tollTarget == null && pending == null && form == null && guard == null && aura == null
                    && fizzled == null && holds == null && delayed == null && rains == null
                    && sweeps == null && landings == null && shots == null && queued == null
                    && healthLoss == null && healthBeforeHit < 0 && memoryUntil == 0
                    && enemyMove == null && originUntil == 0 && memoryShown == null;
        }
    }

    private static final net.minecraft.resources.ResourceLocation TIME_SLOW = ArcaneGuilds.id("time_slow");
    private static final Map<LivingEntity, Long> timeSlows = new WeakHashMap<>();

    private static void expireTimeSlows(MinecraftServer server) {
        long time = server.overworld().getGameTime();
        timeSlows.entrySet().removeIf(entry -> {
            var target = entry.getKey();
            if (!(target.level() instanceof ServerLevel level) || level.getServer() != server) return false;
            if (target.isAlive() && time < entry.getValue()) return false;
            var speed = target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(TIME_SLOW);
            return true;
        });
    }

    private record HealthLoss(long tick, float amount) {}
    private static final int HEALTH_HISTORY_TICKS = 60;

    /** Observe health before the engine applies damage, then record the actual HP difference. */
    static void observeDamage(ServerPlayer player) {
        var st = casters.computeIfAbsent(player.getUUID(), ignored -> new CasterState());
        long now = now(player);
        reconcileDamage(player, st, now);
        st.healthBeforeHit = player.getHealth();
        st.sampledAt = now;
    }

    private static void reconcileDamage(ServerPlayer player, CasterState st, long time) {
        if (st.healthBeforeHit >= 0) {
            float lost = st.healthBeforeHit - player.getHealth();
            st.healthBeforeHit = -1;
            if (lost > 0) {
                if (st.healthLoss == null) st.healthLoss = new ArrayDeque<>();
                if (!st.healthLoss.isEmpty() && st.healthLoss.peekLast().tick() == st.sampledAt)
                    lost += st.healthLoss.removeLast().amount();
                st.healthLoss.addLast(new HealthLoss(st.sampledAt, lost));
            }
        }
        if (st.healthLoss == null) return;
        while (!st.healthLoss.isEmpty() && time - st.healthLoss.peekFirst().tick() >= HEALTH_HISTORY_TICKS)
            st.healthLoss.removeFirst();
        if (st.healthLoss.isEmpty()) st.healthLoss = null;
    }

    private static int manaCost(ServerPlayer p, MagicData d, MoveDef m) {
        if (isWeaponArt(p, m)) return 15;
        var st = casters.get(p.getUUID());
        int discount = st != null && now(p) < st.originUntil ? st.originDiscount : 0;
        return Math.max(0, com.arcaneguilds.magic.progress.Mastery.cost(d, m) - discount);
    }

    public static float manaRegenMultiplier(ServerPlayer p) {
        // Step 4.11 (Evan, Dec 18): no Mana regen in Edolas except while lacrima food is working.
        if (com.arcaneguilds.world.edolas.EdolasMagic.inEdolas(p)
                && !com.arcaneguilds.world.edolas.lacrima.LacrimaFoodItem.fed(p)) return 0;
        var st = casters.get(p.getUUID());
        float pulse = com.arcaneguilds.quest.FaceCountdown.regenShare(p);      // step 4.15: a Face went off
        return (st != null && now(p) < st.originUntil ? 1 + st.originRegen : 1) * pulse * Nature.regen(p)
                * com.arcaneguilds.quest.CursedRequests.regenShare(p);
    }

    private static boolean isWeaponArt(ServerPlayer p, MoveDef m) {
        return m.behavior().flag("item", false) && m.id().equals(artId(p));
    }

    private static String artId(ServerPlayer p) {
        MoveDef art = WeaponArts.art(WeaponArts.drawn(p));
        return art == null ? null : art.id();
    }

    private static void commitCost(ServerPlayer p, MagicData d, MoveDef m, long now, int cost) {
        int base = isWeaponArt(p, m) ? 120 : com.arcaneguilds.magic.progress.Mastery.cooldownTicks(d, m);
        int cooldown = (int) Math.round(base * ServerSettings.cooldownMultiplier());
        if (!isWeaponArt(p, m)) {
            // The further a mage is, the shorter the wait; a fair duel counts both at its even level.
            var fair = com.arcaneguilds.land.Duels.fairTerms(p);
            cooldown = com.arcaneguilds.magic.balance.FairFights.grownCooldown(m, cooldown,
                    fair != null ? Math.min(fair.prestige(), d.prestige()) : d.prestige(), fair != null ? fair.level() : d.level(),
                    com.arcaneguilds.magic.progress.StatPower.haste(FairDuel.speed(p, d), d.schoolId()));
        }
        d.commit(m.id(), cost, ItemUpgrades.cooldown(p, m, cooldown), now);
    }

    static void rememberEnemyMove(ServerPlayer victim, MoveDef move, long time) {
        if (state(victim).school != School.MEMORY_MAKE) return;
        var st = casters.computeIfAbsent(victim.getUUID(), ignored -> new CasterState());
        st.enemyMove = move.id();
        st.enemyMoveUntil = time + 200;
    }

    /**
     * Evan (Dec 13): while Memory Copy holds a spell, its icon floats over the mage's hand for everyone (your own
     * HUD names it), so you know what you'll fire and the enemy sees it coming.
     */
    /** The move id whose icon shows over {@code p}'s hand (Memory Copy holds it), or null. For tests and HUD checks. */
    public static String memoryIcon(ServerPlayer p) {
        var st = casters.get(p.getUUID());
        return st == null ? null : st.memoryShown;
    }

    private static void showMemory(ServerPlayer p, CasterState st, long time) {
        MoveDef copy = copiedAttack(st, time);
        String id = copy == null ? null : copy.id();
        if (java.util.Objects.equals(id, st.memoryShown)) return;
        Vec3 at = p.getEyePosition();
        if (st.memoryShown != null) {
            MoveDef old = MagicKits.active().move(st.memoryShown);
            if (old != null) fx(p, old, "memory_end", at, at, 1, 1);
        }
        st.memoryShown = id;
        if (copy != null) fx(p, copy, "memory", at, at,
                (int) Math.max(1, Math.min(st.memoryUntil, st.enemyMoveUntil) - time), 1);
    }

    private static MoveDef copiedAttack(CasterState st, long time) {
        if (time >= st.memoryUntil || time >= st.enemyMoveUntil || st.enemyMove == null) return null;
        return copyOf(MagicKits.active().move(st.enemyMove));
    }

    static boolean copies(MoveDef move) {
        return copyOf(move) != null;
    }

    /** Test helper: this Memory Make mage was just hit by {@code move} and fires their copy of it now. */
    static void copyForTest(ServerPlayer p, MoveDef move) {
        long time = now(p);
        rememberEnemyMove(p, move, time);
        casters.get(p.getUUID()).memoryUntil = time + 200;
        castPoolForTest(p, MagicKits.active().move("arcaneguilds:memory_copy"));
    }

    /** The weaker copy Memory Copy throws back, or null for what can't be copied (forms, self-hurting spells...). */
    private static MoveDef copyOf(MoveDef original) {
        if (original == null || original.damage() <= 0 || original.behavior().flag("form_only", false)
                && !ItemKits.isItemSpell(original)) return null;   // a gun's or key's spell can be copied, a beast form's can't
        BehaviorDef b = original.behavior();
        if (b.num("self_damage", 0) > 0 || b.integer("form_ticks", 0) > 0
                || !b.text("required_form", "").isBlank()) return null;
        switch (b.type()) {
            case KnownBehaviors.STRIKE, KnownBehaviors.CONE, KnownBehaviors.BURST, KnownBehaviors.BIND,
                    KnownBehaviors.RAIN, KnownBehaviors.LANE, KnownBehaviors.PROJECTILE, KnownBehaviors.HITSCAN,
                    KnownBehaviors.DELAYED_BURST, KnownBehaviors.SUMMON, KnownBehaviors.DASH, KnownBehaviors.BLINK -> { }
            default -> { return null; }
        }
        var tuning = new HashMap<>(b.params());
        for (String key : List.of("follow_up_damage", "melee_damage")) {
            if (tuning.get(key) instanceof Number damage) tuning.put(key, damage.doubleValue() * .7);
        }
        return new MoveDef(original.id(), original.school(), original.slot(), original.role(), original.shape(),
                original.charge(), original.windupTicks(), original.cost(), original.cooldownTicks(), original.damage() * .7,
                original.range(), original.radius(), original.maxTargets(), original.requiresItems(), original.inventoryFocus(),
                original.form(), original.title(), BehaviorDef.of(b.type(), tuning), original.fx(), original.element(),
                original.damageType(), original.signature());
    }

    private static boolean replay(ServerPlayer p, MagicData d, MoveDef copied, long time) {
        MoveDef copy = FairDuel.grown(p, d, copied);
        var behavior = BehaviorRegistry.get(copy.behavior().type());
        if (behavior == null) return false;
        LivingEntity target = copy.behavior().flag("require_target", false) ? lock(p, copy.range()) : null;
        Vec3 floor = copy.behavior().flag("require_ground", false) ? ground(p, copy.range()) : null;
        var pre = behavior.preCast(p, copy, copy.behavior(), target, floor, null, false);
        if (!pre.allowed()) {
            if (pre.hint() != null) hint(p, copy.title() + ": " + pre.hint());
            return false;
        }
        // The copy goes the same way as the real spell, techniques included, or some of them would only look like it.
        var ctx = new Context(p, d, copy, new Tell(copy, time, 0, d.revision, pre.target(), pre.floor()), time);
        if (!Part8Combat.direct(ctx) && !behavior.execute(ctx)) return false;
        Part8Combat.cast(ctx);
        return true;
    }

    private static final Map<UUID, CasterState> casters = new HashMap<>();

    private static final class Slot<V> {
        private final java.util.function.Function<CasterState, V> read;
        private final java.util.function.BiConsumer<CasterState, V> write;

        Slot(java.util.function.Function<CasterState, V> read, java.util.function.BiConsumer<CasterState, V> write) {
            this.read = read;
            this.write = write;
        }

        V get(ServerPlayer p) {
            var s = casters.get(p.getUUID());
            return s == null ? null : read.apply(s);
        }

        V put(ServerPlayer p, V value) {
            var s = casters.computeIfAbsent(p.getUUID(), k -> new CasterState());
            V old = read.apply(s);
            write.accept(s, value);
            return old;
        }

        V remove(ServerPlayer p) {
            var s = casters.get(p.getUUID());
            if (s == null) return null;
            V old = read.apply(s);
            write.accept(s, null);
            if (s.empty()) casters.remove(p.getUUID());
            return old;
        }

        V computeIfAbsent(ServerPlayer p, java.util.function.Function<? super ServerPlayer, ? extends V> make) {
            V v = get(p);
            if (v == null) {
                v = make.apply(p);
                put(p, v);
            }
            return v;
        }

        List<V> values() {
            var out = new ArrayList<V>();
            for (var s : casters.values()) {
                V v = read.apply(s);
                if (v != null) out.add(v);
            }
            return out;
        }

        boolean isEmpty() {
            for (var s : casters.values()) if (read.apply(s) != null) return false;
            return true;
        }
    }

    private static final Slot<List<Hold>> holds = new Slot<>(s -> s.holds, (s, v) -> s.holds = v);

    private record Delayed(MoveDef move, Vec3 at, double radius, float damage, float spellMult, long due) {}

    private static final Slot<List<Delayed>> delayed = new Slot<>(s -> s.delayed, (s, v) -> s.delayed = v);

    private static final class Aura {
        final MoveDef move;
        final long until;
        int plates;
        String rememberedDamage;
        boolean triggered;

        Aura(MoveDef move, long until) {
            this.move = move;
            this.until = until;
            this.plates = move.behavior().integer("plates", 0);
        }
    }

    private static final Slot<Aura> auras = new Slot<>(s -> s.aura, (s, v) -> s.aura = v);

    public static final int WATER_LOCK_TICKS = 60, NET_TICKS = 40, MAIL_TICKS = 60, PALACE_DELAY = 15,
            ROCK_WALL_TICKS = 60, PAIN_TICKS = 40, REFLECT_TICKS = 40, SCRIPT_GUARD_TICKS = 60,
            X_FORMATION_TICKS = 80, CAT_FORM_TICKS = 40, PENGUIN_FORM_TICKS = 16, PENGUIN_DELAY = 6,
            GRAVITY_TICKS = 40, CHARIOT_DELAY = 10;

    private record Sweep(MoveDef move, Vec3 from, Vec3 to, double width, float damage, float spellMult, long start, int ticks,
                         int targetCap, Set<LivingEntity> struck) {}

    private static final Slot<List<Sweep>> sweeps = new Slot<>(s -> s.sweeps, (s, v) -> s.sweeps = v);

    private record Landing(MoveDef move, LivingEntity target, float damage, float spellMult, long at, boolean resetImmunity) {}

    private static final Slot<List<Landing>> landings = new Slot<>(s -> s.landings, (s, v) -> s.landings = v);

    public static final float FORM_DRAIN = 4;
    /** Step 2.11 pick 5: Slowness II after a full form runs out of Mana (3 s). */
    public static final int EXHAUST_TICKS = 60;
    /** Step 2.11 pick 1: how far the full-form entrance shockwave pushes enemies, and how hard. */
    public static final double ENTRANCE_RADIUS = 4.0, ENTRANCE_PUSH = 1.1;
    private static final net.minecraft.resources.ResourceLocation FORM_SCALE_ID =
            com.arcaneguilds.core.ArcaneGuilds.id("form_scale");

    /** Ensures {@code FORM_SCALE_ID} never lingers on attributes once no form is active. */
    public static void syncScale(ServerPlayer p) {
        if (p != null && forms.get(p) == null) setFormScale(p, 1.0);
    }
    static void setFormScale(ServerPlayer p, double scale) {
        var attr = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        if (attr == null) return;
        attr.removeModifier(FORM_SCALE_ID);
        if (Math.abs(scale - 1.0) > 1e-3)
            attr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(FORM_SCALE_ID,
                    scale - 1.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    /**
     * Step 2.11 pick 1: entering a full form sends out a shockwave that pushes nearby enemies back (no damage,
     * never terrain) and shows the burst to everyone around.
     */
    public static int entrance(ServerPlayer p, MoveDef form) {
        Vec3 at = p.position();
        int pushed = 0;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(at, at).inflate(ENTRANCE_RADIUS))) {
            if (e == p || !enemy(p, e) || e.distanceToSqr(at) > ENTRANCE_RADIUS * ENTRANCE_RADIUS) continue;
            e.knockback(ENTRANCE_PUSH, at.x - e.getX(), at.z - e.getZ());
            e.hurtMarked = true;
            pushed++;
        }
        fx(p, form, "hit", at.add(0, .1, 0), at.add(0, 1.1, 0), 14, ENTRANCE_RADIUS);
        return pushed;
    }
    public static final float SHIELD_DRAIN = 0, SHIELD_HIT_COST = 0;
    public static final int SHIELD_HIT_LIMIT = 2;
    /** Defense can make a wall stand at most this share of its own wait, so nobody stands behind one for good. */
    private static final double GUARD_SHARE = .6;
    public static final double SHOT_SPEED = 2.0;
    /** Grounded walls (Iron Rock Wall, Solid Script: Guard) share Ice-Make: Shield's reach and height. */
    public static final double ROCK_REACH = IceGuard.REACH, ROCK_HALF_HEIGHT = IceGuard.HEIGHT;
    private static final int FORM_TICKS = 24000;
    private static final int STRUGGLE_TICKS = 10;

    /** Break-free combat constant (Step 2.1 Part C #12). */
    public static final float BREAK_FREE_COST = 15f;
    public static final int BREAK_FREE_COOLDOWN = 40;

    private static final Slot<Tell> pending = new Slot<>(s -> s.pending, (s, v) -> s.pending = v);
    private static final Slot<Form> forms = new Slot<>(s -> s.form, (s, v) -> s.form = v);
    private static final Slot<Guard> guards = new Slot<>(s -> s.guard, (s, v) -> s.guard = v);
    private static final Slot<List<SpellShot>> shots = new Slot<>(s -> s.shots, (s, v) -> s.shots = v);
    private static final Slot<List<QueuedShot>> queued = new Slot<>(s -> s.queued, (s, v) -> s.queued = v);
    private static final Slot<List<Rain>> rains = new Slot<>(s -> s.rains, (s, v) -> s.rains = v);
    private static final Slot<Long> fizzled = new Slot<>(s -> s.fizzled, (s, v) -> s.fizzled = v);

    private static final List<Struggle> struggles = new ArrayList<>();
    private static final List<Roar> roars = new ArrayList<>();
    private static final Map<UUID, Long> breakFreeReady = new HashMap<>();

    private static final class BreakMash {
        int count;
        long windowEnd;
    }

    private static final Map<UUID, BreakMash> breakFreeMashes = new HashMap<>();

    /** Step 2.14: the Arsenal item each player has drawn (its loadout is up), and when they may swap again. */
    private static final Map<UUID, String> drawnItems = new HashMap<>();
    private static final Map<UUID, Long> itemSwapReady = new HashMap<>();
    private static final Map<UUID, Long> dodgePassUntil = new HashMap<>();
    private static final Map<UUID, Integer> dodgePreferred = new HashMap<>();
    private static final Map<UUID, String> dodgeDirs = new HashMap<>();
    public static final int ITEM_SWAP_TICKS = 10;
    public static final int BREAK_FREE_PRESSES = 3, BREAK_FREE_WINDOW = 20;

    private record Pin(Vec3 anchor, long until, boolean heavyGravity, MoveDef source, boolean stun, long duration,
                       int hitsTaken) {}

    private static final Map<LivingEntity, Pin> pins = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> holdFreeUntil = new WeakHashMap<>();
    private static boolean forwardingLink;

    /** True while {@code target} is inside the 1.5 s (30 ticks) post-hold free window. */
    public static boolean isHoldImmune(LivingEntity target, long now) {
        if (target == null) return false;
        Long until = holdFreeUntil.get(target);
        if (until == null) return false;
        if (now >= until) {
            holdFreeUntil.remove(target);
            return false;
        }
        return true;
    }

    public static boolean holdFree(LivingEntity target) {
        if (target == null || target.getServer() == null) return false;
        return isHoldImmune(target, target.getServer().overworld().getGameTime());
    }

    private static void startFreeWindow(LivingEntity target, long time) {
        if (target == null || !target.isAlive()) return;
        holdFreeUntil.put(target, time + com.arcaneguilds.magic.balance.FairFights.FREE_WINDOW_TICKS);
        if (target.level() instanceof ServerLevel sl) {
            var n = new CompoundTag();
            n.putString("phase", "hold_free");
            n.putInt("target", target.getId());
            n.putDouble("x", target.getX());
            n.putDouble("y", target.getY() + target.getBbHeight() * 0.5);
            n.putDouble("z", target.getZ());
            n.putInt("ticks", com.arcaneguilds.magic.balance.FairFights.FREE_WINDOW_TICKS);
            ModNetwork.broadcastEffect(sl, target.position(), n);
        }
    }

    /**
     * PvP 3-hit break (Fair Fights v3): a held player in a long hold (&gt; 2 s) breaks free on the 3rd attacker hit
     * and receives the 1.5 s free window. Returns true if the hit broke the hold.
     */
    public static boolean onHeldHit(LivingEntity target, DamageSource source) {
        if (!(target instanceof ServerPlayer sp) || target.getServer() == null || source == null) return false;
        boolean attacker = source.getEntity() instanceof LivingEntity
                || source.getDirectEntity() instanceof LivingEntity
                || (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile proj
                && proj.getOwner() instanceof LivingEntity);
        if (!attacker) return false;
        long time = target.getServer().overworld().getGameTime();
        Pin pin = pins.get(sp);
        if (pin == null || time >= pin.until) return false;
        if (pin.duration <= com.arcaneguilds.magic.balance.FairFights.LONG_HOLD_TICKS) return false;
        int nextHits = pin.hitsTaken + 1;
        if (nextHits >= com.arcaneguilds.magic.balance.FairFights.LONG_HOLD_BREAK_HITS) {
            pins.remove(sp);
            MoveDef fxMove = clearHoldsOn(sp);
            if (fxMove == null) fxMove = pin.source;
            if (fxMove != null) fx(sp, fxMove, "breakfree", body(sp), body(sp).add(0, 1, 0), 12, 1);
            startFreeWindow(sp, time);
            hint(sp, "Hold shattered after 3 hits!");
            if (sp.connection != null) ModNetwork.sync(sp);
            return true;
        }
        pins.put(sp, new Pin(pin.anchor, pin.until, pin.heavyGravity, pin.source, pin.stun, pin.duration, nextHits));
        return false;
    }

    /** Public read/test helper matching the enforced HUD cooldown floor. */
    public static int displayCooldown(MagicData d, MoveDef m) {
        int base = com.arcaneguilds.magic.progress.Mastery.cooldownTicks(d, m);
        int scaled = (int) Math.round(base * ServerSettings.cooldownMultiplier());
        return com.arcaneguilds.magic.balance.FairFights.grownCooldown(m, scaled, d.prestige(), d.level(),
                com.arcaneguilds.magic.progress.StatPower.haste(
                        d.stat(com.arcaneguilds.magic.progress.Stat.SPEED), d.schoolId()));
    }

    /** Test helper to apply a timed hold through the exact same free-window rules. */
    public static void applyHoldForTest(LivingEntity target, long durationTicks, MoveDef source) {
        if (target == null || target.getServer() == null) return;
        long now = target.getServer().overworld().getGameTime();
        pin(target, now + durationTicks, false, source, false);
    }

    /** Test helper: {@code caster} has Sensory Link on all of these at once, for {@code ticks}, with no damage of its own. */
    public static void linkForTest(ServerPlayer caster, MoveDef link, int ticks, LivingEntity... targets) {
        long time = now(caster);
        for (var target : targets)
            holds.computeIfAbsent(caster, k -> new ArrayList<>())
                    .add(new Hold(link, target, ticks * 2, time + ticks * 2L, time + ticks, false, true, 1));
    }

    static void pin(LivingEntity target, long until, boolean heavyGravity, MoveDef source) {
        boolean stun = source != null && source.behavior().integer("stun_ticks", 0) > 0;
        pin(target, until, heavyGravity, source, stun);
    }

    static void pin(LivingEntity target, long until, boolean heavyGravity, MoveDef source, boolean stun) {
        if (!target.isAlive() || target.getServer() == null) return;
        long time = target.getServer().overworld().getGameTime();
        isPinned(target); // a hold that ran out this very tick starts its free window first
        if (isHoldImmune(target, time)) return;
        // A new hold never replaces one that is still running, or two holds in turn would skip the free window.
        // The one exception is a single hit that both stuns and binds: its longer part counts.
        Pin held = pins.get(target);
        if (held != null && time < held.until
                && !(held.source == source && held.until - held.duration == time && until > held.until)) return;
        setPin(target, until, heavyGravity, source, stun, time);
    }

    /** Iced Shell seals its target whatever else is holding it, free window or not. */
    static void sealPin(LivingEntity target, long until, MoveDef source) {
        if (!target.isAlive() || target.getServer() == null) return;
        setPin(target, until, false, source, true, target.getServer().overworld().getGameTime());
    }

    private static void setPin(LivingEntity target, long until, boolean heavyGravity, MoveDef source, boolean stun,
                               long time) {
        long duration = Math.max(1L, until - time);
        pins.put(target, new Pin(target.position(), until, heavyGravity, source, stun, duration, 0));
        if (target instanceof ServerPlayer sp && sp.connection != null) ModNetwork.sync(sp);
    }

    public static boolean isPinned(LivingEntity living) {
        var pin = pins.get(living);
        if (pin == null) return false;
        long time = living.getServer() == null ? 0 : living.getServer().overworld().getGameTime();
        if (!living.isAlive() || time >= pin.until) {
            pins.remove(living);
            if (living.isAlive()) startFreeWindow(living, time);
            return false;
        }
        return true;
    }

    public static boolean isStunned(LivingEntity living) {
        return stunned(living);
    }

    private static boolean stunned(LivingEntity living) {
        if (!isPinned(living)) return false;
        var pin = pins.get(living);
        return pin.stun || (pin.source != null && pin.source.behavior().integer("stun_ticks", 0) > 0);
    }

    public static int breakFreeCooldown(ServerPlayer p) {
        long ready = breakFreeReady.getOrDefault(p.getUUID(), 0L);
        return (int) Math.clamp(ready - now(p), 0L, BREAK_FREE_COOLDOWN);
    }

    /**
     * Step 2.2 Part B #7: 3 jump presses within 20 ticks while pinned. Presses 1 and 2 emit a trap
     * crack pulse; press 3 delegates to {@link #breakFree(ServerPlayer)}.
     */
    public static boolean breakFreePress(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || !isPinned(p) || IcedShell.sealed(p)) {
            breakFreeMashes.remove(p.getUUID());
            return false;
        }
        long time = now(p);
        long ready = breakFreeReady.getOrDefault(p.getUUID(), 0L);
        if (time < ready) {
            hint(p, "Break free is cooling down.");
            return false;
        }
        BreakMash mash = breakFreeMashes.get(p.getUUID());
        if (mash == null || time > mash.windowEnd) {
            mash = new BreakMash();
            mash.count = 1;
            mash.windowEnd = time + BREAK_FREE_WINDOW;
            breakFreeMashes.put(p.getUUID(), mash);
        } else {
            mash.count++;
        }
        if (mash.count < BREAK_FREE_PRESSES) {
            MoveDef fxMove = holdMoveOn(p);
            if (fxMove == null) {
                var pin = pins.get(p);
                fxMove = pin != null ? pin.source : slotDef(state(p), 1);
            }
            if (fxMove != null) fx(p, fxMove, "breakfree_crack", body(p), body(p).add(0, 1, 0), 8, mash.count);
            return false;
        }
        breakFreeMashes.remove(p.getUUID());
        return breakFree(p);
    }

    private static MoveDef holdMoveOn(LivingEntity target) {
        for (var list : holds.values())
            for (var h : list)
                if (h.target == target) return h.move;
        return null;
    }

    /**
     * Step 2.1 Part C #12: pinned players spend 15 Ethernano on jump (2 s cooldown) to break free
     * early and stop DoT holds on them. Mobs never break free. Kept public for direct test calls.
     */
    public static boolean breakFree(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || !isPinned(p)) return false;
        long time = now(p);
        long ready = breakFreeReady.getOrDefault(p.getUUID(), 0L);
        if (time < ready) {
            hint(p, "Break free is cooling down.");
            return false;
        }
        var d = state(p);
        if (!d.spend(BREAK_FREE_COST, time)) {
            hint(p, "Need 15 Mana to break free.");
            return false;
        }
        breakFreeMashes.remove(p.getUUID());
        breakFreeReady.values().removeIf(at -> at < time);   // only waits that still count are kept
        breakFreeReady.put(p.getUUID(), time + BREAK_FREE_COOLDOWN);
        Pin pin = pins.remove(p);
        MoveDef fxMove = clearHoldsOn(p);
        if (fxMove == null && pin != null) fxMove = pin.source;
        if (fxMove == null) fxMove = slotDef(d, 1);
        if (fxMove != null) fx(p, fxMove, "breakfree", body(p), body(p).add(0, 1, 0), 12, 1);
        startFreeWindow(p, time);
        com.arcaneguilds.magic.progress.Progression.awardBreakFree(p);
        ModNetwork.sync(p);
        return true;
    }

    private static MoveDef clearHoldsOn(LivingEntity target) {
        MoveDef found = null;
        for (var list : holds.values()) {
            var it = list.iterator();
            while (it.hasNext()) {
                Hold h = it.next();
                if (h.target == target) {
                    if (found == null) found = h.move;
                    it.remove();
                }
            }
        }
        return found;
    }

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    private static void hint(ServerPlayer p, String msg) {
        p.displayClientMessage(com.arcaneguilds.core.KeyText.of(msg), true);
    }

    /** Step 2.18: the action-bar hint, for {@link TravelModes}. */
    static void hintPublic(ServerPlayer p, String msg) {
        hint(p, msg);
    }

    /** Step 2.18: whether a solid magic wall (not the mage's own) stands between two points. */
    static boolean wallBetween(ServerPlayer p, Vec3 a, Vec3 b) {
        return wallHit(p, a, b) != null;
    }

    private static void fizzle(ServerPlayer p, MoveDef m) {
        long time = now(p);
        Long last = fizzled.get(p);
        if (last != null && time - last < 10) return;
        fizzled.put(p, time);
        Vec3 eye = p.getEyePosition();
        fx(p, m, "nomana", eye, eye.add(p.getLookAngle()), 20, 1);
    }

    static boolean sameSide(ServerPlayer a, ServerPlayer b) {
        return a == b || a.isAlliedTo(b) || GuildData.get(a.server).sameGuild(a.getUUID(), b.getUUID());
    }

    public static boolean enemy(ServerPlayer p, LivingEntity e) {
        return CastTargets.enemy(p, e);
    }

    private static Vec3 clip(ServerPlayer p, Vec3 a, Vec3 b) {
        Vec3 end = p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p))
                .getLocation();
        var wall = wallHit(p, a, end);
        return wall == null ? end : wall.at;
    }

    private record WallHit(Guard guard, Vec3 at) {}

    private static WallHit wallHit(LivingEntity p, Vec3 a, Vec3 b) {
        WallHit best = null;
        double bestT = 2;
        for (Guard g : guards.values()) {
            if (g.owner == p || g.owner.level() != p.level()) continue;
            if (g.move.behavior().text("kind", "").equals("pillar_ring")) {
                for (var part : g.parts) {
                    var clip = part.getBoundingBox().clip(a, b);
                    if (clip.isEmpty()) continue;
                    double t = a.distanceTo(clip.get()) / Math.max(1e-6, a.distanceTo(b));
                    if (t < bestT) {
                        bestT = t;
                        best = new WallHit(g, clip.get());
                    }
                }
                continue;
            }
            double t = SpellGeometry.crossing(
                    a.subtract(g.center).dot(g.normal), b.subtract(g.center).dot(g.normal));
            if (t < 0 || t >= bestT) continue;
            Vec3 at = a.lerp(b, t), local = at.subtract(g.center);
            if (!g.covers(local.dot(new Vec3(-g.normal.z, 0, g.normal.x)), local.y)) continue;
            bestT = t;
            best = new WallHit(g, at);
        }
        return best;
    }

    private static Vec3 lane(ServerPlayer p, Vec3 a, Vec3 b) {
        Vec3 end = p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p))
                .getLocation();
        var wall = wallHit(p, a, end);
        if (wall == null) return end;
        clash(wall.guard, wall.at, p);
        return wall.at;
    }

    private static boolean breakGuard(ServerPlayer caster, Guard guard) {
        if (guards.get(guard.owner) != guard || !enemy(caster, guard.owner)) return false;
        endGuard(guard.owner, guard);
        // Evan (Dec 13): breaking a magic wall or shield bursts it into glass shards in its own colour.
        fx(caster, guard.move, "shatter", guard.center, guard.center.add(guard.normal), 1, guard.radius);
        caster.level().playSound(null, guard.center.x, guard.center.y, guard.center.z,
                net.minecraft.sounds.SoundEvents.GLASS_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 1.4f, .7f);
        return true;
    }

    private static void clash(Guard g, Vec3 at, ServerPlayer spellAttacker) {
        fx(g.owner, g.move, "clash", at, at.add(g.normal), 1, 1);
        if (g.move.behavior().flag("reflect", false)) {
            if (spellAttacker != null && enemy(g.owner, spellAttacker)) {
                fx(g.owner, g.move, "strike", at, body(spellAttacker), 8, 1);
                hit(g.owner, g.move, spellAttacker, 5);
            }
            if (g.maxHits > 0 && --g.hits <= 0) endGuard(g.owner, g);
            return;
        }
        if (g.maxHits <= 0) return;
        boolean broken = --g.hits <= 0;
        if (broken || SHIELD_HIT_COST > 0 && !state(g.owner).drain(SHIELD_HIT_COST, now(g.owner))) {
            endGuard(g.owner, g);
            ModNetwork.sync(g.owner);
        }
    }

    private static Vec3 body(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    private static LivingEntity lock(ServerPlayer p, double range) {
        Vec3 a = p.getEyePosition(), b = clip(p, a, a.add(p.getLookAngle().scale(range)));
        return targets(p, a, b, 0.45).stream()
                .min(Comparator.comparingDouble(p::distanceToSqr))
                .orElse(null);
    }

    /** Step 3.12b: true while {@code e} is within the dodge pass-through window so shots in flight miss them. */
    public static boolean isPhasingShots(LivingEntity e) {
        return e instanceof ServerPlayer sp
                && (now(sp) < dodgePassUntil.getOrDefault(sp.getUUID(), 0L) || Exceeds.isPhasing(sp));
    }

    private static List<LivingEntity> targets(ServerPlayer p, Vec3 a, Vec3 b, double width) {
        return p.level().getEntitiesOfClass(
                LivingEntity.class,
                new AABB(a, b).inflate(width + 1),
                e -> enemy(p, e)
                        && !isPhasingShots(e)
                        && (e.getBoundingBox().inflate(width).clip(a, b).isPresent()
                                || e.getBoundingBox().inflate(width).contains(a))
                        && clip(p, a, body(e)).distanceToSqr(body(e)) < 0.01);
    }

    private static Vec3 ground(ServerPlayer p, double range) {
        LivingEntity e = lock(p, range);
        Vec3 a = e == null ? p.getEyePosition() : e.position().add(0, 0.65, 0);
        Vec3 b = e == null ? a.add(p.getLookAngle().scale(range)) : a.add(0, -2, 0);
        var hit = p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP
                ? hit.getLocation()
                : null;
    }

    public static MagicData state(ServerPlayer p) {
        MagicData trial = PracticeArena.magic(p);
        return trial != null ? trial : PlayerStore.INSTANCE.magic(p);
    }

    public static void input(ServerPlayer p, String action) {
        input(p, action, "");
    }

    public static void input(ServerPlayer p, String action, String payload) {
        if (!p.isAlive() || p.isSpectator() || com.arcaneguilds.quest.Trains.aboard(p)) return;
        if (SpiritCompanions.interceptInput(p, action)) return;
        var d = state(p);
        var hold = pending.get(p);
        var f = forms.get(p);
        if (action.equals("cancel")) {
            pending.remove(p);
            return;
        }
        if (action.equals("transform_key")) {
            // Step 4.2 (Evan, Dec 18): H takes the partial form picked in the Forms tab when nothing is up;
            // anything else (leaving a form, a drawn soul, the full form) works exactly like V.
            MoveDef partial = d.hasChosen() && f == null && hold == null && guards.get(p) == null
                    && drawnSoul(p, d) == null ? FormSlots.holdPartial(MagicKits.active(), d) : null;
            if (partial != null) {
                startCast(p, d, partial);
                return;
            }
            input(p, "exit", payload);
            return;
        }
        if (action.equals("exit")) {
            var g = guards.get(p);
            if (g != null) endGuard(p, g);
            var drawn = d.hasChosen() ? drawnSoul(p, d) : null;
            if (drawn != null) {
                if (f != null && FormSlots.isFullForm(f.move)) {
                    // Step 3.10: V again lets go of the drawn soul's full form back to its partial bar.
                    endForm(p);
                    MoveDef partial = MagicKits.def(drawn.form());
                    if (partial != null) enterDrawnSoulPartial(p, partial);
                    ModNetwork.sync(p);
                } else if (g == null && hold == null) {
                    // Step 3.10: V while holding a soul enters THAT soul's full form.
                    MoveDef full = MagicKits.def(drawn.fullForm());
                    if (full == null) return;
                    if (d.prestige() < FormSlots.prestigeFor(full)) {
                        hint(p, "Full transformations open at Prestige I.");
                        return;
                    }
                    startCast(p, d, full);
                }
                return;
            }
            if (f != null) {
                endForm(p);
                return;
            }
            if (hold != null && FormSlots.isFullForm(hold.move)) {
                pending.remove(p);
                fx(p, hold.move, "end", p.position(), p.position(), 2, 1);
                return;
            }
            // Step 2.10 (Evan, Dec 9): full transformations never take a spell slot. With no form or wall up,
            // V takes the full form equipped in the Forms tab.
            if (g == null && hold == null && d.hasChosen()) transform(p, d);
            return;
        }
        if (action.equals("weapon_swing")) {
            WeaponArts.swing(p, WeaponArts.drawn(p));
            return;
        }
        if (action.equals("weapon_art")) {
            MoveDef art = WeaponArts.art(WeaponArts.drawn(p));
            if (art != null && hold == null) startCast(p, d, art);
            return;
        }
        if (action.equals("weapon_ammo")) {
            WeaponArts.cycleAmmo(p);
            return;
        }
        if (action.equals("item") || action.equals("item_back")) {
            swapItem(p, d, action.equals("item_back"));
            return;
        }
        // Evan (Dec 11): movement forms have their own key (B), so magics with a full transformation on V
        // (Animal Soul's Harpy, Beast Soul, Satan Soul) can still use theirs.
        if (action.equals("travel")) {
            if (d.hasChosen() && !PowerUps.dive(p) && !Exceeds.use(p, d) && !TravelModes.use(p, d))
                hint(p, "Your magic has no movement form yet.");
            return;
        }
        if (action.equals("exceed_tap")) {
            if (d.hasChosen()) Exceeds.tap(p, d);
            return;
        }
        if (action.equals("exceed_rush")) {
            if (d.hasChosen()) Exceeds.rush(p, d);
            return;
        }
        if (action.equals("dodge_pick")) {
            int pick = "1".equals(payload) ? 1 : "2".equals(payload) ? 2 : 0;
            if (pick == 0) dodgePreferred.remove(p.getUUID());
            else dodgePreferred.put(p.getUUID(), pick);
            ModNetwork.sync(p);
            return;
        }
        if (action.equals("dodge") || action.equals("dodge1") || action.equals("dodge2")) {
            castDodge(p, d, action, payload);
            return;
        }
        if (action.startsWith("release")) {
            if (hold != null && hold.move.charge()) commit(p, hold);
            else {
                var b = buffered.get(p.getUUID());
                if (b != null) buffered.put(p.getUUID(), new Buffered(b.action, b.at, true));
            }
            return;
        }
        if (!action.startsWith("start") || hold != null || !d.hasChosen()) return;
        // start1..start4 (step 2.6 loadout); anything else casts slot 1 as before.
        int slot = action.length() == 6 && action.charAt(5) >= '1' && action.charAt(5) <= '4' ? action.charAt(5) - '0' : 1;
        if (!ServerSettings.schoolEnabled(d.school)) {
            hint(p, "This magic is turned off on this server.");
            return;
        }
        MoveDef m = slotDef(p, d, slot);
        if (m == null && drawnItem(p).isEmpty() && HolderItems.linked(MagicKits.active(), d)) {
            swapItem(p, d);   // every spell sits on an item: the cast key draws the first one
            return;
        }
        if (m == null) {
            hint(p, MagicKits.active().isEnabled(d.schoolId()) || MagicKits.active().schools().isEmpty()
                    ? "Nothing is bound to that slot yet."
                    : "This magic is turned off on this server.");
            return;
        }
        if (SpellLingers.again(p, m)) return;  // a second press splits the diamond or recalls the dagger
        // Part 5 (combat feel): a cast pressed in the last few ticks of its cooldown or the shared cast gap goes off
        // the moment it is ready, instead of fizzling and making the player press again.
        long time = now(p);
        long wait = Math.max(d.readyAt(m.id()) - time, d.gapLeft(m, time));
        var behavior = BehaviorRegistry.get(m.behavior().type());
        if (wait > 0 && wait <= INPUT_BUFFER_TICKS && behavior != null && !behavior.bypassesCooldown()) {
            buffered.put(p.getUUID(), new Buffered(action, time + wait, false));
            return;
        }
        buffered.remove(p.getUUID());
        startCast(p, d, m);
    }

    /** Part 5: how early a cast press is remembered before its spell is ready. */
    public static final int INPUT_BUFFER_TICKS = 4;
    private record Buffered(String action, long at, boolean released) {}
    private static final Map<UUID, Buffered> buffered = new HashMap<>();

    /** Fires a remembered cast once its spell is ready (and lets a charge cast go if the key was already let go). */
    private static void fireBuffered(ServerPlayer p) {
        var b = buffered.get(p.getUUID());
        if (b == null || now(p) < b.at) return;
        buffered.remove(p.getUUID());
        if (!p.isAlive() || p.isSpectator() || pending.get(p) != null) return;
        input(p, b.action);
        if (b.released && pending.get(p) != null) input(p, "release" + b.action.substring(5));
    }

    /** Step 2.10: enters the equipped full transformation (the V key), with the usual cost and checks. */
    public static void transform(ServerPlayer p, MagicData d) {
        if (com.arcaneguilds.world.edolas.EdolasMagic.blocks(p)) return;
        if (Exceeds.isCarrying(p)) {
            hint(p, "You can't transform while carried.");
            return;
        }
        if (!ServerSettings.schoolEnabled(d.school)) {
            hint(p, "This magic is turned off on this server.");
            return;
        }
        var catalog = MagicKits.active();
        MoveDef form = FormSlots.equipped(catalog, d);
        if (form == null) {
            // Step 2.18: a magic with no full transformation takes its movement form with V instead.
            if (TravelModes.use(p, d)) return;
            var school = catalog.schools().get(d.schoolId());
            if (school != null && !school.fullForms().isEmpty())
                hint(p, "Full transformations open at Prestige I.");
            return;
        }
        startCast(p, d, form);
    }

    public static void castPoolForTest(ServerPlayer p, String moveId) {
        if (moveId == null) return;
        castPoolForTest(p, MagicKits.def(moveId));
    }

    public static void castPoolForTest(ServerPlayer p, MoveDef m) {
        if (m == null || !p.isAlive() || p.isSpectator() || pending.get(p) != null) return;
        var d = state(p);
        if (!d.hasChosen() || SpellLingers.again(p, m)) return;
        startCast(p, d, m);
    }

    private static Struggle activeStruggle(ServerPlayer p) {
        for (var st : struggles) if (st.a.owner == p || st.b.owner == p) return st;
        return null;
    }

    private static boolean boostStruggle(ServerPlayer p, MagicData d, MoveDef m, Struggle st) {
        if (m.damage() <= 0) return false;
        if (!ModNetwork.owns(p, m)) {
            p.displayClientMessage(Component.translatable(m.inventoryFocus()
                    ? "magic.arcaneguilds.cast_bound_key" : "magic.arcaneguilds.cast_bound_focus"), true);
            return true;
        }
        if (d.mana() < manaCost(p, d, m)) {
            fizzle(p, m);
            hint(p, "Recover more Mana first.");
            return true;
        }
        long time = now(p);
        commitCost(p, d, m, time, manaCost(p, d, m));
        float add = effectiveDamage(p, (float) m.damage());
        if (st.a.owner == p) st.powerA += add;
        else st.powerB += add;
        Vec3 dir = st.a.owner == p ? st.a.direction : st.b.direction;
        fx(p, m, "struggle", st.point, st.point.add(dir), (int) Math.max(1, st.endsAt - time),
                st.a.owner == p ? st.powerA : st.powerB);
        ModNetwork.sync(p);
        return true;
    }

    private static void castDodge(ServerPlayer p, MagicData d, String action, String payload) {
        if (!d.hasChosen() || stunned(p) || PowerUps.transforming(p) || SecondOrigin.releasing(p)) return;
        if (!ServerSettings.schoolEnabled(d.school)) {
            hint(p, "This magic is turned off on this server.");
            return;
        }
        if (com.arcaneguilds.world.edolas.EdolasMagic.blocks(p)) return;   // a movement spell is a spell too
        if (Exceeds.isCarrying(p)) {
            hint(p, "You can't cast while carried.");
            return;
        }
        MoveDef m = MovementSpells.resolve(MagicKits.active(), d, action, dodgePreferred, p.getUUID());
        if (m == null) {
            hint(p, "Your magic has no movement spell.");
            return;
        }
        if (!MovementSpells.unlocked(d, m)) {
            hint(p, "Unlocks at Rank C.");
            return;
        }
        long time = now(p);
        if (!d.canCast(m, time)) {
            fizzle(p, m);
            return;
        }
        if (d.mana() < manaCost(p, d, m)) {
            fizzle(p, m);
            hint(p, "Recover more Mana first.");
            return;
        }
        var travel = TravelModes.activeMode(p);
        if (travel != null && travel.kind() != TravelModes.Kind.GIANT) {
            TravelModes.end(p, true);
        }
        boolean lastMoment = threatened(p, time);          // before the spell carries them away
        dodgeDirs.put(p.getUUID(), payload == null ? "" : payload);
        try {
            commit(p, new Tell(m, time, 0, d.revision, null, null));
        } finally {
            dodgeDirs.remove(p.getUUID());
        }
        if (lastMoment && d.catchBreath(time)) {
            hint(p, "Dodged at the last moment! One attack is back.");
            p.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1, 1.6f);
            ModNetwork.sync(p);
        }
        com.arcaneguilds.quest.Quests.onAction(p, "dodge");  // Part 10: magic tutorial
    }

    /** A hit this many ticks away is the last moment (Evan, Jan 2 2027: such a dodge gives one attack back). */
    static final int LAST_MOMENT = 8;

    /** Whether somebody's attack is about to hit {@code p}: a shot in flight, a spell about to go off, an arrow, or a foe's big attack. */
    static boolean threatened(ServerPlayer p, long time) {
        Vec3 at = body(p);
        for (var list : shots.values()) for (var s : list) {
            if (s.struggling || s.owner.level() != p.level() || !enemy(s.owner, p)) continue;
            if (s.target != null ? s.target == p && s.homingDuration - s.age <= LAST_MOMENT : reaches(s.pos, s.direction.scale(s.speed), at, s.width + .9)) return true;
        }
        for (var q : p.serverLevel().players()) {
            if (q == p || !enemy(q, p)) continue;
            var t = pending.get(q);
            if (t == null || t.move.damage() <= 0 || t.start + t.windup - time > LAST_MOMENT) continue;
            if (t.target == p || covers(t.move, body(q), q.getEyePosition(), q.getLookAngle(), at)) return true;
        }
        for (var e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(16))) {
            if (e instanceof Projectile bolt && hurts(bolt) && bolt.getOwner() != p && (!(bolt.getOwner() instanceof ServerPlayer by) || enemy(by, p))
                    && reaches(bolt.position(), bolt.getDeltaMovement(), at, .9)) return true;
            if (e instanceof LastMoment foe && foe.hitsWithin(p, LAST_MOMENT)) return true;
            if (e instanceof net.minecraft.world.entity.Mob mob && com.arcaneguilds.quest.QuestFoeAi.strikesWithin(mob, p, LAST_MOMENT)) return true;
        }
        return false;
    }

    /** Whether a spell cast right now, looking along {@code look}, would reach somebody at {@code at}. */
    static boolean covers(MoveDef m, Vec3 middle, Vec3 eye, Vec3 look, Vec3 at) {
        var b = m.behavior();
        double size = Math.max(m.radius(), b.num("area_radius", 0));
        if (b.flag("centered_on_caster", false) || m.range() <= 0) return at.distanceTo(middle) <= size + 1;
        Vec3 to = at.subtract(eye);
        double ahead = to.dot(look), far = to.length();
        if (far > m.range() + size + 1.5) return false;
        if (far < 1.5) return true;
        if (m.shape() == com.arcaneguilds.magic.kit.MoveShape.CONE) {
            double half = Math.toRadians(b.num("half_angle_deg", 35)) + Math.atan2(.7, far);
            return Math.acos(Math.clamp(ahead / far, -1, 1)) <= half;
        }
        double wide = Math.max(size, b.num("width", .6)) + .9 + b.num("spread_rad", 0) * far;
        return ahead > 0 && to.subtract(look.scale(ahead)).lengthSqr() <= wide * wide;
    }

    /** Eggs, snowballs, pearls, fishing hooks and kind potions are no attack. */
    private static boolean hurts(Projectile bolt) {
        if (bolt instanceof net.minecraft.world.entity.projectile.ThrownPotion potion) {
            for (var effect : potion.getItem().getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
                    net.minecraft.world.item.alchemy.PotionContents.EMPTY).getAllEffects())
                if (!effect.getEffect().value().isBeneficial()) return true;
            return false;
        }
        return !(bolt instanceof net.minecraft.world.entity.projectile.ThrowableItemProjectile
                || bolt instanceof net.minecraft.world.entity.projectile.FishingHook);
    }

    /** A foe that shows when its attack lands. */
    public interface LastMoment {
        boolean hitsWithin(ServerPlayer p, int ticks);
    }

    /** Whether something flying {@code step} a tick passes within {@code wide} of a point in the next few ticks. */
    static boolean reaches(Vec3 from, Vec3 step, Vec3 at, double wide) {
        double fast = step.length();
        if (fast < .05) return false;
        Vec3 to = at.subtract(from), dir = step.scale(1 / fast);
        double ahead = to.dot(dir);
        return ahead > 0 && ahead <= fast * LAST_MOMENT && to.subtract(dir.scale(ahead)).lengthSqr() <= wide * wide;
    }

    public static MoveDef activeDodge(ServerPlayer p, MagicData d) {
        return d == null || !d.hasChosen()
                ? null : MovementSpells.active(MagicKits.active(), d, dodgePreferred, p == null ? null : p.getUUID());
    }

    public static int dodgePick(ServerPlayer p) {
        return p == null ? 0 : dodgePreferred.getOrDefault(p.getUUID(), 0);
    }

    /** The same loadout restrictions apply when starting and when releasing a cast. */
    private static boolean castEquipmentReady(ServerPlayer p, MoveDef move) {
        if (move.behavior().flag("weapon_art", false)) {
            var drawn = WeaponArts.drawn(p);
            return drawn != null && move.equals(WeaponArts.art(drawn));
        }
        String key = move.behavior().text("drawn_key", "");
        if (!key.isEmpty() && (!key.equals(drawnItem(p)) || ItemKits.item(MagicKits.active(), state(p), key) == null))
            return false;
        if (ItemKits.isItemSpell(move)) {
            var owner = ItemKits.owner(MagicKits.active(), move);
            if (owner == null) return false;
            if (StarDress.wearing(p, move) || ItemKits.quickDraw(MagicKits.active(), state(p), move)) return true;
            if (!move.form().equals(drawnItem(p))) return false;
            return !owner.isSoul() || inForm(p, owner.form());
        }
        return !LoadoutRules.isFormOnly(move) || inFormKey(p, move.form());
    }

    private static void startCast(ServerPlayer p, MagicData d, MoveDef learned) {
        // Evan (Dec 26): attacks reach further as the mage grows. Everything after this casts the grown spell.
        MoveDef m = isWeaponArt(p, learned) ? learned : FairDuel.grown(p, d, learned);
        if (!castEquipmentReady(p, m)) {
            p.displayClientMessage(Component.translatable("magic.arcaneguilds.cast_equipment"), true);
            return;
        }
        ManaCharge.stop(p); // Step 4.2: casting ends a Mana charge.
        // Edolas E1.3: no magic in Edolas without an X-Ball. Checked first, so no Mana is spent.
        if (com.arcaneguilds.world.edolas.EdolasMagic.blocks(p)) {
            fizzle(p, m);
            return;
        }
        if (stunned(p)) return;
        if (SpiritCompanions.sheltered(p)) return;
        // Evan's pick (Dec 16): R stays the cast key while an Exceed carries you, like Natsu fighting from Happy's
        // grip. The Exceed's own tap effect is on C (H lands). Dodges, transformations and raids stay
        // blocked in the air.
        // Evan's pick 1 (Dec 13): a power-up's first second is its eruption; spells wait for it.
        if (PowerUps.transforming(p)) return;
        // Step 4.8: the Second Origin release is an eruption too.
        if (SecondOrigin.releasing(p)) return;
        SecondOrigin.combat(p);
        // Evan (Dec 11): casting a spell takes you out of your movement form. Giant stays up: it is Titan's
        // fighting size, and its spells hit harder while it lasts (Evan, Dec 11, PR 87).
        var travel = TravelModes.activeMode(p);
        if (travel != null && travel.kind() != TravelModes.Kind.GIANT) {
            TravelModes.end(p, true);
            ModNetwork.sync(p);
        }
        Struggle st = activeStruggle(p);
        if (st != null && boostStruggle(p, d, m, st)) return;

        SpellBehavior behavior = BehaviorRegistry.get(m.behavior().type());
        if (behavior == null) {
            hint(p, "This spell's behavior is unavailable.");
            return;
        }
        var f = forms.get(p);
        String activeFormId = f == null ? null : f.move.id();
        boolean spent = f != null && f.spent;
        LivingEntity lockedTarget = m.behavior().flag("require_target", false) ? lock(p, m.range()) : null;
        Vec3 aimedFloor = m.behavior().flag("require_ground", false) ? ground(p, m.range()) : null;
        var pre = behavior.preCast(p, m, m.behavior(), lockedTarget, aimedFloor, activeFormId, spent);
        if (!pre.allowed()) {
            if (pre.hint() != null) hint(p, pre.hint());
            return;
        }
        if (!ModNetwork.owns(p, m)) {
            p.displayClientMessage(Component.translatable(m.inventoryFocus()
                    ? "magic.arcaneguilds.cast_bound_key" : "magic.arcaneguilds.cast_bound_focus"), true);
            return;
        }
        if (!behavior.bypassesCooldown() && !d.canCast(m, now(p))) {
            fizzle(p, m);
            if (d.breathLeft(m, now(p)) > INPUT_BUFFER_TICKS && d.readyAt(m.id()) <= now(p))
                hint(p, "Catch your breath! Dodge or guard, then attack again.");
            return;
        }
        if (d.mana() < manaCost(p, d, m)) {
            fizzle(p, m);
            hint(p, "Recover more Mana first.");
            return;
        }
        // Evan (Dec 11): you can't hold two souls at once, so casting a spell that isn't your partial form's own
        // (its form_only spells, or a move tied to it like Soul Extinctor) takes you out of that form. Every school,
        // Take Over and demon alike. Casting another form swaps forms as before (FormBehavior). A full form's bar
        // is its own loadout, so everything cast from it belongs to it.
        var held = forms.get(p);
        if (held != null && !isDrawnSoulPartial(p, d, held.move) && FormSlots.leavesForm(held.move, m)) endForm(p);
        int windup = isWeaponArt(p, m) ? m.windupTicks() : com.arcaneguilds.magic.progress.Stats.windupTicks(m.windupTicks(),
                d.stat(com.arcaneguilds.magic.progress.Stat.FOCUS), FairDuel.speed(p, d), d.schoolId(),
                com.arcaneguilds.magic.progress.Stats.config());
        Vec3 eye = p.getEyePosition();
        LivingEntity target = pre.target();
        // Evan (Dec 12): a tethered heal (God Slayer Heal) picks its ally at the start of the wind-up and shows
        // a thin black-wind tether to them, so everyone sees who is being healed; the heal lands on that ally.
        LivingEntity tethered = target == null && m.behavior().flag("tether", false)
                ? firstAllyIn(p, eye, eye.add(p.getLookAngle().scale(m.range())), 0.65) : null;
        if (tethered != null) target = tethered;
        pending.put(p, new Tell(m, now(p), windup, d.revision, target, pre.floor()));
        Armour.flash(p, m, windup);
        WeaponArts.quickDrawEffect(p, m, windup + Armour.FLASH_TICKS);
        fx(p, m, "tell", eye,
                target != null ? body(target)
                        : pre.floor() != null ? pre.floor() : eye.add(p.getLookAngle()),
                windup, 1);
        if (tethered != null) fx(p, m, "tether", eye, body(tethered), windup, tethered.getId());
    }

    /**
     * Step 2.9: the move slot {@code slot} casts for this player right now. Inside a held transformation that
     * is the form's own loadout (Evan, Dec 9: "each form should have its own unique loadout").
     */
    public static MoveDef slotDef(ServerPlayer p, MagicData d, int slot) {
        MoveDef held = heldForm(p);
        if (d.school == null) return slotDef(d, slot);
        var catalog = MagicKits.active();
        List<MoveDef> list;
        if (held != null) list = LoadoutRules.activeInForm(catalog, d, held);
        else if (StarDress.is(PowerUps.activeId(p))) list = StarDress.bar(p, d, StarDress.sign(PowerUps.activeId(p)));
        else if (!PowerUps.spells(p).isEmpty()) {
            // Step 4.2 (Evan, Dec 18): a dual-element mode swaps its own spells onto the bar while it runs.
            list = new ArrayList<>();
            for (String id : PowerUps.spells(p)) {
                MoveDef m = catalog.move(id);
                if (list.size() >= LoadoutRules.slots(d)) break; // the rank's slots, like any loadout
                if (m != null && m.school().equals(d.schoolId())) list.add(m);
            }
            if (list.isEmpty()) return slotDef(d, slot);
        } else {
            // Step 2.14: a drawn Arsenal item puts its own loadout on the bar.
            var item = ItemKits.item(catalog, d, drawnItem(p));
            if (item == null) return slotDef(d, slot);
            list = ItemKits.active(catalog, d, item);
        }
        return slot >= 1 && slot <= list.size() ? list.get(slot - 1) : null;
    }

    /**
     * The spell the bar shows in {@code slot}. Evan (Dec 26, playtest 0.9.7: "the spell loadout symbols are gone"):
     * empty hands cast nothing in Holder magic, but the bar stays filled with the item the cast key draws first.
     */
    public static MoveDef shownSlot(ServerPlayer p, MagicData d, int slot) {
        MoveDef m = slotDef(p, d, slot);
        if (m != null || !handsEmpty(p, d)) return m;
        var catalog = MagicKits.active();
        var item = ItemKits.item(catalog, d, ItemKits.next(catalog, d, ""));
        var list = item == null ? List.<MoveDef>of() : ItemKits.active(catalog, d, item);
        return slot >= 1 && slot <= list.size() ? list.get(slot - 1) : null;
    }

    /** True when this mage's spells all sit on items and none is in hand (nor a form or Star Dress in its place). */
    public static boolean handsEmpty(ServerPlayer p, MagicData d) {
        return d.hasChosen() && drawnItem(p).isEmpty() && HolderItems.linked(MagicKits.active(), d)
                && slotDef(p, d, 1) == null;
    }

    /** Step 2.14: the id of the Arsenal item this player has drawn, or "" for empty hands. */
    public static String drawnItem(ServerPlayer p) {
        return p == null ? "" : drawnItems.getOrDefault(p.getUUID(), "");
    }

    /**
     * Step 2.14 (the swap key, G): draws the next item on the shelf that carries spells, or puts the last one
     * away. Instant, like a Requip, with a short gap between swaps; a cast being charged is cancelled.
     */
    public static void swapItem(ServerPlayer p, MagicData d) {
        swapItem(p, d, false);
    }

    /** {@code back} draws the item before instead of the next one (Shift with the swap key). */
    public static void swapItem(ServerPlayer p, MagicData d, boolean back) {
        if (!d.hasChosen()) return;
        var catalog = MagicKits.active();
        if (ItemKits.items(catalog, d).isEmpty()) {
            hint(p, "No items with spells on your Arsenal shelf yet.");
            return;
        }
        long t = now(p);
        if (t < itemSwapReady.getOrDefault(p.getUUID(), 0L)) return;
        itemSwapReady.put(p.getUUID(), t + ITEM_SWAP_TICKS);
        pending.remove(p);
        if (forms.get(p) != null) endForm(p);
        var previous = ItemKits.item(catalog, d, drawnItem(p));
        String next = back ? ItemKits.previous(catalog, d, drawnItem(p)) : ItemKits.next(catalog, d, drawnItem(p));
        setDrawnItem(p, next);
        var item = ItemKits.item(catalog, d, next);
        WeaponArts.swapped(p, previous, item);
        SpiritCompanions.drawn(p, item);  // Evan (Dec 20): a drawn key opens its gate and the spirit fights
        if (item != null && !item.form().isEmpty()) {
            MoveDef partial = catalog.move(item.form());
            if (partial != null) enterDrawnSoulPartial(p, partial);
        }
        p.displayClientMessage(Component.literal(item == null
                ? HolderItems.linked(catalog, d) ? "Hands empty" : "Hands empty: your own loadout"
                : "Drew " + item.title()), true);
        ModNetwork.sync(p);
    }

    /** Puts the item in hand away, as the last press of the swap key does. */
    static void putAway(ServerPlayer p) {
        var previous = ItemKits.item(MagicKits.active(), state(p), drawnItem(p));
        setDrawnItem(p, "");
        WeaponArts.swapped(p, previous, null);
        SpiritCompanions.drawn(p, null);
    }

    /** Draws {@code entryId} at once, as the swap key does (practice, tests). */
    public static void draw(ServerPlayer p, String entryId) {
        var catalog = MagicKits.active();
        var previous = ItemKits.item(catalog, state(p), drawnItem(p));
        var item = ItemKits.item(catalog, state(p), entryId);
        if (item == null) return;
        setDrawnItem(p, entryId);
        WeaponArts.swapped(p, previous, item);
        SpiritCompanions.drawn(p, item);
    }

    /** Step 3.10: the drawn Take Over soul entry, or null when holding a weapon, key, card or empty hands. */
    public static com.arcaneguilds.magic.kit.ArsenalEntry drawnSoul(ServerPlayer p, MagicData d) {
        var item = ItemKits.item(MagicKits.active(), d, drawnItem(p));
        return ItemKits.isSoul(item) ? item : null;
    }

    /** Step 3.10: true while {@code move} is the active partial form of the soul currently drawn with G. */
    private static boolean isDrawnSoulPartial(ServerPlayer p, MagicData d, MoveDef move) {
        if (move == null) return false;
        var soul = drawnSoul(p, d);
        return soul != null && move.id().equals(soul.form());
    }

    /** Step 3.10: puts the mage into the drawn soul's partial form immediately when swapped in with G. */
    private static void enterDrawnSoulPartial(ServerPlayer p, MoveDef partial) {
        var old = forms.get(p);
        if (old != null && !old.move.id().equals(partial.id())) endForm(p);
        forms.put(p, new Form(partial, Long.MAX_VALUE));
        state(p).formRole = null;
        setFormScale(p, partial.behavior().num("scale", 1.0));
        Power.syncAttributes(p);
        fx(p, partial, "form", p.getEyePosition(), p.getEyePosition().add(p.getLookAngle()), 24000, 1);
    }

    /** Draws {@code entryId} ("" puts the item away); for the swap key and tests. */
    public static void setDrawnItem(ServerPlayer p, String entryId) {
        String previous = drawnItem(p);
        Armour.endFlash(p);
        if (entryId == null || entryId.isEmpty()) drawnItems.remove(p.getUUID());
        else drawnItems.put(p.getUUID(), entryId);
        if (!previous.equals(drawnItem(p))) ModNetwork.broadcastRank(p, false);   // everyone sees the item in hand
        Armour.syncAttributes(p);
    }

    /** The form the player holds, full or partial, or null. */
    static MoveDef anyForm(ServerPlayer p) {
        var f = forms.get(p);
        return f == null ? null : f.move;
    }

    public static MoveDef heldAnyFormForTest(ServerPlayer p) { return anyForm(p); }

    /** The full transformation the player is in (its loadout is up), or null; partial forms are spells. */
    public static MoveDef heldForm(ServerPlayer p) {
        var f = forms.get(p);
        return f != null && FormSlots.isFullForm(f.move) ? f.move : null;
    }

    /** True while the player is in a form whose key is {@code key} ({@code "form"} of a held form move). */
    public static boolean inFormKey(ServerPlayer p, String key) {
        var f = forms.get(p);
        return f != null && key != null && key.equals(LoadoutRules.formKey(f.move));
    }

    /** The move that casts from loadout slot {@code slot} (1-4) of {@code d}'s magic, or null. */
    public static MoveDef slotDef(MagicData d, int slot) {
        if (d.school == null) return null;
        var catalog = MagicKits.active();
        var school = catalog.schools().get(d.school.id);
        if (school == null || !catalog.isEnabled(d.school.id)) return null;
        // Step 2.6: the carried moves (the starters until a loadout is saved).
        var active = LoadoutRules.active(catalog, d);
        MoveDef def = slot >= 1 && slot <= active.size() ? active.get(slot - 1) : null;
        if (def == null && slot == 2 && school.legacyKit() && school.starterMoves().size() == 1)
            def = catalog.move(school.starterMoves().getFirst());
        return def;
    }

    private static void commit(ServerPlayer p, Tell t) {
        long loadStart = LoadTestMeter.enabled() ? System.nanoTime() : 0;
        pending.remove(p);
        var d = state(p);
        MoveDef m = t.move;
        long time = now(p);
        if (!d.hasChosen()
                || d.revision != t.revision
                || d.mana() < manaCost(p, d, m)
                || !castEquipmentReady(p, m)
                || !ModNetwork.owns(p, m)
                || !p.isAlive()
                || p.isSpectator() || stunned(p)) return;
        Struggle st = activeStruggle(p);
        if (st != null && boostStruggle(p, d, m, st)) return;

        SpellBehavior behavior = BehaviorRegistry.get(m.behavior().type());
        if (behavior == null) return;
        // A tethered heal's target is an ally; the behaviour checks it is still close (AuraBehavior).
        if (t.target != null && !m.behavior().flag("tether", false) && (!enemy(p, t.target)
                || !p.hasLineOfSight(t.target) || p.distanceTo(t.target) > m.range() + 1)) return;

        var standing = guards.get(p);
        if (standing != null && !MovementSpells.isMovementSpell(m)
                && (standing.move.behavior().flag("replace_on_other_cast", false)
                        || standing.move.id().equals(m.id()))) {
            endGuard(p, standing);
        }

        int cost = manaCost(p, d, m);
        var ctx = new Context(p, d, m, t, time);
        Openings.prepare(p, m, time);
        int memoryTicks = m.behavior().integer("memory_ticks", 0);
        if (memoryTicks > 0) {
            var memory = casters.computeIfAbsent(p.getUUID(), ignored -> new CasterState());
            var copy = copiedAttack(memory, time);
            if (copy != null) {
                if (!replay(p, d, copy, time)) return;
                memory.memoryUntil = 0;
                memory.enemyMove = null;
            } else {
                if (!behavior.execute(ctx)) return;
                memory.memoryUntil = time + memoryTicks;
            }
        } else if (!Part8Combat.direct(ctx) && !behavior.execute(ctx)) return;
        Part8Combat.cast(ctx);
        Openings.cast(p, m, time, dodgeDirs.containsKey(p.getUUID()));
        com.arcaneguilds.quest.BossFights.cast(p, m);
        ArmourUpgrades.cast(p, m, dodgeDirs.containsKey(p.getUUID()), time);
        commitCost(p, d, m, time, cost);
        SpiritCompanions.noteLastSpell(p, m);
        SpiritCompanions.perform(p, m, t.target);
        com.arcaneguilds.guild.MagicRequests.onSpellCast(p, m.element());
        com.arcaneguilds.quest.Quests.onAction(p, "cast_spell");
        // Evan (Dec 11): Water Lock can't be cast again while its lock still holds someone.
        if (ctx.cooldownUntil > 0) d.holdReady(m.id(), ctx.cooldownUntil);
        if (!isWeaponArt(p, m) && !behavior.bypassesCooldown()) d.breathe(m, time);
        // Step 2.7: buffs on the caster ("self_effects"); a self move with no damage counts a mastery use per cast.
        String self = m.behavior().text("self_effects", "");
        if (!self.isEmpty()) applyEffects(p, self, m.id());
        if (m.damage() <= 0 && (!self.isEmpty() || m.behavior().num("damage_reduction", 0) > 0
                || m.behavior().num("heal_hp", 0) > 0 || MovementSpells.isMovementSpell(m)))
            com.arcaneguilds.magic.progress.Mastery.onHit(p, m, time);
        ModNetwork.sync(p);
        if (loadStart != 0) LoadTestMeter.cast(p, m.id(), System.nanoTime() - loadStart);
    }

    /**
     * Step 2.7: status effects from a move's behavior, written {@code "nausea:100:0,poison:60:0"}
     * (vanilla effect id : ticks : amplifier). Unknown ids are skipped.
     */
    public static void applyEffects(LivingEntity e, String spec) {
        applyEffects(e, spec, "");
    }

    static void applyEffects(LivingEntity e, String spec, String moveId) {
        applyEffects(e, spec, moveId, 1);
    }

    private static void applyEffects(LivingEntity e, String spec, String moveId, float slowScale) {
        if (e == null || spec == null || spec.isBlank()) return;
        for (String part : spec.split(",")) {
            String[] f = part.trim().split(":");
            if (f.length < 2) continue;
            try {
                var id = net.minecraft.resources.ResourceLocation.parse(f[0].contains(".") ? f[0] : "minecraft:" + f[0]);
                var holder = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(id);
                if (holder.isEmpty()) continue;
                int ticks = Integer.parseInt(f[1]);
                if (holder.get().equals(MobEffects.MOVEMENT_SLOWDOWN)) ticks = Math.round(ticks * slowScale);
                int amp = f.length > 2 ? Integer.parseInt(f[2]) : 0;
                var given = new net.minecraft.world.effect.MobEffectInstance(holder.get(), ticks, amp);
                boolean applied = holder.get().equals(MobEffects.MOVEMENT_SLOWDOWN) ? SlowBreak.slow(e, given, null)
                        : e.addEffect(given);
                if (applied && e instanceof ServerPlayer player && (holder.get().equals(MobEffects.HEAL)
                        || holder.get().equals(MobEffects.REGENERATION))) MotionSickness.healingSpell(player, moveId);
            } catch (RuntimeException ignored) {
                // A typo in data must never break a cast.
            }
        }
    }

    private static final class Context implements BehaviorContext {
        final ServerPlayer p;
        final MagicData d;
        final MoveDef m;
        final Tell t;
        final long time;
        final Vec3 a, dir;
        final double range;
        /** A {@code cooldown_until_end} move stays on cooldown until this tick (0: its normal cooldown). */
        long cooldownUntil;

        Context(ServerPlayer p, MagicData d, MoveDef m, Tell t, long time) {
            this.p = p;
            this.d = d;
            this.m = m;
            this.t = t;
            this.time = time;
            this.a = p.getEyePosition();
            this.dir = p.getLookAngle();
            this.range = Armour.spellReach(p, m, PowerUps.range(p, m));
        }

        @Override public ServerPlayer caster() { return p; }
        @Override public MagicData data() { return d; }
        @Override public MoveDef move() { return m; }
        @Override public double range() { return range; }
        @Override public BehaviorDef params() { return m.behavior(); }
        @Override public long now() { return time; }
        @Override public Vec3 eye() { return a; }
        @Override public Vec3 look() { return dir; }
        @Override public Vec3 flatDir() { return Casting.flatDir(p, dir); }
        @Override public LivingEntity tellTarget() { return t.target; }
        @Override public Vec3 tellFloor() { return t.floor; }
        @Override public long tellElapsedTicks() { return time - t.start; }
        @Override public Vec3 clip(Vec3 from, Vec3 to) { return Casting.clip(p, from, to); }
        @Override public Vec3 lane(Vec3 from, Vec3 to) {
            if (!m.behavior().flag("break_guard", false)) return Casting.lane(p, from, to);
            Vec3 end = p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, p)).getLocation();
            var hit = wallHit(p, from, end);
            if (hit == null) return end;
            return breakGuard(p, hit.guard) ? hit.at : Casting.lane(p, from, to);
        }
        @Override public LivingEntity lock(double range) { return Casting.lock(p, range); }
        @Override public LivingEntity firstIn(Vec3 from, Vec3 to, double w) { return Casting.firstIn(p, from, to, w); }

        @Override
        public LivingEntity firstAllyIn(Vec3 from, Vec3 to, double width) {
            return Casting.firstAllyIn(p, from, to, width);
        }

        @Override public Vec3 aimedSpot(double width) { return Casting.aimedSpot(p, m, a, dir, width); }
        @Override public Vec3 aimedFloorBelow(Vec3 at) { return Casting.floorBelow(p, at); }
        @Override public List<LivingEntity> areaTargets(Vec3 at, double r, Collection<LivingEntity> skip) {
            return Casting.areaTargets(p, m, at, r, skip);
        }
        @Override public List<LivingEntity> targets(Vec3 from, Vec3 to, double w) { return Casting.targets(p, from, to, w); }
        @Override public List<LivingEntity> nearest(Collection<? extends LivingEntity> found) {
            return CastTargets.nearest(p, m.maxTargets(), found);
        }
        @Override public void shatterNearbyGuards(Vec3 center, double radius) {
            for (var guard : new ArrayList<>(guards.values())) {
                if (guard.owner.level() == p.level() && guard.parts.stream().anyMatch(part ->
                        part.getBoundingBox().getCenter().distanceToSqr(center) <= radius * radius)) breakGuard(p, guard);
            }
        }

        @Override public void restoreRecentHealth() {
            var target = firstAllyIn(a, a.add(dir.scale(m.range())), .65);
            if (!(target instanceof ServerPlayer ally) || ally == p || p.distanceToSqr(ally) > m.range() * m.range()
                    || clip(a, body(ally)).distanceToSqr(body(ally)) > .01) return;
            var st = casters.get(ally.getUUID());
            if (st == null) return;
            reconcileDamage(ally, st, time);
            if (st.healthLoss == null) return;
            float available = 0;
            for (var loss : st.healthLoss) available += loss.amount();
            float remaining = Math.min(available, ally.getMaxHealth() - ally.getHealth());
            if (remaining <= 0) return;
            heal(ally, remaining);
            while (remaining > 0 && !st.healthLoss.isEmpty()) {
                var loss = st.healthLoss.removeFirst();
                if (loss.amount() > remaining) {
                    st.healthLoss.addFirst(new HealthLoss(loss.tick(), loss.amount() - remaining));
                    break;
                }
                remaining -= loss.amount();
            }
            fx("strike", a, body(ally), m.behavior().integer("duration_ticks", 14), 1);
        }

        @Override public void slowFor(LivingEntity target, double fraction, int ticks) {
            var speed = target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speed == null || !target.isAlive() || !SlowBreak.start(target, ticks)) return;
            speed.removeModifier(TIME_SLOW);
            speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(TIME_SLOW,
                    -Math.clamp(fraction, 0, 1), net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            timeSlows.put(target, time + ticks);
            opened(p, m, target, time);
        }

        @Override public void grantSecondOrigin(int ticks, double radius) {
            var allies = p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(radius),
                    ally -> ally != p && ally.isAlive() && !ally.isSpectator() && sameSide(p, ally)
                            && p.distanceToSqr(ally) <= radius * radius);
            for (var ally : allies) {
                var st = casters.computeIfAbsent(ally.getUUID(), ignored -> new CasterState());
                st.originUntil = time + ticks;
                st.originRegen = m.behavior().flt("mana_regen_bonus", .5f);
                st.originDiscount = m.behavior().integer("mana_discount", 1);
                Casting.fx(ally, m, "aura", ally.position(), ally.position().add(ally.getLookAngle()), ticks, 1);
                SecondOrigin.boosted(ally, ticks);  // step 4.8: the ally shows the Second Origin aura
            }
        }

        @Override public double netRadius() { return Casting.netRadius(m); }
        @Override public float effectiveDamage(double raw) { return Casting.effectiveDamage(p, (float) raw); }
        @Override public boolean hit(LivingEntity target, double damage) { return Casting.hit(p, m, target, (float) damage); }
        @Override public List<LivingEntity> blast(Vec3 at, double radius, double damage, Collection<LivingEntity> skip) {
            return Casting.blast(p, m, at, radius, (float) damage, skip);
        }
        @Override public void applyLandedEffects(LivingEntity target, MoveDef src) { Casting.landed(p, src, target); }

        @Override
        public void spawnShot(Vec3 origin, Vec3 ray, double speed, double width, double maxDist, LivingEntity target,
                              int homingDuration, boolean pierce, boolean domeOnEnd, double domeRadius,
                              double damage, Map<LivingEntity, Integer> sharedHits) {
            boolean powerPierce = PowerUps.pierces(p, m);
            if (powerPierce && target != null) {
                ray = body(target).subtract(origin).normalize();
                target = null;
                homingDuration = 0;
            }
            int targetCap = powerPierce ? Integer.MAX_VALUE : m.maxTargets();
            shots.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new SpellShot(m, p, time, origin, ray, speed, width, maxDist, target, homingDuration,
                            pierce || powerPierce, domeOnEnd, domeRadius, targetCap, (float) damage,
                            com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p), sharedHits));
        }

        @Override
        public void queueShot(Vec3 origin, Vec3 ray, double width, double damage, long dueTick,
                              Map<LivingEntity, Integer> sharedHits) {
            queued.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new QueuedShot(m, origin, ray, width, (float) damage,
                            com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p), dueTick, sharedHits));
        }

        @Override
        public void addSweep(Vec3 from, Vec3 to, double width, double damage, int ticks) {
            Casting.sweep(p, m, from, to, width, (float) damage, time, ticks);
        }

        @Override
        public void addDelayed(Vec3 at, double radius, double damage, long dueTick) {
            delayed.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new Delayed(m, at, radius, (float) damage,
                            com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p), dueTick));
        }

        @Override
        public void addRain(Vec3 spot, double radius, double damagePerWave, int waves, int interval, long startTick) {
            rains.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new Rain(m, spot, radius, (float) damagePerWave, waves, interval, startTick,
                            m.behavior().flag("reset_immunity", true),
                            com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p)));
        }

        @Override
        public void addHold(LivingEntity target, int interval, int duration, boolean pin, boolean resetImmunity,
                            boolean slowPlayer, int slowAmp, boolean linkShare) {
            holds.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new Hold(m, target, interval, time, time + duration, resetImmunity, linkShare,
                            com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p)));
            // Evan (Dec 11): Water Lock waits until its lock lets go, then 5 s more (cooldown_after_end_ticks).
            if (m.behavior().flag("cooldown_until_end", false))
                cooldownUntil = Math.max(cooldownUntil,
                        time + duration + Math.max(0, m.behavior().integer("cooldown_after_end_ticks", 0)));
            if (pin) Casting.pin(target, time + duration, false, m);
            if (slowPlayer && target instanceof ServerPlayer)
                SlowBreak.slow(target, duration, slowAmp, p);
            opened(p, m, target, time);
        }

        @Override
        public void addComboLanding(LivingEntity target, double damage, long atTick, boolean resetImmunity) {
            landings.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new Landing(m, target, (float) damage,
                            com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p), atTick, resetImmunity));
        }

        @Override public void pin(LivingEntity target, long untilTick, boolean heavy) {
            Casting.pin(target, untilTick, heavy, m);
            opened(p, m, target, time);
        }
        @Override public void dashCaster(Vec3 flat, double reach) { Casting.dash(p, flat, reach); }
        @Override public void grantDodgePass(int ticks) { dodgePassUntil.put(p.getUUID(), time + Math.max(1, ticks)); }
        @Override public String dodgeDirection() { return dodgeDirs.getOrDefault(p.getUUID(), ""); }
        @Override public void liftCaster(double vy) {
            if (vy > 0) {
                var vel = p.getDeltaMovement();
                p.setDeltaMovement(vel.x, Math.max(vel.y, vy), vel.z);
                p.hurtMarked = true;
                p.fallDistance = 0;
            }
        }

        @Override
        public void rushCaster(Vec3 flat, double reach, double perTick, double width, boolean pierce,
                               double stopOffset, double knockback, double launchY, int momentumTicks) {
            var r = new Rush(m, flat, reach, Math.max(.5, perTick), width, pierce, stopOffset, knockback, launchY,
                    momentumTicks, com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p));
            rushes.put(p.getUUID(), r);
            if (rushStep(p, r)) rushes.remove(p.getUUID());
        }

        @Override
        public boolean teleportEntitySafe(LivingEntity entity, Vec3 dest) {
            BlockPos pos = BlockPos.containing(dest);
            if (!p.level().getWorldBorder().isWithinBounds(pos)) return false;
            AABB box = entity.getBoundingBox().move(dest.subtract(entity.position()));
            if (!p.level().noCollision(entity, box)) return false;
            if (entity instanceof ServerPlayer sp) sp.teleportTo(dest.x, dest.y, dest.z);
            else entity.teleportTo(dest.x, dest.y, dest.z);
            entity.fallDistance = 0;
            return true;
        }

        @Override
        public void clearPins(LivingEntity entity) {
            if (pins.remove(entity) != null && entity instanceof ServerPlayer sp && sp.connection != null)
                ModNetwork.sync(sp);
            Casting.clearHoldsOn(entity);
        }

        @Override public void addAura(int durationTicks) { auras.put(p, new Aura(m, time + durationTicks)); }

        @Override public void heal(LivingEntity target, double amount) {
            com.arcaneguilds.quest.Helpers.heal(p, target, (float) (amount * healing()));
            if (target instanceof ServerPlayer patient) MotionSickness.healingSpell(patient, m.id());
        }

        /** Health points make healing spells stronger. */
        private double healing() {
            return com.arcaneguilds.magic.progress.StatPower.heal(d.stat(com.arcaneguilds.magic.progress.Stat.HEALTH));
        }

        /** Defense points make walls and shields stand longer, though never most of the way to the next one. */
        private int standing(int ticks) {
            if (ticks <= 0) return ticks;
            double more = ticks * com.arcaneguilds.magic.progress.StatPower.shield(
                    d.stat(com.arcaneguilds.magic.progress.Stat.DEFENSE));
            return (int) Math.max(ticks, Math.min(more, displayCooldown(d, m) * GUARD_SHARE));
        }

        /** And they take more hits before they break; 0 stays "any number". */
        private int sturdy(int hits) {
            return (int) (hits * com.arcaneguilds.magic.progress.StatPower.shield(
                    d.stat(com.arcaneguilds.magic.progress.Stat.DEFENSE)));
        }

        @Override public void buffAllies(double radius, String effects) {
            if (effects.isBlank()) return;
            double range = radius * radius;
            for (var ally : p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(radius),
                    other -> other != p && other.isAlive() && !other.isSpectator()
                            && p.distanceToSqr(other) <= range && sameSide(p, other))) {
                applyEffects(ally, effects, m.id());
                com.arcaneguilds.quest.Helpers.boosted(p, ally);
            }
        }

        @Override public void queueRoar() {
            var incoming = new Roar(this, p.serverLevel(), effectiveDamage(m.damage()));
            for (var it = roars.iterator(); it.hasNext();) {
                Roar other = it.next();
                if (!other.valid() || !canClashRoars(incoming, other)) continue;
                it.remove();
                Vec3 midpoint = a.lerp(other.cast.a, 0.5);
                startStruggle(incoming.contender(), other.contender(), midpoint, time, incoming, other);
                return;
            }
            // Evan (Dec 11): a Roar must hit when it shows. Only hold it for the clash window while an enemy player
            // within 16 blocks stands in front of the caster facing them, who could answer with their own Roar.
            if (roarMayBeAnswered(incoming)) roars.add(incoming);
            else incoming.land(incoming.power);
        }
        @Override public String activeFormId() { var f = forms.get(p); return f == null ? null : f.move.id(); }
        @Override public boolean isFormSpent() { var f = forms.get(p); return f != null && f.spent; }
        @Override public void markFormSpent() { var f = forms.get(p); if (f != null) f.spent = true; }

        @Override
        public void enterForm(long untilTick) {
            var old = forms.get(p);
            if (old != null && !old.move.id().equals(m.id())) endForm(p);
            forms.put(p, new Form(m, untilTick));
            // Step 2.9/2.10: a full form brings its own loadout and may change the mage's role.
            if (old == null || !old.move.id().equals(m.id())) {
                var md = state(p);
                md.formRole = FormSlots.isFullForm(m)
                        ? com.arcaneguilds.magic.kit.MagicRole.of(m.behavior().text("role", null)) : null;
                setFormScale(p, m.behavior().num("scale", 1.0));
                if (FormSlots.isFullForm(m)) entrance(p, m);
                Power.syncAttributes(p);
                ModNetwork.sync(p);
            }
        }

        @Override
        public boolean placeAimedShield(int size) {
            var surface = IceGuard.aim(p, size);
            if (surface == null) return false;
            var center = surface.center();
            var front = surface.normal();
            double radius = surface.radius();
            int maxHits = sturdy(m.behavior().integer("hits", SHIELD_HIT_LIMIT));
            // Lasts 1/2/3 s by the size it got (Evan, 2026-12-11), or until a 2nd hit or another cast.
            int life = standing(IceGuard.lifeTicks(IceGuard.sizeOf(radius)));
            guards.put(p, new Guard(p, m, center, front, radius, IceGuard.HEIGHT, time + life, maxHits,
                    IceWallPart.raise(p.serverLevel(), surface)));
            fx("guard", center, center.add(front), life, radius);
            return true;
        }

        @Override
        public boolean placeShieldWall(int size, int hits, long untilTick, boolean reflect) {
            return placeWall(IceGuard.aim(p, size, false), ModRegistry.ICE_WALL.get(), hits, untilTick);
        }

        @Override
        public boolean placeGroundWall(int size, int lifeTicks) {
            return placeWall(IceGuard.aim(p, size, true), ModRegistry.ROCK_WALL.get(), 0, time + lifeTicks);
        }

        /** Every timed wall: the Ice-Make: Shield size and solid columns, lasting until a tick. */
        private boolean placeWall(IceGuard surface, EntityType<IceWallPart> type, int hits, long untilTick) {
            if (surface == null) return false;
            // A cramped spot makes a smaller wall, and a smaller wall stands for less time.
            untilTick = Math.min(untilTick, time + IceGuard.lifeTicks(IceGuard.sizeOf(surface.radius())));
            untilTick = time + standing((int) (untilTick - time));
            hits = sturdy(hits);
            Vec3 center = surface.center(), front = surface.normal();
            var parts = IceWallPart.raise(p.serverLevel(), type, surface);
            guards.put(p, new Guard(p, m, center, front, surface.radius(), IceGuard.HEIGHT, untilTick, hits, parts));
            fx("guard", center, center.add(front), (int) (untilTick - time), surface.radius());
            return true;
        }

        @Override public boolean placePillarRing(int count, int size) {
            int ticks = standing(IceGuard.lifeTicks(size));
            Vec3 center = p.position().add(0, IceGuard.HEIGHT, 0);
            List<IceWallPart> parts = new ArrayList<>();
            double radius = IceGuard.halfWidth(size);
            for (int i = 0; i < count; i++) {
                double angle = i * Math.PI * 2 / count;
                Vec3 outward = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 at = center.add(outward.scale(radius));
                if (!p.level().noCollision(new AABB(at, at).inflate(.25, .99, .25))) {
                    parts.forEach(IceWallPart::discard);
                    return false;
                }
                parts.addAll(IceWallPart.raise(p.serverLevel(), ModRegistry.ROCK_WALL.get(),
                        new IceGuard(at, outward, .25)));
            }
            if (parts.isEmpty()) return false;
            guards.put(p, new Guard(p, m, center, flatDir(), radius, IceGuard.HEIGHT, time + ticks, 0, parts));
            fx("guard", center, center.add(flatDir()), ticks, radius);
            return true;
        }

        @Override public void fx(String phase, Vec3 from, Vec3 to, int ticks, double size) { Casting.fx(p, m, phase, from, to, ticks, size); }
        @Override public void hint(String msg) { Casting.hint(p, msg); }
    }

    private static double netRadius(MoveDef m) {
        return Math.max(1.0, m.radius());
    }

    private static Vec3 floorBelow(ServerPlayer p, Vec3 at) {
        var hit = p.level().clip(new ClipContext(at, at.add(0, -6, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : at;
    }

    private static float effectiveDamage(ServerPlayer p, float raw) {
        return Power.playerDamageFor(p, raw);
    }

    /** Lets {@code m} open the foe up if it left them held or slowed ({@link Openings}). */
    private static void opened(ServerPlayer p, MoveDef m, LivingEntity e, long time) {
        if (e != p && e.isAlive() && (isPinned(e) || timeSlows.containsKey(e) || e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                || e.hasEffect(MobEffects.LEVITATION))) Openings.control(p, m, time);
    }

    private static void landed(ServerPlayer p, MoveDef m, LivingEntity e) {
        BehaviorDef b = m.behavior();
        int slow = Math.round(b.integer("slow_ticks", 0) * PowerUps.iceSlow(p, m));
        if (slow > 0) SlowBreak.slow(e, slow, b.integer("slow_amp", 0), p);
        opened(p, m, e, now(p));
        int ignite = b.integer("ignite_ticks", 0);
        if (ignite > 0) e.igniteForTicks(ignite);
        double damped = b.num("damped_motion", 1.0);
        if (damped < 1.0) e.setDeltaMovement(e.getDeltaMovement().scale(damped));
    }

    private static Vec3 flatDir(ServerPlayer p, Vec3 dir) {
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        return flat.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, p.getYRot()) : flat.normalize();
    }

    private static Vec3 aimedSpot(ServerPlayer p, MoveDef m, Vec3 a, Vec3 dir, double width) {
        Vec3 end = lane(p, a, a.add(dir.scale(m.range())));
        var first = targets(p, a, end, width).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(a)))
                .orElse(null);
        return floorBelow(p, first == null ? end.subtract(dir.scale(0.3)) : first.position().add(0, 0.3, 0));
    }

    private static LivingEntity firstIn(ServerPlayer p, Vec3 a, Vec3 b, double width) {
        return targets(p, a, b, width).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(a)))
                .orElse(null);
    }

    /** Step 2.18: a High Speed run in progress (see {@link BehaviorContext#rushCaster}). */
    private static final class Rush {
        final MoveDef move;
        final Vec3 flat;
        final double perTick, width, stopOffset, knockback, launchY;
        final boolean pierce;
        final int momentumTicks;
        final float spellMult;
        final Set<LivingEntity> struck = new HashSet<>();
        double left;

        Rush(MoveDef move, Vec3 flat, double reach, double perTick, double width, boolean pierce, double stopOffset,
             double knockback, double launchY, int momentumTicks, float spellMult) {
            this.move = move;
            this.flat = flat;
            this.left = reach;
            this.perTick = perTick;
            this.width = width;
            this.pierce = pierce;
            this.stopOffset = stopOffset;
            this.knockback = knockback;
            this.launchY = launchY;
            this.momentumTicks = momentumTicks;
            this.spellMult = spellMult;
        }
    }

    private static final Map<UUID, Rush> rushes = new HashMap<>();

    /** Step 2.18: whether this mage is mid-run (High Speed), for tests and the pose. */
    public static boolean rushing(ServerPlayer p) {
        return rushes.containsKey(p.getUUID());
    }

    /** One tick of a run. Returns true when it is over. */
    private static boolean rushStep(ServerPlayer p, Rush r) {
        if (!p.isAlive() || isPinned(p) || r.left <= 1e-3) return true;
        double step = Math.min(r.perTick, r.left);
        Vec3 eye = p.getEyePosition();
        if (!r.pierce) {
            LivingEntity first = firstIn(p, eye, eye.add(r.flat.scale(step + r.stopOffset)), r.width);
            if (first != null && enemy(p, first)) {
                double gap = Math.sqrt(p.distanceToSqr(first));
                dash(p, r.flat, Math.max(0, Math.min(step, gap - r.stopOffset)));
                if (hit(p, r.move, first, (float) r.move.damage(), r.spellMult)) rushHit(p, r, first);
                return true;
            }
        }
        Vec3 before = p.position();
        dash(p, r.flat, step);
        double moved = p.position().distanceTo(before);
        r.left -= step;
        if (r.pierce) {
            Vec3 a = before.add(0, p.getEyeHeight() - .45, 0), b = p.position().add(0, p.getEyeHeight() - .45, 0);
            for (var e : targets(p, a, b.add(r.flat.scale(.6)), r.width)) {
                if (!r.struck.add(e)) continue;
                if (hit(p, r.move, e, (float) r.move.damage(), r.spellMult)) rushHit(p, r, e);
            }
        }
        p.resetFallDistance();
        return moved < step - .05 || r.left <= 1e-3;
    }

    private static void rushHit(ServerPlayer p, Rush r, LivingEntity e) {
        if (r.knockback > 0 || r.launchY > 0) {
            e.push(r.flat.x * r.knockback, r.launchY, r.flat.z * r.knockback);
            e.hurtMarked = true;
        }
        if (r.momentumTicks > 0) {
            // Momentum: every hit steps the mage's Speed up (I, II, then III) and keeps it going.
            var now = p.getEffect(MobEffects.MOVEMENT_SPEED);
            int amp = now == null ? 0 : Math.min(MOMENTUM_MAX_AMP, now.getAmplifier() + 1);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, r.momentumTicks, amp, false, false, true));
        }
    }

    /** Step 2.18: High Speed momentum tops out at Speed III. */
    public static final int MOMENTUM_MAX_AMP = 2;

    private static void dash(ServerPlayer p, Vec3 flat, double reach) {
        Vec3 to = dashDestination(p, flat, reach);
        if (!p.position().equals(to)) p.teleportTo(to.x, to.y, to.z);
    }

    static Vec3 dashDestination(ServerPlayer p, Vec3 direction, double reach) {
        Vec3 from = p.position(), to = from;
        int steps = (int) Math.round(reach / 0.25);
        for (int i = 1; i <= steps; i++) {
            Vec3 step = direction.scale(i * 0.25);
            if (!p.level().noCollision(p, p.getBoundingBox().move(step))
                    || !p.level().getWorldBorder().isWithinBounds(BlockPos.containing(from.add(step)))
                    || wallHit(p, p.getEyePosition(), p.getEyePosition().add(step)) != null) break;
            to = from.add(step);
        }
        return to;
    }

    private static boolean hit(ServerPlayer p, MoveDef m, LivingEntity e, float damage) {
        return hitRaw(p, m, e, effectiveDamage(p, damage), now(p),
                com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p));
    }

    private static boolean hit(ServerPlayer p, MoveDef m, LivingEntity e, float damage, float spellMult) {
        return hitRaw(p, m, e, effectiveDamage(p, damage), now(p), spellMult);
    }

    private static boolean hitRaw(ServerPlayer p, MoveDef m, LivingEntity e, float damage) {
        return hitRaw(p, m, e, damage, now(p), com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p));
    }

    private static final ResourceKey<DamageType> SLAYER_CONTACT =
            ResourceKey.create(Registries.DAMAGE_TYPE, ArcaneGuilds.id("slayer_contact"));

    /** Evan (Dec 11): spells cast while flying or gliding (wings, elytra) deal less damage. */
    public static final float FLYING_DAMAGE = 0.7f;

    private static boolean hitRaw(ServerPlayer p, MoveDef m, LivingEntity e, float damage, long castStamp, float spellMult) {
        if (!LoadTestMeter.enabled()) return resolveHit(p, m, e, damage, castStamp, spellMult);
        long start = LoadTestMeter.beginHit();
        boolean landed = false;
        try {
            landed = resolveHit(p, m, e, damage, castStamp, spellMult);
            return landed;
        } finally {
            LoadTestMeter.endHit(p, start, landed);
        }
    }

    /** The last spell that hurt each creature: whose it was and which. */
    private record SpellHurt(UUID owner, String move, long tick) {}
    private static final Map<LivingEntity, SpellHurt> spellHurts = new java.util.WeakHashMap<>();

    /**
     * Evan (Dec 26, playtest 0.9.7: "tornado shot isn't doing damage"): Minecraft lets a creature that was just hurt
     * ignore every weaker hit for half a second, so a spell cast right after a gunshot, a spirit's punch or a
     * friend's spell did nothing at all. Each spell now counts by itself; only that same spell's own next hit still
     * has to wait, so spells of many hits keep their strength. Between two mages one mage's own hits still share that
     * half second, whatever they are: every duel was balanced with it (SparringSim), and without it Slayers no longer
     * beat the element they eat. A third party's hit never swallows a spell there either.
     */
    private static void clearOtherHits(ServerPlayer p, MoveDef m, LivingEntity e, long time) {
        if (e.invulnerableTime <= 10) return;
        if (e instanceof ServerPlayer) {
            var by = e.getLastDamageSource() == null ? null : e.getLastDamageSource().getEntity();
            boolean own = by == p || by instanceof SpiritCompanion spirit && p.getUUID().equals(spirit.ownerId);
            if (!own) e.invulnerableTime = 0;
            return;
        }
        var last = spellHurts.get(e);
        if (last == null || time - last.tick > 10 || !last.owner.equals(p.getUUID()) || !last.move.equals(m.id()))
            e.invulnerableTime = 0;
    }

    private static boolean resolveHit(ServerPlayer p, MoveDef m, LivingEntity e, float damage, long castStamp, float spellMult) {
        // Step 4.6: Iced Shell replaces the hit; the caster's life seals the target (IcedShell).
        if (IcedShell.is(m)) return IcedShell.seal(p, m, e);
        if (SlayerPassives.spell(p, e, m)) return false;
        damage = Part8Combat.damage(p, e, m, damage);
        damage = Armour.spellDamage(p, m, SlayerPassives.damage(p, m, e, damage))
                * ItemUpgrades.damage(p, m, e) * StarDress.damage(p, m) * ArmourUpgrades.damage(p, e)
                * com.arcaneguilds.curse.Curses.damage(p, e);
        long time = now(p);
        var casterData = state(p);
        boolean chainEligible = ChainTracker.counts(casterData, m);
        float chainMult = chainEligible && ChainTracker.wouldComplete(p.getUUID(), m.id(), time, castStamp)
                ? ChainTracker.BONUS : 1.0f;
        float eclipseMult = ReactionTracker.damageMultiplier(e, time);
        float comboMult = 1 + ReactionTracker.bonus(ReactionTracker.peek(e, p.getUUID(), m.school(), m.element(), time,
                comboAllies(p, e)));
        // Step 2.11: each move level above 1 adds 5% damage; step 3.11 multiplies 3rd-hit chains & Eclipse.
        var role = MagicKits.role(casterData);
        float roleMult = role == com.arcaneguilds.magic.kit.MagicRole.ATTACKER
                ? com.arcaneguilds.magic.kit.MagicRole.ATTACK_BONUS : 1.0f;
        float finalDamage = Power.applySpellScale(spellMult, e,
                damage * roleMult * PowerUps.damage(p, e) * TravelModes.giantPower(p) * (p.isFallFlying() ? FLYING_DAMAGE : 1f)
                        * com.arcaneguilds.magic.progress.Mastery.damageMultiplier(casterData, m)
                        * com.arcaneguilds.magic.progress.MageRank.prestigeDamage(casterData.prestige())
                        * chainMult * eclipseMult * comboMult * (float) Openings.damage(p, m, time));
        finalDamage = Armour.magicDamageTaken(e, m.element(), finalDamage);
        boolean bonus = Power.isNonBossMonster(e) && Power.config().monsterBonus() > 1.0;
        float hpBefore = e.getHealth();
        boolean respectArmor = m.behavior().flag("armored_contact", false)
                && !m.behavior().flag("armor_piercing", false);
        if (finalDamage > 0) clearOtherHits(p, m, e, time);
        var beast = e instanceof com.arcaneguilds.quest.WildBeast w ? w : null;
        if (beast != null) beast.spell(m.element());                        // water on a fuse, light on a Veil Strider
        boolean accepted = finalDamage > 0 && e.hurt(respectArmor
                ? new DamageSource(p.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SLAYER_CONTACT), p, p)
                : p.damageSources().indirectMagic(p, p), finalDamage);
        if (beast != null) beast.spellOver();
        // Step 2.7: on-hit status effects ("effects"), also for no-damage moves (Stink Flame, Skyscraper).
        String onHit = m.behavior().text("effects", "");
        boolean statusLanded = !onHit.isEmpty() && (accepted || finalDamage <= 0) && e.isAlive();
        if (statusLanded) {
            applyEffects(e, onHit, m.id(), PowerUps.iceSlow(p, m));
            if (finalDamage <= 0) {
                hitFx(p, m, body(e), 0f, false, false);
                com.arcaneguilds.magic.progress.Mastery.onHit(p, m, time);
            }
        }
        float reactionDamage = finalDamage;
        if (accepted) {
            spellHurts.put(e, new SpellHurt(p.getUUID(), m.id(), time));
            Part8Combat.contact(p, e, m);
            ArmourUpgrades.landed(p, e, time);
            String technique = m.behavior().text("technique", "");
            if (technique.equals("keg") || technique.equals("toll")) {
                var state = casters.computeIfAbsent(p.getUUID(), k -> new CasterState());
                if (technique.equals("keg")) {
                    state.kegTarget = e.getUUID();
                    state.kegUntil = time + 60;
                } else {
                    state.tollTarget = e.getUUID();
                    state.tollUntil = time + 60;
                }
            }
            if (e instanceof ServerPlayer victim && e != p) {
                PowerUps.ateSpell(p, casterData.school, victim, m);
                rememberEnemyMove(victim, m, time);
                var guard = guards.get(victim);
                if (guard != null && m.behavior().flag("break_guard", false)
                        && !m.behavior().flag("centered_on_caster", false)) breakGuard(p, guard);
            }
            int burn = m.behavior().integer("burn_ticks", 0);
            if (burn > 0 && e.isAlive()) {
                e.igniteForTicks(burn);
                Nature.lit(p, m, e, burn);
            }
            int stun = m.behavior().integer("stun_ticks", 0);
            if (stun > 0 && e.isAlive()) pin(e, time + stun, false, m);
            int stigma = m.behavior().integer("stigma_ticks", 0);
            if (stigma > 0 && e.isAlive()) Stigma.mark(p, e, stigma);
            float dealt = !e.isDeadOrDying() && hpBefore - e.getHealth() > 0.05f ? hpBefore - e.getHealth() : finalDamage;
            reactionDamage = dealt;
            finishing = e.isDeadOrDying();
            hitFx(p, m, body(e), com.arcaneguilds.quest.StoryFights.shown(e, dealt), bonus, false);
            finishing = false;
            MobWeight.react(p, m, e);  // Part 5: small mobs fly, bosses barely move, big hits stagger
            if (m.behavior().flag("item", false)) WeaponArts.artHit(p, m, e, dealt);
            if (PowerUps.chainLightning(p, m) || m.behavior().flag("chain_lightning", false)) chainLightning(p, m, e, dealt);
            PowerUps.finisher(p, e, finalDamage);
            // Step 2.8: Control magics slow whatever their spells hit for half a second.
            if (role == com.arcaneguilds.magic.kit.MagicRole.CONTROL && e.isAlive() && m.behavior().num("slow_fraction", 0) <= 0)
                SlowBreak.slow(e, com.arcaneguilds.magic.kit.MagicRole.CONTROL_SLOW_TICKS, 0, p);
            if (PracticeArena.isDummy(e)) PracticeArena.recordDummyHit(p, e, dealt);
            com.arcaneguilds.magic.progress.Progression.awardSpellHit(p, castStamp, e);
            com.arcaneguilds.magic.progress.PersonalBests.onHit(p, dealt);
            String farmType = e instanceof net.minecraft.world.entity.Mob && !PracticeArena.isDummy(e)
                    && !e.getType().is(Power.BOSSES)
                    ? net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString() : "";
            com.arcaneguilds.magic.progress.Mastery.onHit(p, m, time, farmType);
        }
        if (accepted || (finalDamage <= 0 && statusLanded)) {
            opened(p, m, e, time);
            afterChainAndReactionHit(p, casterData, m, e, reactionDamage, time, castStamp, chainEligible);
        }
        return accepted;
    }

    private static void afterChainAndReactionHit(ServerPlayer p, MagicData casterData, MoveDef m, LivingEntity e,
                                                 float hitDamage, long time, long castStamp, boolean chainEligible) {
        if (chainEligible) {
            var res = ChainTracker.recordHit(p.getUUID(), m.id(), time, castStamp);
            if (res.completed()) {
                var schoolDef = MagicKits.active().schools().get(casterData.school.id);
                String callout = schoolDef == null ? "Chain!" : schoolDef.chainName();
                var tag = new net.minecraft.nbt.CompoundTag();
                tag.putString("phase", "banner");
                tag.putInt("owner", p.getId());
                tag.putString("text", callout);
                tag.putBoolean("chain", true);
                tag.putString("school", casterData.school.id);
                // Part 5: the third hit lands with its own big burst on the target.
                var at = body(e);
                tag.putString("move", m.id());
                tag.putDouble("x", at.x);
                tag.putDouble("y", at.y);
                tag.putDouble("z", at.z);
                ModNetwork.sendEffect(p, tag);
                com.arcaneguilds.quest.Trials.onChainCompleted(p);
                ModNetwork.sync(p);
            } else if (res.changed()) {
                ModNetwork.sync(p);
            }
        }
        var match = ReactionTracker.onHit(e, p.getUUID(), m.school(), m.element(), time, comboAllies(p, e));
        if (match != null) applyReaction(p, e, match, m, hitDamage, time);
    }

    /** Against a player only guild, team and party mates combine their spells; against monsters everyone does. */
    private static ReactionTracker.AllyCheck comboAllies(ServerPlayer p, LivingEntity target) {
        return !(target instanceof ServerPlayer) ? null : (c1, c2) -> {
            if (p.server == null) return false;
            ServerPlayer a = p.server.getPlayerList().getPlayer(c1);
            ServerPlayer b = p.server.getPlayerList().getPlayer(c2);
            return a != null && b != null && (sameSide(a, b) || com.arcaneguilds.land.Parties.mates(a).contains(b));
        };
    }

    private static void applyReaction(ServerPlayer secondCaster, LivingEntity target, ReactionTracker.Match match,
                                      MoveDef secondMove, float secondHitDamage, long time) {
        Vec3 at = body(target);
        ServerPlayer firstCaster = secondCaster.server == null ? null
                : secondCaster.server.getPlayerList().getPlayer(match.firstCaster());
        switch (match.reaction()) {
            case FIRESTORM -> {
                float burst = Math.max(0.5f, secondHitDamage * ReactionTracker.FIRESTORM_RATIO);
                var area = new AABB(at, at).inflate(ReactionTracker.FIRESTORM_RADIUS + 1);
                for (var other : secondCaster.level().getEntitiesOfClass(LivingEntity.class, area,
                        cand -> cand != secondCaster && cand != firstCaster
                                && enemy(secondCaster, cand)
                                && (firstCaster == null || enemy(firstCaster, cand)))) {
                    if (closest(other.getBoundingBox(), at).distanceToSqr(at)
                            > ReactionTracker.FIRESTORM_RADIUS * ReactionTracker.FIRESTORM_RADIUS) continue;
                    if (clip(secondCaster, at, body(other)).distanceToSqr(body(other)) > 0.01) continue;
                    int prevInvuln = other.invulnerableTime;
                    other.invulnerableTime = 0;
                    boolean hurt = other.hurt(secondCaster.damageSources().indirectMagic(secondCaster, secondCaster), burst);
                    if (!hurt) other.invulnerableTime = prevInvuln;
                }
            }
            case SHOCK -> {
                if (target.isAlive()) pin(target, time + ReactionTracker.SHOCK_STUN_TICKS, false, secondMove, true);
            }
            case FREEZE -> {
                if (target.isAlive()) {
                    pin(target, time + ReactionTracker.FREEZE_BIND_TICKS, false, secondMove, false);
                    SlowBreak.slow(target, ReactionTracker.FREEZE_BIND_TICKS, 3, secondCaster);
                }
            }
            case STEAM -> {
                if (target.isAlive())
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,
                            ReactionTracker.STEAM_BLIND_TICKS, 0), secondCaster);
            }
            case COMBO -> {
                // The extra damage already counted in the hit itself.
            }
            case ECLIPSE -> {
                // Damage multiplier is already active on target in ReactionTracker for 60 ticks.
            }
        }
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("phase", "reaction");
        tag.putString("reaction", match.reaction().id);
        tag.putString("first", match.firstElement());
        tag.putString("second", match.secondElement());
        tag.putDouble("x", at.x);
        tag.putDouble("y", at.y);
        tag.putDouble("z", at.z);
        ModNetwork.broadcastEffect(secondCaster.serverLevel(), at, tag);
    }

    private static void chainLightning(ServerPlayer p, MoveDef m, LivingEntity primary, float damage) {
        Vec3 from = body(primary);
        double rangeSq = 6 * 6;
        var nearby = p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(6),
                e -> e != primary && enemy(p, e) && body(e).distanceToSqr(from) <= rangeSq);
        var next = nearby.stream().filter(e -> clip(p, from, body(e)).distanceToSqr(body(e)) <= .01)
                .min(Comparator.comparingDouble(e -> body(e).distanceToSqr(from))).orElse(null);
        if (next == null) return;
        Vec3 to = body(next);
        if (!SlayerPassives.spell(p, next, "lightning", "", m.school()))
            next.hurt(p.damageSources().indirectMagic(p, p), damage * .4f);
        PowerUps.actionFx(p, "powerup_chain", from, to);
    }

    private static void sweep(ServerPlayer p, MoveDef m, Vec3 a, Vec3 b, double width, float damage, long time, int ticks) {
        Vec3 end = lane(p, a, b);
        if (ticks < 0) ticks = SpellGeometry.sweepTicks(a.distanceTo(end));
        fx(p, m, "strike", a, end, ticks, width);
        sweeps.computeIfAbsent(p, k -> new ArrayList<>())
                .add(new Sweep(m, a, end, width, damage,
                        com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p),
                        time, ticks, PowerUps.pierces(p, m) ? Integer.MAX_VALUE : m.maxTargets(),
                        Collections.newSetFromMap(new IdentityHashMap<>())));
    }

    private static boolean sweepStep(ServerPlayer p, Sweep s, long time) {
        double u = SpellGeometry.sweepFront(time - s.start, s.ticks);
        if (u <= 0) return false;
        Vec3 front = s.from.lerp(s.to, u);
        for (var e : nearest(p, s.targetCap, targets(p, s.from, front, s.width))) {
            if (s.struck.size() >= s.targetCap) break;
            if (s.struck.add(e) && hit(p, s.move, e, s.damage, s.spellMult)) landed(p, s.move, e);
        }
        return u >= 1;
    }

    private static List<LivingEntity> areaTargets(ServerPlayer p, MoveDef m, Vec3 at, double radius,
                                                  Collection<LivingEntity> already) {
        return areaTargets(p, m, at, radius, already, e -> enemy(p, e));
    }

    private static List<LivingEntity> areaTargets(ServerPlayer p, MoveDef m, Vec3 at, double radius,
                                                 Collection<LivingEntity> already, java.util.function.Predicate<LivingEntity> allowed) {
        var out = new ArrayList<LivingEntity>();
        var area = new AABB(at, at).inflate(radius);
        var found = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, area.inflate(1), allowed));
        found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        int left = m.maxTargets() - already.size();
        for (var e : found) {
            if (left <= 0) break;
            if (already.contains(e)) continue;
            Vec3 near = closest(e.getBoundingBox(), at);
            if (near.distanceToSqr(at) > radius * radius) continue;
            if (clip(p, at, body(e)).distanceToSqr(body(e)) > 0.01) continue;
            out.add(e);
            left--;
        }
        return out;
    }

    private static List<LivingEntity> blast(ServerPlayer p, MoveDef m, Vec3 at, double radius, float damage,
                                            Collection<LivingEntity> already) {
        return blastRaw(p, m, at, radius, effectiveDamage(p, damage),
                com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p), already);
    }

    private static List<LivingEntity> blast(ServerPlayer p, MoveDef m, Vec3 at, double radius, float damage,
                                            float spellMult, Collection<LivingEntity> already) {
        return blastRaw(p, m, at, radius, effectiveDamage(p, damage), spellMult, already);
    }

    private static List<LivingEntity> blastRaw(ServerPlayer p, MoveDef m, Vec3 at, double radius, float damage,
                                               float spellMult, Collection<LivingEntity> already) {
        var struck = new ArrayList<LivingEntity>();
        for (var e : areaTargets(p, m, at, radius, already))
            if (hitRaw(p, m, e, damage, now(p), spellMult)) struck.add(e);
        return struck;
    }

    private static Vec3 closest(AABB box, Vec3 v) {
        return new Vec3(
                Math.clamp(v.x, box.minX, box.maxX),
                Math.clamp(v.y, box.minY, box.maxY),
                Math.clamp(v.z, box.minZ, box.maxZ));
    }

    /**
     * The homing path toward {@code aim}. Step 2.16: a rookie Homing Shot aims between where the target
     * stood at the cast and where it is now ({@code SpellShot.turn}), so sidestepping can dodge it.
     */
    private static Vec3 homingPoint(Vec3 origin, Vec3 dir, Vec3 aim, int step, int duration) {
        double u = step / (double) Math.max(1, duration);
        Vec3 side = new Vec3(-dir.z, 0, dir.x).scale(Math.sin(u * Math.PI) * 0.9);
        return origin.lerp(aim, u).add(side);
    }

    private static final class ShotStep {
        final SpellShot shot;
        final Vec3 oldPos, end;
        final Direction blockFace;
        final WallHit wall;
        final LivingEntity earliestMob;
        final double earliestDistSq;
        boolean killedInClash;

        ShotStep(SpellShot shot, Vec3 oldPos, Vec3 end, Direction blockFace, WallHit wall,
                 LivingEntity earliestMob, double earliestDistSq) {
            this.shot = shot;
            this.oldPos = oldPos;
            this.end = end;
            this.blockFace = blockFace;
            this.wall = wall;
            this.earliestMob = earliestMob;
            this.earliestDistSq = earliestDistSq;
        }
    }

    private static boolean roarMayBeAnswered(Roar roar) {
        Context c = roar.cast;
        for (ServerPlayer other : roar.level.players()) {
            if (other == c.p || !other.isAlive() || other.isSpectator() || !enemy(c.p, other)) continue;
            Vec3 between = other.getEyePosition().subtract(c.a);
            if (between.lengthSqr() > 16 * 16 || between.lengthSqr() < 1e-6) continue;
            Vec3 heading = between.normalize();
            if (c.dir.dot(heading) > 0.7 && other.getLookAngle().dot(heading) < -0.7) return true;
        }
        return false;
    }

    private static boolean canClashRoars(Roar incoming, Roar other) {
        Context a = incoming.cast, b = other.cast;
        if (incoming.level != other.level || !enemy(a.p, b.p) || !enemy(b.p, a.p)
                || a.time - b.time > 10 || !a.m.element().equals(b.m.element())) return false;
        Vec3 between = b.a.subtract(a.a);
        if (between.lengthSqr() > 16 * 16 || between.lengthSqr() < 1e-6 || a.dir.dot(b.dir) >= -0.7) return false;
        Vec3 heading = between.normalize();
        return a.dir.dot(heading) > 0.7 && b.dir.dot(heading) < -0.7
                && clip(a.p, a.a, b.a).distanceToSqr(b.a) < 0.01;
    }

    private static void startStruggle(SpellShot a, SpellShot b, Vec3 point, long time, Roar roarA, Roar roarB) {
        a.struggling = true;
        b.struggling = true;
        a.pos = point;
        b.pos = point;
        struggles.add(new Struggle(a, b, point, time + STRUGGLE_TICKS, roarA, roarB));
        for (SpellShot shot : List.of(a, b)) {
            fx(shot.owner, shot.move, "clash", point, point.add(shot.direction), 3, 1);
            fx(shot.owner, shot.move, "struggle", point, point.add(shot.direction), STRUGGLE_TICKS, shot.damage);
        }
    }

    private static void resolveStruggles(long time) {
        if (struggles.isEmpty()) return;
        var resolvedRoars = new ArrayList<Struggle>();
        var it = struggles.iterator();
        while (it.hasNext()) {
            Struggle st = it.next();
            if (!st.a.owner.isAlive() || !st.b.owner.isAlive()
                    || (st.roarA != null && (!st.roarA.valid() || !st.roarB.valid()))) {
                st.a.damage = 0;
                st.b.damage = 0;
                st.a.struggling = false;
                st.b.struggling = false;
                removeShot(st.a);
                removeShot(st.b);
                it.remove();
                continue;
            }
            if (time < st.endsAt) continue;
            var outcome = BehaviorMath.resolveStruggle(st.powerA, st.a.move.element(), st.powerB, st.b.move.element());
            st.a.struggling = false;
            st.b.struggling = false;
            st.a.pos = st.point;
            st.b.pos = st.point;
            st.a.damage = outcome.remainingA();
            st.b.damage = outcome.remainingB();
            fx(st.a.owner, st.a.move, "clash", st.point, st.point.add(st.a.direction), 1, 1);
            fx(st.b.owner, st.b.move, "clash", st.point, st.point.add(st.b.direction), 1, 1);
            if (outcome.remainingA() > 0f && outcome.remainingB() <= 0f) {
                recordClashWin(st.a.owner, st.a.move, st.point, st.a.direction);
                com.arcaneguilds.magic.progress.PersonalBests.onStruggleWin(st.a.owner, st.powerA);
            } else if (outcome.remainingB() > 0f && outcome.remainingA() <= 0f) {
                recordClashWin(st.b.owner, st.b.move, st.point, st.b.direction);
                com.arcaneguilds.magic.progress.PersonalBests.onStruggleWin(st.b.owner, st.powerB);
            }
            if (st.roarA != null) resolvedRoars.add(st);
            if (st.a.damage <= 0) removeShot(st.a);
            if (st.b.damage <= 0) removeShot(st.b);
            it.remove();
        }
        // Death callbacks may clear a caster's active struggle. Apply damage after draining the iterator.
        for (Struggle st : resolvedRoars) {
            st.roarA.land(st.a.damage);
            st.roarB.land(st.b.damage);
        }
    }

    private static void advanceShots(MinecraftServer server) {
        long time = server.overworld().getGameTime();
        resolveStruggles(time);
        var steps = new ArrayList<ShotStep>();
        for (var list : shots.values()) {
            list.removeIf(s -> {
                if (!s.owner.isAlive() || s.owner.isSpectator() || s.damage <= 0) return true;
                if (s.struggling) return false;
                if (s.target != null && (!enemy(s.owner, s.target)
                        || !s.owner.hasLineOfSight(s.target)
                        || s.origin.distanceTo(body(s.target)) > s.maxDistance + 1)) return true;
                Vec3 oldPos = s.pos;
                Vec3 nextPos;
                double slow = Exceeds.shotSlowFactor(s.owner.serverLevel(), oldPos, s.owner);
                if (s.target != null) {
                    if (slow >= 0.99 || time % 3 == 0) s.age++;
                    nextPos = homingPoint(s.origin, s.direction, s.lockAt.lerp(body(s.target), s.turn), s.age,
                            s.homingDuration);
                } else {
                    double step = Math.min(s.speed * slow, Math.max(0, s.maxDistance - s.traveled));
                    nextPos = oldPos.add(s.direction.scale(step));
                }
                var blockHit = s.owner.level().clip(new ClipContext(oldPos, nextPos,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s.owner));
                Vec3 blockEnd = blockHit.getLocation();
                WallHit wall = wallHit(s.owner, oldPos, blockEnd);
                Vec3 end = wall != null ? wall.at : blockEnd;
                Direction blockFace = wall == null && blockHit.getType() == HitResult.Type.BLOCK
                        && (s.bounces > 0 || blockEnd.distanceToSqr(nextPos) > 1e-6)
                        ? blockHit.getDirection() : null;
                LivingEntity earliest = null;
                double earliestDist = Double.MAX_VALUE;
                if (!s.pierce) {
                    var contacts = targets(s.owner, oldPos, end, s.width);
                    if (s.target != null) contacts.removeIf(e -> e != s.target);
                    earliest = contacts.stream()
                            .min(Comparator.comparingDouble(e -> oldPos.distanceToSqr(body(e))))
                            .orElse(null);
                    if (earliest != null) earliestDist = oldPos.distanceToSqr(body(earliest));
                }
                steps.add(new ShotStep(s, oldPos, end, blockFace, wall, earliest, earliestDist));
                return false;
            });
        }
        // R8 + Part C #10/#11: mid-air clashes with element advantages & 10-tick head-on struggles.
        for (int i = 0; i < steps.size(); i++) {
            ShotStep a = steps.get(i);
            if (a.killedInClash || a.shot.struggling || a.shot.damage <= 0) continue;
            for (int j = i + 1; j < steps.size(); j++) {
                ShotStep b = steps.get(j);
                if (b.killedInClash || b.shot.struggling || b.shot.damage <= 0) continue;
                if (a.shot.owner.level() != b.shot.owner.level() || sameSide(a.shot.owner, b.shot.owner)) continue;
                double radius = a.shot.width + b.shot.width;
                var hit = SpellGeometry.closestSegments(
                        a.oldPos.x, a.oldPos.y, a.oldPos.z, a.end.x, a.end.y, a.end.z,
                        b.oldPos.x, b.oldPos.y, b.oldPos.z, b.end.x, b.end.y, b.end.z);
                if (hit.distSq() > radius * radius) continue;
                Vec3 midA = a.oldPos.lerp(a.end, hit.tA());
                Vec3 midB = b.oldPos.lerp(b.end, hit.tB());
                if (a.earliestMob != null && a.oldPos.distanceToSqr(midA) > a.earliestDistSq) continue;
                if (b.earliestMob != null && b.oldPos.distanceToSqr(midB) > b.earliestDistSq) continue;
                Vec3 mid = midA.lerp(midB, 0.5);

                if (BehaviorMath.isHeadOn(
                        a.shot.direction.x, a.shot.direction.y, a.shot.direction.z,
                        b.shot.direction.x, b.shot.direction.y, b.shot.direction.z)) {
                    a.killedInClash = true;
                    b.killedInClash = true;
                    startStruggle(a.shot, b.shot, mid, time, null, null);
                    break;
                }

                var outcome = Elements.resolveClash(
                        a.shot.damage, a.shot.move.element(), b.shot.damage, b.shot.move.element());
                a.shot.damage = outcome.remainingA();
                b.shot.damage = outcome.remainingB();
                if (a.shot.damage <= 0) a.killedInClash = true;
                if (b.shot.damage <= 0) b.killedInClash = true;
                fx(a.shot.owner, a.shot.move, "clash", mid, mid.add(a.shot.direction), 1, 1);
                fx(b.shot.owner, b.shot.move, "clash", mid, mid.add(b.shot.direction), 1, 1);
                if (outcome.remainingA() > 0f && outcome.remainingB() <= 0f) {
                    recordClashWin(a.shot.owner, a.shot.move, mid, a.shot.direction);
                } else if (outcome.remainingB() > 0f && outcome.remainingA() <= 0f) {
                    recordClashWin(b.shot.owner, b.shot.move, mid, b.shot.direction);
                }
                if (a.killedInClash) break;
            }
        }
        for (ShotStep step : steps) {
            SpellShot s = step.shot;
            if (s.struggling) continue;
            boolean done = step.killedInClash || s.damage <= 0;
            if (!done) {
                if (s.weaponRound != null)
                    WeaponArts.effect(s.owner, s.weaponRound.entry(), "weapon_trace", step.oldPos, step.end, s.move.element());
                if (s.perTickFx) fx(s.owner, s.move, "strike", step.oldPos, step.end, 4, 1);
                var contacts = targets(s.owner, step.oldPos, step.end, s.width);
                if (s.target != null) contacts.removeIf(e -> e != s.target);
                contacts.sort(Comparator.comparingDouble(e -> step.oldPos.distanceToSqr(body(e))));
                if (!s.pierce) {
                    if (!contacts.isEmpty()) {
                        var target = contacts.getFirst();
                        boolean shouldHit = true;
                        if (s.castHits != null) {
                            int cap = s.move.behavior().integer("max_hits_per_target", 3);
                            int count = s.castHits.getOrDefault(target, 0);
                            if (count >= cap) shouldHit = false;
                            else {
                                s.castHits.put(target, count + 1);
                                if (s.resetImmunity) target.invulnerableTime = 0;
                            }
                        }
                        if (shouldHit && shotHit(s, target)) {
                            if (s.move.behavior().flag("push_on_impact", false)) pushFromShot(s, target);
                            landed(s.owner, s.move, target);
                            s.struck.add(target);
                        }
                        if (s.domeOnEnd)
                            blastRaw(s.owner, s.move, body(target), s.domeRadius, s.damage, s.spellMult, s.struck);
                        done = true;
                    }
                } else {
                    for (var e : contacts) {
                        if (s.struck.size() >= s.maxTargets) break;
                        if (s.castHits != null && !s.castHits.containsKey(e) && s.castHits.size() >= s.maxTargets) continue;
                        if (s.struck.add(e)) {
                            if (s.castHits != null) s.castHits.merge(e, 1, Integer::sum);
                            if (shotHit(s, e)) {
                                pushFromShot(s, e);
                                landed(s.owner, s.move, e);
                            }
                        }
                    }
                }
            }
            if (!done) {
                if (step.wall != null) {
                    if (!s.move.behavior().flag("break_guard", false) || !breakGuard(s.owner, step.wall.guard))
                        clash(step.wall.guard, step.wall.at, s.owner);
                    done = true;
                } else if (step.blockFace != null) {
                    if (s.bounces > 0) {
                        Vec3 normal = Vec3.atLowerCornerOf(step.blockFace.getNormal());
                        s.direction = s.direction.subtract(normal.scale(2 * s.direction.dot(normal)));
                        s.traveled += step.oldPos.distanceTo(step.end);
                        s.pos = step.end.add(normal.scale(0.01));
                        s.bounces--;
                    } else {
                        if (s.domeOnEnd)
                            blastRaw(s.owner, s.move, step.end, s.domeRadius, s.damage, s.spellMult, s.struck);
                        done = true;
                    }
                } else {
                    s.pos = step.end;
                    s.traveled += step.oldPos.distanceTo(step.end);
                    boolean reached = s.target != null
                            ? s.age >= s.homingDuration
                            : s.traveled >= s.maxDistance - 1e-4;
                    if (reached) {
                        if (s.domeOnEnd)
                            blastRaw(s.owner, s.move, step.end, s.domeRadius, s.damage, s.spellMult, s.struck);
                        done = true;
                    }
                }
            }
            if (done) removeShot(s);
        }
    }

    static List<LivingEntity> weaponTargets(ServerPlayer p, Vec3 from, Vec3 to, int cap) {
        var contacts = targets(p, from, clip(p, from, to), .38);
        contacts.sort(Comparator.comparingDouble(target -> target.distanceToSqr(from)));
        return contacts.subList(0, Math.min(cap, contacts.size()));
    }

    static LivingEntity weaponArcTarget(ServerPlayer p, LivingEntity primary, double range) {
        Vec3 from = body(primary);
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(range),
                e -> e != primary && enemy(p, e) && body(e).distanceToSqr(from) <= range * range
                        && clip(p, from, body(e)).distanceToSqr(body(e)) <= .01).stream()
                .min(Comparator.comparingDouble(e -> body(e).distanceToSqr(from))).orElse(null);
    }

    static void weaponShot(ServerPlayer p, WeaponArts.Round round, float raw, double speed) {
        var move = round.move();
        var shot = new SpellShot(move, p, now(p), p.getEyePosition(), p.getLookAngle(), speed, .27,
                move.range(), null, 0, false, false, 0, 1, effectiveDamage(p, raw),
                com.arcaneguilds.magic.progress.Stats.magicPowerMultiplier(p), null);
        shot.weaponRound = round;
        shots.computeIfAbsent(p, ignored -> new ArrayList<>()).add(shot);
    }

    private static void pushFromShot(SpellShot shot, LivingEntity target) {
        double strength = shot.move.behavior().num("knockback", 0);
        if (strength > 0) {
            target.push(shot.direction.x * strength, shot.move.behavior().num("vertical_push", 0.14),
                    shot.direction.z * strength);
        }
    }

    private static boolean shotHit(SpellShot shot, LivingEntity target) {
        if (shot.weaponRound != null)
            return WeaponArts.roundHit(shot.owner, shot.weaponRound, target, shot.damage, shot.spellMult);
        var caster = casters.get(shot.owner.getUUID());
        boolean ignite = caster != null && caster.kegUntil > now(shot.owner)
                && target.getUUID().equals(caster.kegTarget) && shot.move.school().equals(School.GUNS_MAGIC.id)
                && !shot.move.behavior().text("technique", "").equals("keg");
        // castHits already counts this card, so the first one lands at its listed damage.
        float flush = shot.castHits == null ? 1 : Part8Combat.flush(shot.move, shot.castHits.getOrDefault(target, 1) - 1);
        boolean hit = hitRaw(shot.owner, shot.move, target, shot.damage * (ignite ? 1.2f : 1f) * flush, shot.stamp, shot.spellMult);
        if (hit && ignite) {
            caster.kegTarget = null;
            blastRaw(shot.owner, shot.move, body(target), 2.5, shot.damage * .45f, shot.spellMult, java.util.List.of(target));
        }
        if (hit && !shot.pierce && shot.move.behavior().text("technique", "").equals("double_down")) {
            // Only the initial card can queue another. Queued shots pierce and share the original target cap.
            queued.computeIfAbsent(shot.owner, k -> new ArrayList<>()).add(new QueuedShot(shot.move,
                    shot.origin, shot.direction, shot.width, shot.damage * .7f, shot.spellMult, now(shot.owner) + 11, null));
        }
        return hit;
    }

    /** A shot taken out of the air: where it was, where it was going and how much of its range was left. */
    record TakenShot(Vec3 at, Vec3 direction, double left) {}

    /** Removes {@code m}'s shot from the air so the spell can turn it into something else; null if none is flying. */
    static TakenShot takeShot(ServerPlayer p, MoveDef m) {
        var flying = shots.get(p);
        if (flying == null) return null;
        for (var s : flying) {
            if (s.struggling || s.damage <= 0 || !s.move.id().equals(m.id())) continue;
            removeShot(s);
            return new TakenShot(s.pos, s.direction, s.maxDistance - s.traveled);
        }
        return null;
    }

    /** True if a foe's magic shot is passing through {@code box} this tick. */
    static boolean enemyShotThrough(ServerPlayer p, AABB box) {
        for (var list : shots.values())
            for (var s : list) {
                if (s.struggling || s.owner == p || s.owner.level() != p.level() || !enemy(p, s.owner)) continue;
                var near = box.inflate(s.width);
                if (near.contains(s.pos) || near.clip(s.pos.subtract(s.direction.scale(s.speed)), s.pos).isPresent())
                    return true;
            }
        return false;
    }

    private static void removeShot(SpellShot s) {
        var list = shots.get(s.owner);
        if (list == null) return;
        list.remove(s);
        if (list.isEmpty()) shots.remove(s.owner);
    }

    public static void tick(MinecraftServer server) {
        long loadStart = LoadTestMeter.enabled() ? System.nanoTime() : 0;
        for (var p : server.getPlayerList().getPlayers()) {
            fireBuffered(p);
            advance(p);
            PowerUps.tick(p);
            Armour.tickFlash(p);
        }
        if (loadStart != 0) {
            // Fake players are world entities but never join the connected-player list.
            for (var bot : LoadTestMeter.players()) {
                advance(bot);
                PowerUps.tick(bot);
            }
        }
        WeaponArts.tick(server);
        expireTimeSlows(server);
        advanceRoars(server);
        advanceShots(server);
        flushHits();
        if (loadStart != 0) {
            long nanos = System.nanoTime() - loadStart;
            int liveShots = 0;
            for (var mage : LoadTestMeter.players()) {
                var state = casters.get(mage.getUUID());
                if (state != null && state.shots != null) liveShots += state.shots.size();
            }
            LoadTestMeter.castingTick(nanos, liveShots);
        }
    }

    private static void advanceRoars(MinecraftServer server) {
        if (roars.isEmpty()) return;
        long time = server.overworld().getGameTime();
        var ready = new ArrayList<Roar>();
        for (var it = roars.iterator(); it.hasNext();) {
            Roar roar = it.next();
            if (roar.level.getServer() != server) continue;
            if (!roar.valid() || time >= roar.cast.time + 10) {
                it.remove();
                ready.add(roar);
            }
        }
        for (Roar roar : ready) roar.land(roar.power);
    }

    private static void advance(ServerPlayer p) {
        long time = now(p);
        if (!p.isAlive() || p.isSpectator()) {
            clear(p);
            return;
        }
        Part8Combat.tick(p, time);
        var caster = casters.get(p.getUUID());
        if (caster != null) {
            if (caster.kegUntil <= time) caster.kegTarget = null;
            if (caster.tollUntil <= time) caster.tollTarget = null;
            reconcileDamage(p, caster, time);
            if (time >= caster.memoryUntil) caster.memoryUntil = 0;
            if (time >= caster.enemyMoveUntil) caster.enemyMove = null;
            showMemory(p, caster, time);
            if (time >= caster.originUntil) caster.originUntil = 0;
            if (caster.empty()) casters.remove(p.getUUID());
        }
        TravelModes.tick(p);
        Exceeds.tick(p);
        ManaCharge.tick(p);
        SpiritCompanions.tick(p);  // step 4.8b
        var rush = rushes.get(p.getUUID());
        if (rush != null && rushStep(p, rush)) rushes.remove(p.getUUID());
        var f = forms.get(p);
        if (f != null) TakeOver.tick(p, f.move);
        if (f != null && time >= f.until) endForm(p);
        else if (f != null && f.until == Long.MAX_VALUE) {
            var d = state(p);
            if (!isDrawnSoulPartial(p, d, f.move)) {
                float drain = (float) f.move.behavior().num("drain_per_sec", FORM_DRAIN);
                if (!d.drain(drain / 20f, time)) {
                    boolean full = FormSlots.isFullForm(f.move);
                    endForm(p);
                    if (full) {
                        // Step 2.11 pick 5: riding a full form to empty leaves the mage exhausted for a moment.
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EXHAUST_TICKS, 1));
                        hint(p, "Out of Mana: the transformation fades and you are exhausted.");
                        var soul = drawnSoul(p, d);
                        MoveDef partial = soul == null ? null : MagicKits.def(soul.form());
                        if (partial != null) enterDrawnSoulPartial(p, partial);
                    } else hint(p, "Out of Mana: the transformation fades.");
                    ModNetwork.sync(p);
                } else if (time % 10 == 0) ModNetwork.syncMana(p);
            }
        }
        var g = guards.get(p);
        if (g != null && time >= g.until) endGuard(p, g);
        else if (g != null) {
            float drain = (float) g.move.behavior().num("drain_per_sec", SHIELD_DRAIN);
            if (drain > 0) {
                var d = state(p);
                if (!d.drain(drain / 20f, time)) {
                    endGuard(p, g);
                    hint(p, "Out of Mana: the ice wall melts.");
                    ModNetwork.sync(p);
                } else if (time % 10 == 0 && forms.get(p) == null) ModNetwork.syncMana(p);
            }
        }
        var t = pending.get(p);
        if (t != null) {
            if (!ModNetwork.owns(p, t.move)) pending.remove(p);
            else if (time >= t.start + t.windup) commit(p, t);
        }
        var q = queued.get(p);
        if (q != null) {
            q.removeIf(qs -> {
                if (time < qs.due) return false;
                shots.computeIfAbsent(p, k -> new ArrayList<>())
                        .add(new SpellShot(qs.move, p, time, qs.origin, qs.direction,
                                Math.max(SHOT_SPEED, qs.move.range() / Math.max(1, SpellGeometry.sweepTicks(qs.move.range()))),
                                qs.width, qs.move.range(), null, 0, true, false, 0, qs.move.maxTargets(),
                                qs.damage, qs.spellMult, qs.sharedHits));
                return true;
            });
            if (q.isEmpty()) queued.remove(p);
        }
        var list = sweeps.get(p);
        if (list != null) {
            list.removeIf(s -> sweepStep(p, s, time));
            if (list.isEmpty()) sweeps.remove(p);
        }
        var due = landings.get(p);
        if (due != null) {
            due.removeIf(l -> {
                if (time < l.at) return false;
                if (enemy(p, l.target)) {
                    if (l.resetImmunity) l.target.invulnerableTime = 0;
                    if (hit(p, l.move, l.target, l.damage, l.spellMult)) landed(p, l.move, l.target);
                }
                return true;
            });
            if (due.isEmpty()) landings.remove(p);
        }
        var held = holds.get(p);
        if (held != null) {
            var snapshot = new ArrayList<>(held);
            for (var h : snapshot) {
                if (!held.contains(h)) continue;
                if (!h.target.isAlive() || !enemy(p, h.target)) {
                    pins.remove(h.target);
                    held.remove(h);
                    continue;
                }
                if (time >= h.next && time < h.until) {
                    if (h.resetImmunity) h.target.invulnerableTime = 0;
                    hit(p, h.move, h.target, (float) h.move.damage(), h.spellMult);
                    h.next += h.interval;
                }
                if (time >= h.until) held.remove(h);
            }
            if (held.isEmpty()) holds.remove(p);
        }
        var blasts = delayed.get(p);
        if (blasts != null) {
            blasts.removeIf(b -> {
                if (time < b.due) return false;
                blast(p, b.move, b.at, b.radius, b.damage, b.spellMult, List.of());
                return true;
            });
            if (blasts.isEmpty()) delayed.remove(p);
        }
        var rainList = rains.get(p);
        if (rainList != null) {
            rainList.removeIf(r -> {
                if (time < r.nextDue) return false;
                for (var e : areaTargets(p, r.move, r.at, r.radius, List.of())) {
                    if (r.resetImmunity) e.invulnerableTime = 0;
                    if (hit(p, r.move, e, r.damagePerWave, r.spellMult)) {
                        double strength = r.move.behavior().num("knockback", 0);
                        if (strength > 0) {
                            Vec3 away = new Vec3(e.getX() - r.at.x, 0, e.getZ() - r.at.z).normalize();
                            e.push(away.x * strength, 0.14, away.z * strength);
                            e.hurtMarked = true;
                        }
                    }
                }
                r.wavesLeft--;
                r.nextDue += r.interval;
                return r.wavesLeft <= 0;
            });
            if (rainList.isEmpty()) rains.remove(p);
        }
        var aura = auras.get(p);
        if (aura != null && time >= aura.until) {
            auras.remove(p);
            if (aura.plates > 0) fx(p, aura.move, "end", p.position(), p.position(), 2, 1);
        }
        enforcePinVelocity(p, time);
        holdPinPosition(p);
    }

    private static void enforcePinVelocity(LivingEntity living, long time) {
        var pin = pins.get(living);
        if (pin == null) return;
        if (!living.isAlive() || time >= pin.until) {
            pins.remove(living);
            if (living.isAlive()) startFreeWindow(living, time);
            if (living instanceof ServerPlayer sp && sp.connection != null) ModNetwork.sync(sp);
            return;
        }
        double vy = pin.heavyGravity && !living.isNoGravity() && !living.onGround()
                ? Math.min(living.getDeltaMovement().y, -0.5)
                : Math.min(0, living.getDeltaMovement().y);
        living.setDeltaMovement(0, vy, 0);
        living.hurtMarked = true;
        if (living instanceof Mob mob) mob.getNavigation().stop();
    }

    private static void holdPinPosition(LivingEntity living) {
        if (!living.isAlive()) {
            pins.remove(living);
            return;
        }
        var pin = pins.get(living);
        if (pin == null) return;
        if (pin.heavyGravity && living.getY() < pin.anchor.y) {
            pin = new Pin(new Vec3(pin.anchor.x, living.getY(), pin.anchor.z), pin.until, true, pin.source, pin.stun,
                    pin.duration, pin.hitsTaken);
            pins.put(living, pin);
        }
        double dy = living.getY() - pin.anchor.y;
        double y = dy > 0.02 ? pin.anchor.y : living.getY();
        double dx = living.getX() - pin.anchor.x, dz = living.getZ() - pin.anchor.z;
        if (dx * dx + dz * dz > 1e-6 || dy > 0.02) {
            living.setPos(pin.anchor.x, y, pin.anchor.z);
            if (living instanceof ServerPlayer sp && sp.connection != null)
                sp.connection.teleport(pin.anchor.x, y, pin.anchor.z, sp.getYRot(), sp.getXRot());
        }
    }

    public static void entityTick(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (entity instanceof LivingEntity living) enforcePinVelocity(living, level.getServer().overworld().getGameTime());
        if (!(entity instanceof Projectile bolt) || guards.isEmpty()) return;
        for (Guard g : guards.values()) {
            var p = g.owner;
            if (p.level() != level || bolt.getOwner() == p) continue;
            if (g.move.behavior().text("kind", "").equals("pillar_ring")) {
                Vec3 from = bolt.position();
                Vec3 to = from.add(bolt.getDeltaMovement());
                if (g.parts.stream().anyMatch(part -> part.getBoundingBox().clip(from, to).isPresent())) {
                    com.arcaneguilds.quest.Helpers.walled(p, bolt.getOwner());
                    if (bolt instanceof ThrownTrident) {
                        bolt.setDeltaMovement(bolt.getDeltaMovement().scale(-.15));
                        bolt.hasImpulse = true;
                    } else bolt.discard();
                    break;
                }
                continue;
            }
            Vec3 a = bolt.position().subtract(g.center), v = bolt.getDeltaMovement();
            double z = a.dot(g.normal), dz = v.dot(g.normal);
            if (z < 0 || dz >= 0 || z + dz > 0) continue;
            Vec3 contact = a.add(v.scale(-z / dz));
            if (!g.covers(contact.dot(new Vec3(-g.normal.z, 0, g.normal.x)), contact.y)) continue;
            if (g.move.behavior().flag("reflect", false)) {
                Entity shooter = bolt.getOwner();
                bolt.setOwner(p);
                Vec3 back = shooter instanceof LivingEntity living
                        ? body(living).subtract(bolt.position()).normalize().scale(Math.max(1.2, v.length()))
                        : v.scale(-1.1);
                bolt.setDeltaMovement(back);
                bolt.hasImpulse = true;
                fx(p, g.move, "strike", g.center.add(contact), g.center.add(contact).add(back.scale(4)), 8, 1);
                clash(g, g.center.add(contact), null);
                com.arcaneguilds.quest.Helpers.walled(p, shooter);
                break;
            }
            com.arcaneguilds.quest.Helpers.walled(p, bolt.getOwner());
            if (bolt instanceof ThrownTrident) {
                bolt.setDeltaMovement(v.scale(-0.15));
                bolt.hasImpulse = true;
            } else bolt.discard();
            clash(g, g.center.add(contact), null);
            break;
        }
    }

    public static void holdPinned(Entity entity) {
        if (entity instanceof LivingEntity living) holdPinPosition(living);
    }

    private record WeaponContact(LivingEntity target, net.minecraft.world.damagesource.DamageSource source) {}
    private static final ThreadLocal<WeaponContact> WEAPON_CONTACT = new ThreadLocal<>();

    static boolean weaponMeleeHit(ServerPlayer p, LivingEntity target, float raw) {
        if (!enemy(p, target) || stunned(p)) return false;
        var source = p.damageSources().playerAttack(p);
        var prior = WEAPON_CONTACT.get();
        WEAPON_CONTACT.set(new WeaponContact(target, source));
        try {
            return target.hurt(source, raw);
        } finally {
            if (prior == null) WEAPON_CONTACT.remove();
            else WEAPON_CONTACT.set(prior);
        }
    }

    public static float punch(LivingEntity entity, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (melee(source) && source.getDirectEntity() instanceof LivingEntity attacker && stunned(attacker)) return 0;
        // Step 4.8: a hit taken or dealt counts as combat for the Second Origin aura.
        if (entity instanceof ServerPlayer hurt) SecondOrigin.combat(hurt);
        if (source.getEntity() instanceof ServerPlayer striker) SecondOrigin.combat(striker);
        var weaponContact = WEAPON_CONTACT.get();
        boolean weapon = weaponContact != null && weaponContact.target() == entity && weaponContact.source() == source;
        boolean formOverride = weapon;
        boolean formBonus = false;
        MoveDef formMove = null;
        float fistBonus = 1f;
        if (source.getDirectEntity() instanceof ServerPlayer p
                && source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)) {
            if (weapon) amount = Power.weaponMeleeDamageFor(p, entity, amount);
            else if (WeaponArts.drawn(p) != null) return 0; // Real weapon hits are validated before reaching this hook.
            var f = forms.get(p);
            if (!weapon && f != null && now(p) < f.until && p.getMainHandItem().isEmpty() && enemy(p, entity)) {
                double meleeDmg = f.move.behavior().num("melee_damage", 0);
                if (meleeDmg > 0) {
                    amount = Power.formMeleeDamageFor(p, entity, (float) meleeDmg) * Math.min(1.5f, amount);
                    if (entity instanceof ServerPlayer) amount *= (float) com.arcaneguilds.magic.balance.FairFights
                            .formPunch(meleeDmg, 1 + Power.config().fistBonusVsPlayers());
                    formOverride = true;
                    formBonus = Power.isNonBossMonster(entity) && Power.config().monsterBonus() > 1.0;
                    formMove = f.move;
                } else fistBonus = f.move.behavior().flt("melee_bonus", 1f);  // Satan Soul punches like a stronger fist
            }
        }
        var scaled = Power.scaleIncoming(entity, source, amount, formOverride);
        amount = scaled.amount() * fistBonus;
        if (amount > 0 && source.getEntity() instanceof ServerPlayer attacker)
            amount *= Stigma.multiplier(attacker, entity);
        if (source.getDirectEntity() instanceof ServerPlayer p
                && source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)) {
            var aura = auras.get(p);
            if (aura != null && now(p) < aura.until) {
                double bonus = aura.move.behavior().num("melee_bonus", 1.0);
                if (bonus != 1.0) amount *= (float) bonus;
            }
        }
        if (entity instanceof ServerPlayer wearer) {
            float blow = amount;
            boolean lands = wearer.invulnerableTime <= 10;
            amount = guarded(wearer, source, amount);
            if (lands && amount < blow) com.arcaneguilds.quest.Helpers.shielded(wearer, source.getEntity(), blow - amount);
            var caster = casters.get(wearer.getUUID());
            if (amount > 0 && caster != null && caster.tollUntil > now(wearer)
                    && source.getEntity() instanceof LivingEntity attacker && attacker.getUUID().equals(caster.tollTarget)) {
                caster.tollTarget = null;
                wearer.heal(Math.min(3, amount * .5f));
            }
        }
        if (!forwardingLink && amount > 0) forwardSensoryLink(entity, source, amount);
        if (amount > 0f
                && PracticeArena.isDummy(entity)
                && entity.invulnerableTime <= 10
                && !entity.isInvulnerableTo(source)
                && source.getDirectEntity() instanceof ServerPlayer attacker) {
            PracticeArena.recordDummyHit(attacker, entity, amount);
        }
        if ((scaled.mageFistHit() || formOverride) && !weapon
                && amount > 0f
                && entity.invulnerableTime <= 10
                && !entity.isInvulnerableTo(source)
                && source.getDirectEntity() instanceof ServerPlayer attacker) {
            MoveDef fxMove = formMove != null ? formMove : slotDef(state(attacker), 1);
            if (fxMove != null) {
                hitFx(attacker, fxMove, body(entity), amount,
                        formOverride ? formBonus : scaled.fistMonsterBonus(), !formOverride);
            }
            com.arcaneguilds.magic.progress.PersonalBests.onHit(attacker, amount);
            var form = forms.get(attacker);
            if (form != null && attacker.getMainHandItem().isEmpty() && enemy(attacker, entity))
                TakeOver.strike(attacker, form.move, entity, amount);
        }
        return amount;
    }

    private static void forwardSensoryLink(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source, float amount) {
        forwardingLink = true;
        try {
            var sender = source.getEntity() instanceof ServerPlayer sp ? sp : null;
            // A shared hit can add or drop caster states and holds (a linked mage who never cast, a death), so the
            // hits are worked out first and land after the walk.
            record Echo(LivingEntity target, MoveDef move, float amount) {}
            var echoes = new ArrayList<Echo>();
            for (var st : casters.values()) {
                if (st.holds == null) continue;
                Hold sourceHold = null;
                for (Hold h : st.holds) if (h.linkShare && h.target == victim) {
                    sourceHold = h;
                    break;
                }
                if (sourceHold == null) continue;
                float shared = BehaviorMath.linkedDamage(amount, sourceHold.move.behavior().num("link_share_ratio", 0.5));
                if (shared <= 0) continue;
                for (Hold h : st.holds)
                    if (h.linkShare && h.target != victim) echoes.add(new Echo(h.target, sourceHold.move, shared));
            }
            for (Echo e : echoes) {
                if (!e.target.isAlive()) continue;
                e.target.hurt(victim.damageSources().magic(), e.amount);
                if (sender != null) fx(sender, e.move, "hit", body(e.target), body(e.target), 1, 0);
            }
        } finally {
            forwardingLink = false;
        }
    }

    public static final float MAIL_PROJECTILE = 0.6f, MAIL_MELEE_BONUS = 1.15f;
    public static final float LIZARD_MELEE = 0.5f, LIZARD_OTHER = 0.75f, LIZARD_THORNS = 2;
    public static final float SATAN_DAMAGE = 0.75f;

    private static boolean melee(net.minecraft.world.damagesource.DamageSource source) {
        return source.getDirectEntity() instanceof LivingEntity
                && (source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                        || source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK)
                        || source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK_NO_AGGRO));
    }

    public static boolean isSpellHit(DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC) || source.is(SLAYER_CONTACT);
    }

    private static boolean spell(DamageSource source) {
        return isSpellHit(source) || source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC);
    }

    /**
     * Evan (Dec 12): Lightning God's Armour zaps whoever hits its wearer in melee. A small flat hit (no Magic
     * Power, no monster bonus) so the armour stays a defence, not a weapon; once per hit the wearer takes.
     */
    private static void shockBack(ServerPlayer p, MoveDef aura, LivingEntity attacker, float shock) {
        if (shock <= 0 || attacker == p || !attacker.isAlive() || !enemy(p, attacker)) return;
        if (attacker.hurt(p.damageSources().indirectMagic(p, p), shock))
            fx(p, aura, "hit", body(attacker), body(attacker), 1, 1);
    }

    static LivingEntity firstAllyIn(ServerPlayer p, Vec3 from, Vec3 to, double width) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(width + 1),
                e -> e != p && e.isAlive() && !PracticeArena.isDummy(e)
                        && (e.isAlliedTo(p) || (e instanceof ServerPlayer other && sameSide(p, other)))
                        && (e.getBoundingBox().inflate(width).clip(from, to).isPresent()
                                || e.getBoundingBox().inflate(width).contains(from)))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
    }

    private static float guarded(ServerPlayer p, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (amount <= 0 || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        // Step T1.4: a Curse is no spell and no blow: magic guards don't stop it, only being out of its mark does
        if (source.is(com.arcaneguilds.world.tartaros.GateBosses.CURSE)) return amount;
        long time = now(p);
        boolean fresh = p.invulnerableTime <= 10;
        var aura = auras.get(p);
        if (aura != null && time < aura.until) {
            String technique = aura.move.behavior().text("technique", "");
            boolean ranged = source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE) || spell(source);
            if (fresh && melee(source) && technique.equals("parry") && source.getDirectEntity() instanceof LivingEntity attacker
                    && enemy(p, attacker)) applyEffects(attacker, "weakness:32:1");
            if (technique.equals("lesson")) {
                if (aura.rememberedDamage == null) {
                    aura.rememberedDamage = source.getMsgId();
                    return finishGuard(p, source, amount);
                }
                if (!aura.rememberedDamage.equals(source.getMsgId()) || aura.triggered)
                    return finishGuard(p, source, amount);
                if (fresh) aura.triggered = true;
            }
            if (fresh && ranged && technique.equals("eclipse_glass") && !aura.triggered) {
                aura.triggered = true;
                Part8Combat.allies(p, 5).stream().findFirst().ifPresent(ally -> applyEffects(ally, "absorption:50:0"));
            }
            if (technique.equals("occult") && ranged && !aura.triggered && fresh) {
                aura.triggered = true;
                return 0;
            }
            if (aura.plates > 0 && (ranged || !(technique.equals("catch_shot") || technique.equals("catch_spell")))) {
                if (fresh && technique.equals("catch_shot")) applyEffects(p, "speed:25:1");
                if (fresh && technique.equals("catch_spell") && source.getEntity() instanceof LivingEntity shooter
                        && enemy(p, shooter) && p.distanceTo(shooter) <= 5)
                    shooter.knockback(.5, p.getX() - shooter.getX(), p.getZ() - shooter.getZ());
                if (fresh) {
                    aura.plates--;
                    fx(p, aura.move, "clash", body(p), body(p).add(p.getLookAngle()), 1, 1);
                    if (aura.plates <= 0) {
                        auras.remove(p);
                        fx(p, aura.move, "end", p.position(), p.position(), 2, 1);
                    }
                }
                return 0f;
            }
            BehaviorDef ab = aura.move.behavior();
            float reduction = Math.clamp(ab.flt("damage_reduction", 0), 0, 1);
            if (reduction > 0) {
                amount *= 1 - reduction;
                if (fresh) fx(p, aura.move, "clash", body(p), body(p).add(p.getLookAngle()), 1, 1);
            }
            if (source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE) || spell(source)) {
                float cut = ab.flt(spell(source) ? "spell_cut" : "projectile_cut", 1.0f);
                if (cut < 1.0f) {
                    amount *= cut;
                    if (fresh) fx(p, aura.move, "clash", body(p), body(p).add(p.getLookAngle()), 1, 1);
                }
            } else if (melee(source) && fresh && source.getDirectEntity() instanceof LivingEntity attacker) {
                double kb = ab.num("knockback", 0.0);
                if (kb > 0) {
                    attacker.knockback(kb, p.getX() - attacker.getX(), p.getZ() - attacker.getZ());
                    attacker.hurtMarked = true;
                    fx(p, aura.move, "clash", body(attacker), body(p), 1, 1);
                }
                shockBack(p, aura.move, attacker, ab.flt("shock_melee", 0));
            }
        }
        var f = forms.get(p);
        if (f != null && time < f.until) {
            BehaviorDef fb = f.move.behavior();
            float meleeCut = fb.flt("melee_cut", 1.0f);
            float otherCut = fb.flt("other_cut", 1.0f);
            float thorns = fb.flt("thorns", 0f);
            if (melee(source)) {
                amount *= meleeCut;
                if (fresh && thorns > 0 && source.getDirectEntity() instanceof LivingEntity attacker && attacker != p) {
                    attacker.hurt(p.damageSources().thorns(p), thorns);
                    fx(p, f.move, "clash", body(p), body(attacker), 1, 1);
                } else if (fresh && meleeCut < 1.0f && source.getDirectEntity() instanceof LivingEntity attacker && attacker != p) {
                    fx(p, f.move, "clash", body(p), body(attacker), 1, 1);
                }
            } else {
                amount *= otherCut;
                if (fresh && otherCut < 1.0f && source.getDirectEntity() instanceof LivingEntity attacker && attacker != p)
                    fx(p, f.move, "clash", body(p), body(attacker), 1, 1);
            }
        }
        return finishGuard(p, source, amount);
    }

    private static float finishGuard(ServerPlayer p, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return amount * (1 + PowerUps.mods(p).damageTaken())
                * ItemUpgrades.taken(p, source.getEntity() instanceof ServerPlayer)
                * ArmourUpgrades.taken(p, source, amount);
    }

    static boolean standing(IceWallPart part) {
        for (var g : guards.values()) if (g.parts.contains(part)) return true;
        return false;
    }

    /** True while any form (Transformation magic, Requip armour, etc.) is active on the mage. */
    public static boolean hasForm(ServerPlayer p) {
        var f = forms.get(p);
        return f != null && now(p) < f.until;
    }

    public static boolean inForm(ServerPlayer p, String moveId) {
        var f = forms.get(p);
        return f != null && moveId != null && f.move.id().equals(moveId);
    }

    public static boolean hasFormFlag(ServerPlayer p, String flag) {
        var f = forms.get(p);
        return f != null && f.move.behavior().flag(flag, false);
    }

    public static boolean finisherSpent(ServerPlayer p) {
        var form = forms.get(p);
        return form != null && form.spent;
    }

    public static boolean inStruggle(ServerPlayer p) {
        return activeStruggle(p) != null;
    }

    private static void endGuard(ServerPlayer p, Guard g) {
        if (guards.get(p) == g) guards.remove(p);
        for (var part : g.parts) part.discard();
        fx(p, g.move, "end", g.center, g.center.add(g.normal), 2, 1);
    }

    /** Whether this move currently protects its caster with a guard or damage-cutting aura. */
    public static boolean protecting(ServerPlayer p, MoveDef move) {
        var guard = guards.get(p);
        if (guard != null && guard.move.id().equals(move.id())) return true;
        var aura = auras.get(p);
        var b = move.behavior();
        return aura != null && aura.move.id().equals(move.id()) && now(p) < aura.until
                && (aura.plates > 0 || b.num("damage_reduction", 0) > 0
                || b.num("melee_cut", 0) > 0 || b.num("spell_cut", 0) > 0 || b.num("projectile_cut", 0) > 0
                || b.num("other_cut", 0) > 0);
    }

    /** Remaining defensive plates from an active aura (such as Iron Hide), or 0. */
    public static int auraPlates(ServerPlayer p) {
        var aura = auras.get(p);
        return aura == null || now(p) >= aura.until ? 0 : Math.max(0, aura.plates);
    }

    private static void endForm(ServerPlayer p) {
        var f = forms.remove(p);
        if (f != null) {
            var hold = pending.get(p);
            if (hold != null && (hold.move.id().equals(f.move.id()) || !FormSlots.leavesForm(f.move, hold.move))) {
                pending.remove(p);
                fx(p, hold.move, "end", p.position(), p.position(), 2, 1);
            }
            fx(p, f.move, "end", p.position(), p.position(), 2, 1);
            state(p).formRole = null;
            setFormScale(p, 1.0);
            Power.syncAttributes(p);
            ModNetwork.sync(p); // Step 2.9: back to the normal loadout
        }
    }

    public static void clear(ServerPlayer p) {
        WeaponArts.clear(p);
        Part8Combat.clear(p);
        ChainTracker.clear(p.getUUID());
        Openings.clear(p.getUUID());
        pending.remove(p);
        buffered.remove(p.getUUID());
        roars.removeIf(roar -> roar.cast.p == p);
        setDrawnItem(p, "");
        itemSwapReady.remove(p.getUUID());
        dodgePassUntil.remove(p.getUUID());
        dodgePreferred.remove(p.getUUID());
        dodgeDirs.remove(p.getUUID());
        shots.remove(p);
        queued.remove(p);
        sweeps.remove(p);
        landings.remove(p);
        holds.remove(p);
        delayed.remove(p);
        rains.remove(p);
        pins.remove(p);
        breakFreeMashes.remove(p.getUUID());
        struggles.removeIf(st -> {
            if (st.a.owner == p || st.b.owner == p) {
                st.a.damage = 0;
                st.b.damage = 0;
                st.a.struggling = false;
                st.b.struggling = false;
                return true;
            }
            return false;
        });
        var oldAura = auras.remove(p);
        if (oldAura != null) fx(p, oldAura.move, "end", p.position(), p.position(), 2, 1);
        endForm(p);
        setFormScale(p, 1.0);
        TravelModes.clear(p);
        Exceeds.clear(p);
        ManaCharge.clear(p);
        rushes.remove(p.getUUID());
        var g = guards.get(p);
        if (g != null) endGuard(p, g);
        casters.remove(p.getUUID());
    }

    public static void reset() {
        casters.clear();
        pins.clear();
        holdFreeUntil.clear();
        struggles.clear();
        roars.clear();
        breakFreeReady.clear();
        drawnItems.clear();
        itemSwapReady.clear();
        dodgePassUntil.clear();
        pendingHits.clear();
        dodgePreferred.clear();
        dodgeDirs.clear();
        breakFreeMashes.clear();
        ChainTracker.reset();
        Openings.reset();
        ReactionTracker.reset();
        Exceeds.reset();
    }

    /** True while the mage is winding up a cast (quest foes read it to side-step, Part 5). */
    public static boolean windingUp(ServerPlayer p) {
        return pending.get(p) != null;
    }

    public static boolean idle(ServerPlayer p) {
        return !casters.containsKey(p.getUUID());
    }

    public static void track(ServerPlayer viewer, ServerPlayer p) {
        ModNetwork.sendRankTo(viewer, p);
        PowerUps.track(viewer, p);
        var f = forms.get(p);
        var g = guards.get(p);
        if (f != null)
            send(viewer, packet(p, f.move, "form", p.position(), p.position(),
                    (int) Math.min(FORM_TICKS, f.until - now(p)), 1));
        if (g != null)
            send(viewer, packet(p, g.move, "guard", g.center, g.center.add(g.normal),
                    (int) Math.min(FORM_TICKS, g.until - now(p)), g.radius));
        var aura = auras.get(p);
        if (aura != null)
            send(viewer, packet(p, aura.move, "aura", p.position(), p.position(),
                    (int) (aura.until - now(p)), 1));
        var exceed = Exceeds.activeExceed(p);
        if (exceed != null) {
            var tag = new CompoundTag();
            tag.putString("phase", "travel");
            tag.putInt("owner", p.getId());
            tag.putString("kind", exceed.lookId());
            ModNetwork.sendEffect(viewer, tag);
        }
    }

    private static void send(ServerPlayer p, ModNetwork.Effect fx) {
        if (LoadTestMeter.enabled()) LoadTestMeter.effect(p, fx.tag());
        if (p.connection != null && NetworkManager.canPlayerReceive(p, ModNetwork.Effect.TYPE))
            NetworkManager.sendToPlayer(p, fx);
    }

    private static CompoundTag packetTag(
            LivingEntity p, MoveDef m, String phase, Vec3 a, Vec3 b, int ticks, double size) {
        var t = new CompoundTag();
        t.putString("move", m.id());
        t.putString("phase", phase);
        t.putInt("owner", p.getId());
        t.putLong("stamp", p instanceof ServerPlayer player ? now(player) : p.level().getGameTime());
        t.putInt("ticks", ticks);
        t.putDouble("size", size);
        t.putDouble("reach", m.range());
        t.putDouble("x", a.x);
        t.putDouble("y", a.y);
        t.putDouble("z", a.z);
        t.putDouble("u", b.x);
        t.putDouble("v", b.y);
        t.putDouble("w", b.z);
        return t;
    }

    static Vec3 mirrorClip(LostTeacher demon, Vec3 from, Vec3 to) {
        Vec3 end = demon.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, demon)).getLocation();
        var wall = wallHit(demon, from, end);
        return wall == null ? end : wall.at;
    }

    static void mirrorFx(LostTeacher demon, MoveDef move, String phase, Vec3 a, Vec3 b, int ticks, double size) {
        var fx = new ModNetwork.Effect(packetTag(demon, move, phase, a, b, ticks, size));
        for (var viewer : ((ServerLevel) demon.level()).players())
            if (viewer.distanceToSqr(demon) <= 64 * 64) send(viewer, fx);
    }

    private static ModNetwork.Effect packet(
            ServerPlayer p, MoveDef m, String phase, Vec3 a, Vec3 b, int ticks, double size) {
        return new ModNetwork.Effect(packetTag(p, m, phase, a, b, ticks, size));
    }

    private static void recordClashWin(ServerPlayer winner, MoveDef move, Vec3 point, Vec3 dir) {
        if (winner == null || !winner.isAlive()) return;
        PlayerStore.INSTANCE.magic(winner).recordClashWin();
        com.arcaneguilds.magic.cosmetic.SpellStyles.did(winner, com.arcaneguilds.magic.cosmetic.SpellStyles.Feat.CLASHES);
        com.arcaneguilds.magic.progress.PersonalBests.onClashWin(winner);
        ModNetwork.sync(winner);
        if (move != null) send(winner, packet(winner, move, "clash_won", point, point.add(dir), 30, 1));
        com.arcaneguilds.magic.progress.Progression.awardClashWin(winner);
    }

    /** Whether the hit being shown finished its target; everyone near then sees the mage's finishing burst. */
    private static boolean finishing;
    private static java.util.function.BiConsumer<ServerPlayer, CompoundTag> hitSinkForTest;

    /** Tests see every hit effect before it is queued. */
    public static void setHitSinkForTest(java.util.function.BiConsumer<ServerPlayer, CompoundTag> sink) {
        hitSinkForTest = sink;
    }

    private static void hitFx(ServerPlayer p, MoveDef m, Vec3 at, float dmg, boolean bonus, boolean dmgOnly) {
        CompoundTag t = packetTag(p, m, "hit", at, at, 1, dmg >= 10f ? 1 : 0);
        t.putFloat("dmg", dmg);
        t.putBoolean("bonus", bonus);
        t.putBoolean("dmg_only", dmgOnly);
        if (finishing) t.putBoolean("finish", true);
        if (hitSinkForTest != null) hitSinkForTest.accept(p, t);
        var fx = new ModNetwork.Effect(t);
        if (dmgOnly) {
            send(p, fx);
            return;
        }
        // Step 3.14 follow-up (Evan, Dec 15): a spell that hits several targets in one tick used to send one packet
        // per target; queue them and send one "hits" packet per caster per tick (flushHits), keeping each cast
        // within the 3-message budget in look-update.md.
        pendingHits.computeIfAbsent(p, k -> new net.minecraft.nbt.ListTag()).add(t);
    }

    private static final Map<ServerPlayer, net.minecraft.nbt.ListTag> pendingHits = new java.util.LinkedHashMap<>();

    /** Sends the hit effects queued this tick: one packet per caster (a plain "hit" when there was only one). */
    static void flushHits() {
        if (pendingHits.isEmpty()) return;
        for (var e : pendingHits.entrySet()) {
            ServerPlayer p = e.getKey();
            var list = e.getValue();
            if (list.isEmpty() || p.isRemoved() && p.connection == null) continue;
            CompoundTag t;
            if (list.size() == 1) t = list.getCompound(0);
            else {
                t = new CompoundTag();
                t.putString("phase", "hits");
                t.put("hits", list);
            }
            var fx = new ModNetwork.Effect(t);
            for (var viewer : p.serverLevel().players())
                if (viewer.distanceToSqr(p) <= 64 * 64) send(viewer, fx);
        }
        pendingHits.clear();
    }

    /** Sends the world-space rank-up flash & stamp effect to nearby viewers. */
    public static void rankUpFx(ServerPlayer p, com.arcaneguilds.magic.progress.MageRank newRank) {
        if (p == null || newRank == null) return;
        MoveDef m = slotDef(PlayerStore.INSTANCE.magic(p), 1);
        if (m == null) m = MagicKits.def("arcaneguilds:purple_rain");
        if (m == null) return;
        CompoundTag t = packetTag(p, m, "rank_up", p.position(), p.position().add(0, 1, 0), 100, newRank.ordinal());
        t.putInt("rank_color", newRank.color);
        t.putString("rank_letter", newRank.letter);
        var fx = new ModNetwork.Effect(t);
        for (var viewer : p.serverLevel().players()) {
            if (viewer.distanceToSqr(p) <= 64 * 64) send(viewer, fx);
        }
    }

    private static void fx(ServerPlayer p, MoveDef m, String phase, Vec3 a, Vec3 b, int ticks, double size) {
        var fx = packet(p, m, phase, a, b, ticks, size);
        for (var viewer : p.serverLevel().players())
            if (viewer.distanceToSqr(p) <= 64 * 64) send(viewer, fx);
    }

    // Unison uses the ordinary terrain and magic-wall clips, targeting, and damage pipeline.
    static Vec3 raidAim(ServerPlayer mage, double range) {
        Vec3 eye = mage.getEyePosition(), end = clip(mage, eye, eye.add(mage.getLookAngle().scale(range)));
        var target = firstIn(mage, eye, end, .65);
        return target == null ? end : body(target);
    }

    static Vec3 raidClip(ServerPlayer mage, Vec3 from, Vec3 to) {
        return clip(mage, from, to);
    }

    static Vec3 raidFloor(ServerPlayer mage, Vec3 at) {
        return floorBelow(mage, at);
    }

    static List<LivingEntity> raidLane(ServerPlayer mage, Vec3 from, Vec3 to, double width) {
        return targets(mage, from, to, width);
    }

    static List<LivingEntity> raidArea(ServerPlayer mage, MoveDef move, Vec3 at, double radius,
                                      java.util.function.Predicate<LivingEntity> allowed) {
        return areaTargets(mage, move, at, radius, List.of(), allowed);
    }

    /** Step 4.8b: a Celestial companion's move, drawn with the move's own look from wherever the spirit stands. */
    static void companionFx(ServerPlayer mage, MoveDef move, Vec3 from, Vec3 to, int ticks, double size) {
        fx(mage, move, "strike", from, to, ticks, size);
    }

    /** A Celestial spirit's hit, dealt in its mage's name. */
    static boolean spiritHit(ServerPlayer mage, MoveDef move, LivingEntity target, float damage) {
        return hit(mage, move, target, target instanceof ServerPlayer
                ? damage * (float) com.arcaneguilds.magic.balance.FairFights.spiritDealt() : damage);
    }

    static boolean raidHit(ServerPlayer mage, MoveDef move, LivingEntity target, float damage) {
        return hit(mage, move, target, damage);
    }
}
