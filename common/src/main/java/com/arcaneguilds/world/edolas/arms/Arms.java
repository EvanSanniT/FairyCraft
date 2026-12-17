package com.arcaneguilds.world.edolas.arms;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.world.edolas.arms.ArmRules.Form;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * E3.3: what each Edolas arm does. Every power hits living mobs only (never players, pets, armour stands or
 * blocks: rule 10), costs lacrima charges, and draws through the shared VFX toolkit on the client
 * ({@code ArmsFx}, effect phase {@value #FX_PHASE}).
 */
public final class Arms {
    public static final String FX_PHASE = "edolas_arm", FORM = "form";
    static final net.minecraft.resources.ResourceLocation REACH_ID = ArcaneGuilds.id("greatsword_reach");

    private Arms() {}

    // ---- targets and charges ----

    /** Whether an arm's power may touch {@code e}: a living mob that isn't the user's own pet. */
    public static boolean target(Entity e, Player user) {
        if (!(e instanceof LivingEntity le) || !le.isAlive() || e == user || e instanceof Player || e instanceof ArmorStand
                || e.isInvulnerable() || e.isSpectator()) return false;
        return !(e instanceof OwnableEntity o && user.getUUID().equals(o.getOwnerUUID()));
    }

    /** Mobs within {@code range} in front of {@code p}, inside a cone of half-angle {@code degrees}. */
    public static List<LivingEntity> cone(ServerPlayer p, double range, double degrees) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        double cos = Math.cos(Math.toRadians(degrees));
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : p.level().getEntities(p, p.getBoundingBox().inflate(range))) {
            if (!target(e, p)) continue;
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            if (d > range + e.getBbWidth() / 2) continue;
            if (d < 1.2 || to.normalize().dot(look) >= cos) out.add((LivingEntity) e);
        }
        return out;
    }

    /** Mobs along a straight thrust of {@code range} blocks from the eyes, within {@code radius} of the line. */
    public static List<LivingEntity> line(ServerPlayer p, double range, double radius) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : p.level().getEntities(p, new AABB(eye, eye.add(look.scale(range))).inflate(radius + 1))) {
            if (!target(e, p)) continue;
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double along = to.dot(look);
            if (along < 0 || along > range) continue;
            if (to.subtract(look.scale(along)).length() <= radius + e.getBbWidth() / 2) out.add((LivingEntity) e);
        }
        return out;
    }

    /** Spends a use's charges, or tells the player it's out and returns false. */
    static boolean spend(ServerPlayer p, ItemStack stack, int cost) {
        if (p.isCreative() && !Charges.charged(stack)) return true;
        if (Charges.spend(stack, cost, p.server)) return true;
        p.displayClientMessage(Component.literal("Out of charge (" + Charges.label(stack)
                + "): refill it at a Charging Station.").withStyle(ChatFormatting.RED), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, .6f, 1.2f);
        return false;
    }

    private static void hurt(ServerPlayer p, LivingEntity e, float amount) {
        e.hurt(p.damageSources().playerAttack(p), amount);
    }

    // ---- the Ten-Form Spear's form ----

    public static Form form(ItemStack stack) {
        return Form.of(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(FORM));
    }

    static void setForm(ItemStack stack, Form form) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putString(FORM, form.name()));
    }

    static void cycleForm(Player p, ItemStack stack) {
        Form next = form(stack).next();
        setForm(stack, next);
        p.displayClientMessage(Component.literal("Ten-Form Spear: " + next.title()).withStyle(ChatFormatting.GOLD), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, .8f, 1.3f);
        if (p instanceof ServerPlayer sp) fx(sp, "spear_form_" + next.name().toLowerCase(java.util.Locale.ROOT), sp.position(), sp.getLookAngle(), 0);
    }

    // ---- powers ----

    /** A held use was released after a full charge. */
    static void release(ServerPlayer p, ItemStack stack, Kind kind) {
        Form form = form(stack);
        if (!spend(p, stack, ArmRules.cost(kind, form))) return;
        Vec3 look = p.getLookAngle();
        switch (kind) {
            case SEALED_FLAME_BLADE -> {
                // A sweep of real (not magic) flame, sealed in the blade: burns what it touches, never blocks.
                var hit = cone(p, 4.5, 55);
                for (var e : hit) {
                    hurt(p, e, 7);
                    e.igniteForSeconds(4);
                }
                p.level().playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, .8f);
                fx(p, "flame_sweep", p.getEyePosition(), look, hit.size());
            }
            case AIR_SHATTER_CANNON -> {
                var hit = cone(p, 9, 30);
                for (var e : hit) {
                    hurt(p, e, 3);
                    Vec3 push = e.position().subtract(p.position()).normalize();
                    e.knockback(2.4, -push.x, -push.z);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, .35, 0));
                    e.hurtMarked = true;
                }
                p.level().playSound(null, p.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.2f, .7f);
                p.push(-look.x * .35, 0, -look.z * .35); // recoil
                p.hurtMarked = true;
                fx(p, "air_blast", p.getEyePosition(), look, hit.size());
            }
            case TEN_FORM_SPEAR -> {
                var hit = line(p, 10, 0.9);
                for (var e : hit) {
                    switch (form) {
                        case FIRE -> {
                            hurt(p, e, 8);
                            e.igniteForSeconds(5);
                        }
                        case ICE -> {
                            hurt(p, e, 6);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), p);
                        }
                        case ANTI_MAGIC -> {
                            // Strips a mob's beneficial effects (its "magic"), then strikes.
                            new ArrayList<>(e.getActiveEffects()).stream()
                                    .filter(i -> i.getEffect().value().isBeneficial())
                                    .forEach(i -> e.removeEffect(i.getEffect()));
                            hurt(p, e, 6);
                        }
                        case ULTIMATE -> hurt(p, e, 14);
                    }
                }
                p.level().playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1f, .9f);
                fx(p, "spear_" + form.name().toLowerCase(java.util.Locale.ROOT), p.getEyePosition(), look, hit.size());
            }
            default -> {}
        }
    }

    /** Conductor's Baton: pulls mobs in (or pushes them away when sneaking) within 10 blocks. */
    static void conduct(ServerPlayer p, ItemStack stack, boolean pull) {
        if (!spend(p, stack, Kind.CONDUCTORS_BATON.cost())) return;
        int moved = 0;
        for (Entity e : p.level().getEntities(p, p.getBoundingBox().inflate(10))) {
            if (!target(e, p) || e.distanceTo(p) > 10) continue;
            Vec3 away = e.position().subtract(p.position());
            double d = Math.max(1, away.length());
            Vec3 dir = away.normalize().scale(pull ? -Math.min(1.6, d * .18) : 1.6);
            e.setDeltaMovement(dir.x, pull ? .25 : .45, dir.z);
            e.hurtMarked = true;
            moved++;
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1f, pull ? .7f : 1.4f);
        fx(p, pull ? "baton_pull" : "baton_push", p.position().add(0, 1, 0), p.getLookAngle(), moved);
    }

    // ---- melee arms ----

    private record Combo(int count, long last) {}

    private static final Map<UUID, Combo> combos = new HashMap<>();

    /** A melee hit with an arm (the vanilla hit already landed). */
    static void meleeHit(ServerPlayer p, ItemStack stack, Kind kind, LivingEntity target) {
        if (!target(target, p)) return;
        long now = p.serverLevel().getGameTime();
        switch (kind) {
            case SHIFTING_GREATSWORD -> {
                var prev = combos.get(p.getUUID());
                int combo = ArmRules.combo(prev == null ? 0 : prev.count, prev == null ? Long.MIN_VALUE / 2 : prev.last, now);
                // The blade only grows while it has charge; without, the combo starts over.
                if (combo > 1 && !spend(p, stack, kind.cost())) combo = 1;
                combos.put(p.getUUID(), new Combo(combo, now));
                setReach(p, ArmRules.reach(combo));
                if (combo > 1) fx(p, "greatsword_grow", target.getBoundingBox().getCenter(), p.getLookAngle(), combo);
            }
            case ROSE_SWORD -> {
                if (!spend(p, stack, kind.cost())) return;
                var holder = ArmsRegistry.softened();
                var had = target.getEffect(holder);
                int amp = ArmRules.nextStack(had == null ? -1 : had.getAmplifier());
                target.addEffect(new MobEffectInstance(holder, ArmRules.SOFTEN_TICKS, amp), p);
                fx(p, "rose_petals", target.getBoundingBox().getCenter(), p.getLookAngle(), amp + 1);
            }
            default -> {}
        }
    }

    /** Current Shifting Greatsword combo (0 when none). For tests and the bench. */
    public static int combo(ServerPlayer p) {
        var c = combos.get(p.getUUID());
        return c == null ? 0 : c.count;
    }

    static void setReach(ServerPlayer p, double extra) {
        var attr = p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (attr == null) return;
        attr.removeModifier(REACH_ID);
        if (extra > 0) attr.addTransientModifier(new AttributeModifier(REACH_ID, extra, AttributeModifier.Operation.ADD_VALUE));
    }

    /** Every few ticks: a combo that timed out, or a greatsword no longer in hand, drops the extra reach. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 5 != 0 || combos.isEmpty()) return;
        long now = server.overworld().getGameTime();
        combos.entrySet().removeIf(en -> {
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            boolean holding = p != null && p.getMainHandItem().getItem() instanceof EdolasArmItem a && a.kind == Kind.SHIFTING_GREATSWORD;
            boolean expired = p == null || !holding || p.serverLevel().getGameTime() - en.getValue().last > ArmRules.COMBO_WINDOW;
            if (expired && p != null) setReach(p, 0);
            return expired;
        });
    }

    public static void reset() {
        combos.clear();
    }

    // ---- effects ----

    /** Tells players within 64 blocks to draw an arm effect ({@code kind}) at {@code at} along {@code dir}. */
    static void fx(ServerPlayer p, String kind, Vec3 at, Vec3 dir, int hits) {
        fxAt(p.serverLevel(), p, kind, at, dir, hits);
    }

    /** The same, from any entity (E3.7: the captains borrow the arms' looks). */
    public static void fxAt(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.Entity by, String kind,
                            Vec3 at, Vec3 dir, int hits) {
        var t = new CompoundTag();
        t.putString("phase", FX_PHASE);
        t.putString("kind", kind);
        t.putInt("owner", by.getId());
        t.putInt("hits", hits);
        t.putDouble("x", at.x);
        t.putDouble("y", at.y);
        t.putDouble("z", at.z);
        t.putDouble("dx", dir.x);
        t.putDouble("dy", dir.y);
        t.putDouble("dz", dir.z);
        for (ServerPlayer viewer : level.players())
            if (viewer.distanceToSqr(at) < 64 * 64) ModNetwork.sendEffect(viewer, t.copy());
    }

    public static String name(Kind k) {
        return BuiltInRegistries.ITEM.get(ArcaneGuilds.id(k.id)).getDescription().getString();
    }
}
