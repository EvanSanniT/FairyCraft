package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.progress.MageRank;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Step 3.2: a Lost Magic teacher. One class for the three kinds (dragon, sky shrine keeper, Tartaros mirror
 * demon); the source id says which. Passive, invulnerable and rooted to its lair, except in a duel, where only
 * its student can hurt it and it can't die: at its last point of health the student has won. No blocks are ever
 * placed or broken. The body is drawn by the client fx pass ({@code TeacherFx}); the renderer is a no-op.
 */
public class LostTeacher extends PathfinderMob {
    private static final EntityDataAccessor<String> SOURCE =
            SynchedEntityData.defineId(LostTeacher.class, EntityDataSerializers.STRING);
    /** Its element and kind, for the client: a server's players don't have the list of sources, and saw every teacher as the Fire Dragon. */
    private static final EntityDataAccessor<String> LOOK =
            SynchedEntityData.defineId(LostTeacher.class, EntityDataSerializers.STRING);
    /** 0 asleep, 1 awake, 2 duelling. */
    private static final EntityDataAccessor<Byte> STATE =
            SynchedEntityData.defineId(LostTeacher.class, EntityDataSerializers.BYTE);
    /** Mirror Demon only: 0 masked, 1 mask cracked, 2 Ice Devil Slayer (Evan, Dec 12). Drawn by {@code TeacherFx}. */
    private static final EntityDataAccessor<Byte> MIRROR_PHASE =
            SynchedEntityData.defineId(LostTeacher.class, EntityDataSerializers.BYTE);
    public static final int DUEL_TICKS = 20 * 120;
    /** Duellists by player, so other attackers can't join a 1v1 (see {@link #arenaBlocks}). */
    private static final Map<UUID, LostTeacher> DUELS = new ConcurrentHashMap<>();
    /** Loaded teachers on the server, for rumours. */
    public static final Set<LostTeacher> LIVE = Collections.newSetFromMap(new WeakHashMap<>());

    private static final Set<LostTeacher> CLIENT = Collections.newSetFromMap(new WeakHashMap<>());

    /** True while the client has a teacher in view: the effects pass, which draws them, has work even when no spell is about. */
    public static boolean anyOnClient() {
        CLIENT.removeIf(LostTeacher::isRemoved);
        return !CLIENT.isEmpty();
    }

    private UUID duelist;
    private int duelTicks;
    private MirrorDuel mirror;
    private MirrorDuel elementalLesson;
    private ServerBossEvent duelBar;
    boolean leaving;

    /** Which big attacks it has in a serious duel. */
    private String style() {
        return switch (element()) {
            case "iron" -> "iron_dragon";
            case "white" -> "white_dragon";
            case "shadow" -> "shadow_dragon";
            case "sky" -> "wind_mail";
            case "lightning" -> "holy";
            case "poison" -> "shades";
            default -> kind().equals("shrine") ? "black_flame" : "crash";
        };
    }

    public LostTeacher(EntityType<? extends LostTeacher> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SOURCE, "");
        b.define(LOOK, "fire|dragon");
        b.define(STATE, (byte) 0);
        b.define(MIRROR_PHASE, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    /** Rank of the snapshot during an active Mirror Demon duel. */
    public MageRank mirrorRank() {
        return mirror == null ? null : mirror.rank();
    }

    /** 0 masked, 1 mask cracked, 2 Ice Devil Slayer. */
    public int mirrorPhase() { return entityData.get(MIRROR_PHASE); }
    /** Server, and the look bench. */
    public void setMirrorPhase(int phase) { entityData.set(MIRROR_PHASE, (byte) phase); }

    /** The school the Mirror Demon fights with right now (the student's, then Ice Devil Slayer), or null. */
    public School mirrorSchool() {
        return mirror == null ? null : mirror.school();
    }

    /** A duelling student tapped a movement form: their Mirror Demon answers with the same tap. */
    static void echoTap(ServerPlayer p, TravelModes.Mode mode) {
        var t = DUELS.get(p.getUUID());
        if (t != null && t.mirror != null && !t.isRemoved()) t.mirror.echoTap(mode, p.server.overworld().getGameTime());
    }

    public String sourceId() { return entityData.get(SOURCE); }
    public void setSource(String id) {
        entityData.set(SOURCE, id);
        var s = LostSources.get(id);
        if (s != null) entityData.set(LOOK, s.element() + "|" + s.kind());
    }
    public int state() { return entityData.get(STATE); }
    public boolean asleep() { return state() == 0; }
    public boolean duelling() { return state() == 2; }

    /** Look bench only: a client-side stand-in shown asleep (0), awake (1) or duelling (2). */
    public void benchState(int state) { entityData.set(STATE, (byte) state); }

    public String element() {
        String look = entityData.get(LOOK);
        return look.substring(0, look.indexOf('|'));
    }

    public String kind() {
        String look = entityData.get(LOOK);
        return look.substring(look.indexOf('|') + 1);
    }

    @Override
    public Component getDisplayName() {
        return hasCustomName() ? super.getDisplayName()
                : Component.translatable("entity.arcaneguilds.teacher." + sourceId().substring(sourceId().indexOf(':') + 1));
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean isPushable() { return duelling(); }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp && !duelling()) {
            entityData.set(STATE, (byte) 1);
            LostSources.talk(sp, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            CLIENT.add(this);
            return;
        }
        LIVE.add(this);
        if (asleep() && tickCount % 20 == 0 && level().getNearestPlayer(this, 10) != null) {
            entityData.set(STATE, (byte) 1);
            level().playSound(null, getX(), getY(), getZ(), wakeSound(), SoundSource.HOSTILE, 1.2f, 0.7f);
        }
        if (!duelling()) {
            if (getTarget() != null) setTarget(null);
            return;
        }
        var p = duelist == null ? null : ((ServerLevel) level()).getServer().getPlayerList().getPlayer(duelist);
        if (!isAlive() || p == null || !p.isAlive() || p.level() != level()
                || (duelBar != null && !duelBar.getPlayers().contains(p))
                || p.distanceToSqr(this) > 40 * 40 || ++duelTicks > DUEL_TICKS) {
            endDuel(p, false);
            return;
        }
        if (getTarget() != p) setTarget(p);
        if (mirror != null) mirror.tick(this, p);
        if (elementalLesson != null) {
            if (PowerUps.canLearnFrom(p, elementalLesson.school())) elementalLesson.tick(this, p);
            else elementalLesson = null;
        }
        updateDuelBar();
    }

    private net.minecraft.sounds.SoundEvent wakeSound() {
        return switch (kind()) {
            case "shrine" -> SoundEvents.BEACON_ACTIVATE;
            case "mirror" -> SoundEvents.WARDEN_EMERGE;
            default -> SoundEvents.ENDER_DRAGON_GROWL;
        };
    }

    /**
     * Starts the 1v1. {@code power} scales the teacher against the student: 0.5 = an easy fight (the dragon
     * wants to lose), the mirror uses a rank-adjusted snapshot. Teachers are
     * in {@code arcaneguilds:bosses}, so spells deal player-level damage, not the x10 monster bonus.
     */
    public boolean startDuel(ServerPlayer p, double power) {
        if (duelling() || DUELS.containsKey(p.getUUID())) return false;
        duelist = p.getUUID();
        duelTicks = 0;
        double hp = Math.max(40, p.getMaxHealth() * 2 * power);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        setHealth((float) hp);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Math.max(2, p.getMaxHealth() * 0.06 * power));
        if (kind().equals("mirror")) mirror = new MirrorDuel(this, p);
        else {
            var source = LostSources.get(sourceId());
            if (source != null && PowerUps.canLearnFrom(p, source.school()))
                elementalLesson = new MirrorDuel(this, p, source.school());
        }
        // The first duel is a lesson. From the second on the teacher uses the big attacks of a boss too.
        if (mirror == null && elementalLesson == null && power > .55) com.arcaneguilds.quest.QuestFoeAi.duel(this, style());
        setInvulnerable(false);
        entityData.set(STATE, (byte) 2);
        DUELS.put(p.getUUID(), this);
        duelBar = new com.arcaneguilds.quest.OverheadBar(this, getDisplayName(), duelColor(), BossEvent.BossBarOverlay.NOTCHED_10);
        updateDuelBar();
        duelBar.addPlayer(p);
        setTarget(p);
        level().playSound(null, getX(), getY(), getZ(), wakeSound(), SoundSource.HOSTILE, 1.5f, 1f);
        return true;
    }

    public ServerBossEvent duelBar() { return duelBar; }

    private BossEvent.BossBarColor duelColor() {
        if (mirror != null) {
            return switch (mirrorPhase()) {
                case 2 -> BossEvent.BossBarColor.BLUE;
                case 1 -> BossEvent.BossBarColor.RED;
                default -> BossEvent.BossBarColor.PURPLE;
            };
        }
        return switch (element()) {
            case "fire" -> BossEvent.BossBarColor.RED;
            case "sky", "poison", "wind" -> BossEvent.BossBarColor.GREEN;
            case "white", "light", "iron" -> BossEvent.BossBarColor.WHITE;
            case "lightning" -> BossEvent.BossBarColor.YELLOW;
            case "ice" -> BossEvent.BossBarColor.BLUE;
            default -> BossEvent.BossBarColor.PURPLE;
        };
    }

    private void updateDuelBar() {
        if (duelBar == null) return;
        duelBar.setName(mirrorPhase() == 2
                ? Component.translatable("entity.arcaneguilds.teacher.ice_devil_mirror.round_two") : getDisplayName());
        duelBar.setColor(duelColor());
        duelBar.setProgress(getHealth() / getMaxHealth());
    }

    private void clearDuelBar() {
        if (duelBar != null) duelBar.removeAllPlayers();
        duelBar = null;
    }

    void endDuel(ServerPlayer p, boolean won) {
        clearDuelBar();
        if (duelist != null) DUELS.remove(duelist);
        duelist = null;
        if (mirror != null) mirror.end(this);
        mirror = null;
        elementalLesson = null;
        com.arcaneguilds.quest.QuestFoeAi.endDuel(this);
        setMirrorPhase(0);
        setTarget(null);
        setInvulnerable(true);
        setHealth(getMaxHealth());
        entityData.set(STATE, (byte) 1);
        if (p == null) return;
        if (won) LostSources.duelWon(p, this);
        else LostSources.duelLost(p, this);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!duelling() || duelist == null || source.getEntity() == null || !duelist.equals(source.getEntity().getUUID()))
            return false;
        if (mirror != null && source.getEntity() instanceof ServerPlayer student) {
            amount = mirror.reduceDamage(amount, student.server.overworld().getGameTime());
        }
        if (amount >= getHealth()) {
            // Evan (Dec 12): beat your father once and he turns Ice Devil Slayer; you have to beat that too.
            if (mirror != null && !mirror.devil() && source.getEntity() instanceof ServerPlayer student) {
                mirror.becomeDevil(this, student);
                setHealth((float) (getMaxHealth() * MirrorDuel.DEVIL_HEALTH));
                duelTicks = 0;
                updateDuelBar();
                return true;
            }
            setHealth(1);
            endDuel((ServerPlayer) source.getEntity(), true);
            return true;
        }
        return super.hurt(source, amount);
    }

    /** True when a hit must be ignored: one side of a teacher duel hit by anyone outside that 1v1. */
    public static boolean arenaBlocks(net.minecraft.world.entity.LivingEntity victim, DamageSource source) {
        var t = DUELS.get(victim.getUUID());
        if (t == null || t.isRemoved()) return false;
        var by = source.getEntity();
        return by != null && by != t && by != victim && victim.distanceToSqr(t) < 24 * 24;
    }

    public void trainFx(ServerPlayer p) {
        level().playSound(null, getX(), getY(), getZ(), wakeSound(), SoundSource.HOSTILE, 0.6f, 1.4f);
        var tag = new CompoundTag();
        tag.putString("phase", "slayer_meal");
        tag.putInt("owner", p.getId());
        tag.putString("element", element());
        ModNetwork.sendEffect(p, tag);
    }

    /** Teaching done: take off as a streak everyone within 256 blocks sees, then vanish into the "away" state. */
    public void flyOff() {
        leaving = true;
        var tag = new CompoundTag();
        tag.putString("phase", "teacher_leave");
        tag.putDouble("x", getX());
        tag.putDouble("y", getY() + getBbHeight() / 2);
        tag.putDouble("z", getZ());
        tag.putString("element", element());
        tag.putString("kind", kind());
        for (var viewer : ((ServerLevel) level()).players())
            if (viewer.distanceToSqr(this) <= 256 * 256) ModNetwork.sendEffect(viewer, tag);
        level().playSound(null, getX(), getY(), getZ(),
                kind().equals("dragon") ? SoundEvents.ENDER_DRAGON_FLAP : SoundEvents.BEACON_DEACTIVATE,
                SoundSource.HOSTILE, 3f, 0.8f);
        clearDuelBar();
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            clearDuelBar();
            LIVE.remove(this);
            if (duelist != null) DUELS.remove(duelist);
            if (!leaving && (reason == RemovalReason.KILLED || reason == RemovalReason.DISCARDED))
                TeacherSpawns.forget(((ServerLevel) level()).getServer(), sourceId(), getUUID());
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("lost_source", sourceId());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSource(tag.getString("lost_source"));
        setInvulnerable(true);
    }
}
