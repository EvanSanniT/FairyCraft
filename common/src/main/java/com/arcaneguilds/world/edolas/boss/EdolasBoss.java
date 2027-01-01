package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.world.edolas.arms.Arms;
import com.arcaneguilds.world.edolas.arms.ArmsRegistry;
import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * E3.7: a Royal Army captain. One class for all four; {@link BossRules.Boss} (from the entity type) picks the
 * look, the numbers and the mechanic:
 * <ul>
 *   <li><b>Rose Captain:</b> sends out softening waves ({@link BossMark} rings) that Soften, slow and weaken.</li>
 *   <li><b>The Conductor:</b> launches runaway minecarts at players and takes over idle carts and boats nearby.</li>
 *   <li><b>Chief of Staff:</b> countermands every boon (beneficial effects, X-Balls included) in range, and calls
 *   in two Royal soldiers at each new phase.</li>
 *   <li><b>Panther Captain:</b> his sword's reach grows each phase, and he cuts blade walls ({@link BossMark}
 *   slices) across the arena.</li>
 * </ul>
 * None of it touches a block. A bar above it shows its health; everyone who dealt {@link BossRules#SHARE} of it is
 * rewarded through {@link Bosses#defeated}.
 */
public class EdolasBoss extends RoyalSoldier {
    public static final String CART_TAG = "arcaneguilds.runaway_cart";

    private final ServerBossEvent bar;
    private @Nullable BlockPos anchor;
    private final Map<UUID, Float> dealt = new HashMap<>();
    private int timer, phase, lonely;
    private final List<Cart> carts = new ArrayList<>();

    private static final class Cart {
        final UUID id;
        final boolean ours;
        int age;

        Cart(UUID id, boolean ours) {
            this.id = id;
            this.ours = ours;
        }
    }

    public EdolasBoss(EntityType<? extends EdolasBoss> type, Level level) {
        super(type, level);
        Boss b = boss();
        bar = new com.arcaneguilds.quest.OverheadBar(this, Component.literal(b.title), switch (b) {
            case ROSE_CAPTAIN -> BossEvent.BossBarColor.PINK;
            case CONDUCTOR -> BossEvent.BossBarColor.GREEN;
            case CHIEF_OF_STAFF -> BossEvent.BossBarColor.YELLOW;
            case PANTHER_CAPTAIN -> BossEvent.BossBarColor.PURPLE;
            case FAIRY_HUNTER -> BossEvent.BossBarColor.RED;
        }, BossEvent.BossBarOverlay.NOTCHED_6);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(b.drop != null ? ArmsRegistry.item(b.drop).get() : Items.GOLDEN_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setCustomName(Component.literal(b.title));
        xpReward = 120;
    }

    public static AttributeSupplier.Builder attributes(Boss b) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, b.health)
                .add(Attributes.ATTACK_DAMAGE, b.attack)
                .add(Attributes.ARMOR, b.armour)
                .add(Attributes.ARMOR_TOUGHNESS, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    public Boss boss() {
        Boss b = BossRegistry.bossOf(getType());
        return b == null ? Boss.ROSE_CAPTAIN : b;
    }

    @Override
    public Rank rank() {
        return switch (boss()) {
            case ROSE_CAPTAIN -> Rank.ROSE_CAPTAIN;
            case CONDUCTOR -> Rank.CONDUCTOR;
            case CHIEF_OF_STAFF -> Rank.CHIEF_OF_STAFF;
            case PANTHER_CAPTAIN -> Rank.PANTHER_CAPTAIN;
            case FAIRY_HUNTER -> Rank.LEGION_HUNTER;
        };
    }

    @Override
    protected boolean onDuty() {
        return false;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // The captains fight anyone in their arena; the Fairy Hunter (E4.1) only the Wanted and whoever strikes it.
        if (BossRegistry.bossOf(getType()) != Boss.FAIRY_HUNTER)
            targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                    e -> !(e instanceof ServerPlayer p) || !com.arcaneguilds.world.edolas.parkour.Parkour.running(p)));
    }

    /** Sets where it guards and its health for {@code players} challengers, then heals it full. */
    public void wake(BlockPos anchor, int players) {
        this.anchor = anchor.immutable();
        var max = getAttribute(Attributes.MAX_HEALTH);
        if (max != null) max.setBaseValue(BossRules.health(boss(), players));
        setHealth(getMaxHealth());
    }

    public ServerBossEvent bar() {
        return bar;
    }

    public @Nullable BlockPos anchor() {
        return anchor;
    }

    public int phase() {
        return phase;
    }

    /** Damage dealt by each player so far. */
    public Map<UUID, Float> dealt() {
        return Map.copyOf(dealt);
    }

    // ---- the fight ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel level)) return;
        bar.setProgress(getHealth() / Math.max(1, getMaxHealth()));
        int now = BossRules.phase(getHealth(), getMaxHealth());
        if (now > phase) {
            phase = now;
            enterPhase(level, now);
        }
        leash();
        boolean watched = level.getNearestPlayer(getX(), getY(), getZ(), watchRange(),
                e -> e instanceof ServerPlayer p && !p.isSpectator()) != null;
        lonely = watched ? 0 : lonely + 1;
        if (lonely > BossRules.GIVE_UP_TICKS) {
            Bosses.gaveUp(this);
            discard();
            return;
        }
        tickCarts(level);
        if (getTarget() == null || !getTarget().isAlive()) {
            timer = Math.max(0, timer - 1);
            return;
        }
        if (++timer >= BossRules.period(boss(), phase)) {
            timer = 0;
            mechanic(level);
        }
    }

    /** How near a player must be for the boss to keep fighting rather than give up. */
    protected double watchRange() {
        return BossRules.LEASH + 16;
    }

    protected void leash() {
        if (anchor == null || tickCount % 10 != 0) return;
        double d2 = distanceToSqr(Vec3.atBottomCenterOf(anchor));
        if (d2 > 4.0 * BossRules.LEASH * BossRules.LEASH) {
            teleportTo(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5);
            getNavigation().stop();
        } else if (d2 > (double) BossRules.LEASH * BossRules.LEASH) {
            setTarget(null);
            getNavigation().moveTo(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5, 1.2);
        }
    }

    /** Runs the captain's mechanic once (public for tests and staff). */
    public void mechanic(ServerLevel level) {
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        switch (boss()) {
            case ROSE_CAPTAIN -> {
                BossMark.wave(level, this);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2f, 0.7f);
            }
            case CONDUCTOR -> launchCarts(level);
            case CHIEF_OF_STAFF -> countermand(level);
            case PANTHER_CAPTAIN -> slice(level);
            case FAIRY_HUNTER -> {}  // FairyHunterBoss runs its own
        }
    }

    protected void enterPhase(ServerLevel level, int now) {
        timer = BossRules.period(boss(), now);  // a new phase opens with its mechanic
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(this) < 48 * 48)
                p.displayClientMessage(Component.literal(switch (boss()) {
                    case ROSE_CAPTAIN -> "The Thorn Captain's petals quicken.";
                    case CONDUCTOR -> "The Conductor picks up the tempo.";
                    case CHIEF_OF_STAFF -> "The Lord Steward calls for reinforcements!";
                    case PANTHER_CAPTAIN -> "The Ironclaw Captain's blade grows longer.";
                    case FAIRY_HUNTER -> now == 1 ? "The Crimson Huntress's spear turns grey. Your X-Balls go quiet near it."
                            : "The Crimson Huntress's spear blazes gold: its ultimate form!";
                }).withStyle(ChatFormatting.GOLD), true);
        switch (boss()) {
            case CHIEF_OF_STAFF -> {
                for (int i = 0; i < BossRules.REINFORCEMENTS; i++) {
                    var s = WantedRegistry.ROYAL_SOLDIER.get().create(level);
                    if (s == null) continue;
                    double a = Math.PI * i + random.nextDouble();
                    s.moveTo(getX() + Math.cos(a) * 3, getY(), getZ() + Math.sin(a) * 3, getYRot(), 0);
                    s.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null);
                    s.escort(this);
                    level.addFreshEntity(s);
                }
            }
            case PANTHER_CAPTAIN -> Arms.fxAt(level, this, "greatsword_grow", position().add(0, 1.4, 0), getLookAngle(), now * 3);
            default -> {}
        }
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        if (boss() != Boss.PANTHER_CAPTAIN) return super.isWithinMeleeAttackRange(target);
        double r = BossRules.reach(phase) + target.getBbWidth() / 2;
        return distanceToSqr(target) <= r * r;
    }

    // ---- The Conductor ----

    private void launchCarts(ServerLevel level) {
        int n = BossRules.carts(phase);
        for (int i = 0; i < n; i++) {
            var cart = EntityType.MINECART.create(level);
            if (cart == null) continue;
            double a = 2 * Math.PI * i / n + random.nextDouble() * 0.4;
            cart.moveTo(getX() + Math.cos(a) * 2.5, getY() + 0.2, getZ() + Math.sin(a) * 2.5, 0, 0);
            cart.setInvulnerable(true);  // a hazard to dodge, not a free minecart
            cart.addTag(CART_TAG);
            level.addFreshEntity(cart);
            carts.add(new Cart(cart.getUUID(), true));
        }
        // Idle carts and boats nearby join in (they stay where they end up; nothing is lost).
        var box = getBoundingBox().inflate(BossRules.CART_GRAB);
        int grabbed = 0;
        for (Entity e : level.getEntities(this, box, e -> (e instanceof AbstractMinecart || e instanceof Boat)
                && !e.isVehicle() && !e.getTags().contains(CART_TAG))) {
            if (grabbed++ >= n || carts.stream().anyMatch(c -> c.id.equals(e.getUUID()))) continue;
            carts.add(new Cart(e.getUUID(), false));
        }
        Arms.fxAt(level, this, "baton_push", position().add(0, 1, 0), getLookAngle(), n);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 2f, 0.6f);
    }

    private void tickCarts(ServerLevel level) {
        for (var it = carts.iterator(); it.hasNext(); ) {
            var c = it.next();
            Entity e = level.getEntity(c.id);
            if (e == null || e.isRemoved() || e.isVehicle()) {
                it.remove();
                continue;
            }
            if (++c.age > BossRules.CART_LIFE) {
                if (c.ours) e.discard();
                it.remove();
                continue;
            }
            ServerPlayer quarry = null;
            double best = 32 * 32;
            for (ServerPlayer p : level.players()) {
                if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
                double d = p.distanceToSqr(e);
                if (d < best) {
                    best = d;
                    quarry = p;
                }
            }
            if (quarry == null) continue;
            Vec3 to = quarry.position().subtract(e.position()).multiply(1, 0, 1);
            if (to.lengthSqr() > 1e-4) {
                Vec3 want = to.normalize().scale(BossRules.CART_SPEED);
                Vec3 v = e.getDeltaMovement();
                Vec3 h = new Vec3(v.x, 0, v.z).lerp(want, BossRules.CART_TURN);
                e.setDeltaMovement(h.x, v.y, h.z);
                e.hurtMarked = true;
            }
            AABB hit = e.getBoundingBox().inflate(0.2);
            for (ServerPlayer p : level.players()) {
                if (p.isCreative() || p.isSpectator() || !p.getBoundingBox().intersects(hit)) continue;
                if (p.hurt(damageSources().mobAttack(this), BossRules.CART_DAMAGE)) {
                    Vec3 push = e.getDeltaMovement().multiply(1, 0, 1);
                    if (push.lengthSqr() > 1e-4) p.knockback(1.0, -push.x, -push.z);
                }
                if (c.ours) e.discard();
                it.remove();
                break;
            }
        }
    }

    private void dropCarts() {
        if (!(level() instanceof ServerLevel level)) return;
        for (var c : carts) {
            Entity e = level.getEntity(c.id);
            if (e != null && c.ours) e.discard();
        }
        carts.clear();
    }

    // ---- Chief of Staff ----

    private void countermand(ServerLevel level) {
        double r2 = BossRules.COUNTERMAND_RADIUS * BossRules.COUNTERMAND_RADIUS;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative() || p.distanceToSqr(this) > r2
                    || com.arcaneguilds.world.edolas.parkour.Parkour.running(p)) continue;
            var boons = p.getActiveEffects().stream()
                    .filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL)
                    .map(e -> e.getEffect()).toList();
            boons.forEach(p::removeEffect);
            if (!boons.isEmpty())
                p.displayClientMessage(Component.literal("The Lord Steward countermands your boons ("
                        + boons.size() + " lifted).").withStyle(ChatFormatting.YELLOW), true);
        }
        Arms.fxAt(level, this, "countermand", position().add(0, 1, 0), getLookAngle(), (int) BossRules.COUNTERMAND_RADIUS);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2f, 0.7f);
    }

    // ---- Panther Captain ----

    private void slice(ServerLevel level) {
        float base = getYRot();
        if (getTarget() != null) {
            Vec3 to = getTarget().position().subtract(position());
            base = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        }
        int n = BossRules.slices(phase);
        for (int i = 0; i < n; i++)
            BossMark.slice(level, this, (float) (base + (i - (n - 1) / 2.0) * BossRules.SLICE_SPREAD));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2f, 0.6f);
    }

    // ---- damage and death ----

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        float lost = before - getHealth();
        if (lost > 0 && source.getEntity() instanceof ServerPlayer p) dealt.merge(p.getUUID(), lost, Float::sum);
    }

    @Override
    public void die(DamageSource source) {
        boolean already = dead;
        super.die(source);
        if (!already && level() instanceof ServerLevel) Bosses.defeated(this);
        bar.removeAllPlayers();
        dropCarts();
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        dropCarts();
        super.remove(reason);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (anchor != null) tag.put("anchor", NbtUtils.writeBlockPos(anchor));
        tag.putInt("phase", phase);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        anchor = NbtUtils.readBlockPos(tag, "anchor").orElse(null);
        phase = tag.getInt("phase");
        if (hasCustomName()) bar.setName(getCustomName());
    }
}
