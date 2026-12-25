package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Evan (Dec 24): each Take Over fights the way its creature would. Two things set one soul apart from the next:
 *
 * <ul>
 * <li>what its body can do while the full form is held (behavior keys {@code swift}, {@code leap}, {@code steady},
 * {@code swims}, {@code night}, {@code fireproof}), and</li>
 * <li>what its bare-handed blows leave behind ({@code strike}), at most once every three seconds on the same foe.</li>
 * </ul>
 *
 * Both are small on purpose. The souls keep the same damage and guard budget, so none of them is the only right pick.
 */
public final class TakeOver {
    private TakeOver() {}

    private static final ResourceLocation ID = ArcaneGuilds.id("take_over");
    static final int STRIKE_EVERY = 60;
    private static final Map<LivingEntity, Map<LivingEntity, Long>> struck = new WeakHashMap<>();

    /** Gives the body what the held form can do, or takes it away ({@code form} null). */
    static void syncAttributes(ServerPlayer p, MoveDef form) {
        BehaviorDef b = form == null ? null : form.behavior();
        double leap = num(b, "leap");
        set(p, Attributes.MOVEMENT_SPEED, num(b, "swift"), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(p, Attributes.JUMP_STRENGTH, leap, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.SAFE_FALL_DISTANCE, leap * 40, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.KNOCKBACK_RESISTANCE, num(b, "steady"), AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.WATER_MOVEMENT_EFFICIENCY, flag(b, "swims") ? 1 : 0, AttributeModifier.Operation.ADD_VALUE);
        if (!flag(b, "night") && !Nature.lights(p)) endSight(p);
    }

    private static double num(BehaviorDef b, String key) { return b == null ? 0 : b.num(key, 0); }

    private static boolean flag(BehaviorDef b, String key) { return b != null && b.flag(key, false); }

    private static void set(ServerPlayer p, Holder<Attribute> attribute, double amount, AttributeModifier.Operation how) {
        var a = p.getAttribute(attribute);
        if (a == null) return;
        if (Math.abs(amount) < 1e-6) a.removeModifier(ID);
        else a.addOrUpdateTransientModifier(new AttributeModifier(ID, amount, how));
    }

    /** A hidden, unlimited Night Vision is always ours: potions and beacons run out. */
    static void endSight(ServerPlayer p) {
        var sight = p.getEffect(MobEffects.NIGHT_VISION);
        if (sight != null && sight.isInfiniteDuration() && !sight.isVisible()) p.removeEffect(MobEffects.NIGHT_VISION);
    }

    /** Every tick of a held form. */
    static void tick(ServerPlayer p, MoveDef form) {
        BehaviorDef b = form.behavior();
        if (flag(b, "swims") && p.getAirSupply() < p.getMaxAirSupply()) p.setAirSupply(p.getMaxAirSupply());
        if (flag(b, "fireproof") && p.getRemainingFireTicks() > 0) p.clearFire();
        if (flag(b, "night") && !p.hasEffect(MobEffects.NIGHT_VISION))
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, true, false));
    }

    /** What a bare-handed blow in this form leaves on the foe. */
    static void strike(ServerPlayer p, MoveDef form, LivingEntity foe, float amount) {
        String kind = form.behavior().text("strike", "");
        if (kind.isEmpty() || amount <= 0 || !foe.isAlive()) return;
        long now = p.serverLevel().getGameTime();
        var last = struck.computeIfAbsent(p, k -> new WeakHashMap<>());
        if (now - last.getOrDefault(foe, -1000L) < STRIKE_EVERY) return;
        last.put(foe, now);
        switch (kind) {
            case "burn" -> foe.igniteForTicks(50);
            case "chill" -> SlowBreak.slow(foe, 30, 0, p);
            case "shock" -> SlowBreak.slow(foe, 14, 2, p);
            case "venom" -> effect(p, foe, MobEffects.POISON, 45, 0);
            case "bleed" -> effect(p, foe, MobEffects.WITHER, 45, 0);
            case "leech" -> p.heal(Math.min(4, amount * .12f));
            case "daunt" -> effect(p, foe, MobEffects.WEAKNESS, 50, 0);
            case "mark" -> effect(p, foe, MobEffects.GLOWING, 100, 0);
            case "crush" -> foe.knockback(.7, p.getX() - foe.getX(), p.getZ() - foe.getZ());
            case "toss" -> {
                foe.push(0, .34 * (1 - foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0);
                foe.hurtMarked = true;
            }
            default -> { }
        }
    }

    private static void effect(ServerPlayer p, LivingEntity foe, Holder<MobEffect> what, int ticks, int level) {
        foe.addEffect(new MobEffectInstance(what, ticks, level), p);
    }

    /** What sets this form apart, in a few plain words each, for the Forms tab. */
    public static List<String> traits(MoveDef form) {
        BehaviorDef b = form.behavior();
        var out = new ArrayList<String>();
        if (flag(b, "fly")) out.add("flies");
        if (num(b, "swift") > 0) out.add(Math.round(num(b, "swift") * 100) + "% faster");
        if (num(b, "leap") > 0) out.add("leaps high");
        if (num(b, "steady") > 0) out.add("hard to knock back");
        if (flag(b, "swims")) out.add("breathes and swims in water");
        if (flag(b, "night")) out.add("sees in the dark");
        if (flag(b, "fireproof")) out.add("fire doesn't hurt");
        if (num(b, "thorns") > 0) out.add("scales hurt attackers");
        String strike = switch (b.text("strike", "")) {
            case "burn" -> "blows burn";
            case "chill" -> "blows chill";
            case "shock" -> "blows numb";
            case "venom" -> "blows poison";
            case "bleed" -> "claws leave wounds";
            case "leech" -> "blows heal you a little";
            case "daunt" -> "blows weaken";
            case "mark" -> "marks its prey";
            case "crush" -> "blows send foes back";
            case "toss" -> "blows toss foes up";
            default -> "";
        };
        if (!strike.isEmpty()) out.add(strike);
        return out;
    }
}
