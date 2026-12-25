package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Evan (Dec 24): every magic should work like it does in the show. Mages live with their magic all day, so each school
 * has one small gift of its own outside its spells: Juvia is at home in water, the cold does nothing to Gray, Jura
 * can't be pushed over, Rogue melts into the dark. Slayers have theirs on top of their meals and senses; the Take Over
 * magics have their forms.
 *
 * <p>The gifts help with getting about, not with winning: none of them adds spell damage or takes any off.
 */
public final class Nature {
    private Nature() {}

    private record Gift(Holder<Attribute> attribute, double amount, AttributeModifier.Operation how) {}

    /** What a school's mage can do: a line for the K menu, and the attributes behind it (some gifts are code below). */
    public record Trait(String text, List<Gift> gifts) {}

    private static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADD_VALUE, TIMES = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;

    private static Trait of(String text, Gift... gifts) { return new Trait(text, List.of(gifts)); }

    private static Gift add(Holder<Attribute> a, double v) { return new Gift(a, v, ADD); }

    private static Gift times(Holder<Attribute> a, double v) { return new Gift(a, v, TIMES); }

    private static final Map<String, Trait> TRAITS = Map.ofEntries(
            Map.entry("fire", of("Rain and water can't put out the fires you light.")),
            Map.entry("water", of("You breathe and swim in water, and get Mana back faster when wet.", add(Attributes.WATER_MOVEMENT_EFFICIENCY, .8))),
            Map.entry("wind", of("The wind catches you: falls never hurt.", add(Attributes.FALL_DAMAGE_MULTIPLIER, -1))),
            Map.entry("earth", of("Your feet are part of the ground: you are hard to push.", add(Attributes.KNOCKBACK_RESISTANCE, .3))),
            Map.entry("lightning", of("Real lightning fills your Mana instead of hurting you.", times(Attributes.MOVEMENT_SPEED, .04))),
            Map.entry("ice_make", of("The cold can't touch you, and ice and snow don't slow you.", add(Attributes.MOVEMENT_EFFICIENCY, .5))),
            Map.entry("arc_of_time", of("Time runs backward for the tool in your hand: it mends itself.")),
            Map.entry("arc_of_embodiment", of("Imagined hands: you build and dig from further away.", add(Attributes.BLOCK_INTERACTION_RANGE, 2))),
            Map.entry("memory_make", of("You never forget a face: monsters that want you are marked.")),
            Map.entry("crash", of("Things break when you touch them: you dig faster.", times(Attributes.BLOCK_BREAK_SPEED, .5))),
            Map.entry("heavenly_body", of("You get Mana back faster under the open night sky.")),
            Map.entry("high_speed", of("You run faster and step over blocks.", times(Attributes.MOVEMENT_SPEED, .08), add(Attributes.STEP_HEIGHT, .5))),
            Map.entry("script_magic", of("Rune wards: poison, wither, weakness and blindness wear off twice as fast.")),
            Map.entry("sensory_link", of("You feel what hunts you: monsters that want you are marked.")),
            Map.entry("solid_script", of("You write yourself a light: you see in the dark under a roof.")),
            Map.entry("teleport", of("Ender pearls are ready again at once, and falls hurt half as much.", add(Attributes.FALL_DAMAGE_MULTIPLIER, -.5))),
            Map.entry("titan", of("A giant's stride and arms: you step over blocks and reach further.", add(Attributes.STEP_HEIGHT, .5), add(Attributes.BLOCK_INTERACTION_RANGE, 1))),
            Map.entry("fire_dragon_slayer", of("The fire in your belly: cold can't touch you, and rain can't put out your flames.")),
            Map.entry("lightning_dragon_slayer", of("Current in your legs: you run a little faster.", times(Attributes.MOVEMENT_SPEED, .05))),
            Map.entry("iron_dragon_slayer", of("Bones of iron: you are hard to push.", add(Attributes.KNOCKBACK_RESISTANCE, .3))),
            Map.entry("sky_dragon_slayer", of("The sky holds you: falls never hurt.", add(Attributes.FALL_DAMAGE_MULTIPLIER, -1))),
            Map.entry("shadow_dragon_slayer", of("Sneak in the dark without casting and you melt into it, unseen.")),
            Map.entry("white_dragon_slayer", of("You are light: Blindness and Darkness can't hold you.")),
            Map.entry("poison_dragon_slayer", of("You hear everything: your dragon senses reach twice as far.")),
            Map.entry("fire_god_slayer", of("Black fire: rain and water can't put out the flames you light.")),
            Map.entry("lightning_god_slayer", of("Storms feed you: Mana comes back faster in a thunderstorm.")),
            Map.entry("sky_god_slayer", of("The air carries you: falls never hurt.", add(Attributes.FALL_DAMAGE_MULTIPLIER, -1))),
            Map.entry("ice_devil_slayer", of("A devil's cold: freezing can't touch you, and Mana comes back faster in snow lands.")),
            Map.entry("card_magic", of("The cards like you: better luck with loot and fishing.", add(Attributes.LUCK, 1))),
            Map.entry("seith_magic", of("Lost souls gather in the dark: Mana comes back faster there.")),
            Map.entry("edolas_staves", of("You come and go unnoticed: you sneak much faster.", add(Attributes.SNEAKING_SPEED, .3))),
            Map.entry("gravity_sword", of("Your own weight obeys you: you can fall 7 blocks further unhurt.", add(Attributes.SAFE_FALL_DISTANCE, 7))),
            Map.entry("guns_magic", of("Used to the kick: explosions push you half as far.", add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, .5))));

    private static final ResourceLocation ID = ArcaneGuilds.id("nature");
    private static final List<Holder<Attribute>> USED = TRAITS.values().stream().flatMap(t -> t.gifts.stream()).map(Gift::attribute).distinct().toList();

    /** Fires lit by a Fire mage: until when each keeps burning, whatever the weather. */
    private static final Map<LivingEntity, Long> LIT = new WeakHashMap<>();

    /** The line for the K menu, or "" for a school whose gift is told elsewhere. */
    public static String text(String school) {
        var t = TRAITS.get(slug(school));
        return t == null ? "" : t.text;
    }

    public static Set<String> schools() { return TRAITS.keySet(); }

    private static String slug(String id) { return id == null ? "" : id.substring(id.indexOf(':') + 1); }

    private static boolean is(ServerPlayer p, String slug) {
        return PlayerStore.INSTANCE.magic(p).schoolId().equals("arcaneguilds:" + slug);
    }

    static void syncAttributes(ServerPlayer p, boolean chosen) {
        var trait = chosen ? TRAITS.get(slug(PlayerStore.INSTANCE.magic(p).schoolId())) : null;
        for (var attribute : USED) {
            var a = p.getAttribute(attribute);
            if (a == null) continue;
            Gift gift = null;
            if (trait != null) for (var g : trait.gifts) if (g.attribute == attribute) gift = g;
            if (gift == null) a.removeModifier(ID);
            else a.addOrUpdateTransientModifier(new AttributeModifier(ID, gift.amount, gift.how));
        }
    }

    /** Every tick of every mage. */
    public static void tick(ServerPlayer p) {
        if (!TRAITS.containsKey(slug(PlayerStore.INSTANCE.magic(p).schoolId()))) return;
        if (is(p, "water") && p.isUnderWater()) p.setAirSupply(p.getMaxAirSupply());
        if (warm(p) && p.getTicksFrozen() > 0) p.setTicksFrozen(0);
        if (is(p, "teleport") && p.getCooldowns().isOnCooldown(Items.ENDER_PEARL)) p.getCooldowns().removeCooldown(Items.ENDER_PEARL);
        if (is(p, "shadow_dragon_slayer") && p.tickCount % 5 == 0) melt(p);
        if (p.tickCount % 20 != 0) return;
        if (is(p, "white_dragon_slayer")) {
            p.removeEffect(MobEffects.BLINDNESS);
            p.removeEffect(MobEffects.DARKNESS);
        }
        if (is(p, "arc_of_time") && p.tickCount % 200 == 0) {
            var tool = p.getMainHandItem();
            if (tool.isDamaged()) tool.setDamageValue(tool.getDamageValue() - 1);
        }
        if (is(p, "solid_script")) {
            boolean on = lights(p);
            if (on && !p.hasEffect(MobEffects.NIGHT_VISION))
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, true, false));
            else if (!on) TakeOver.endSight(p);
        }
        if (is(p, "script_magic"))
            for (var effect : List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.WEAKNESS, MobEffects.BLINDNESS)) {
                var had = p.getEffect(effect);
                if (had == null || had.isInfiniteDuration()) continue;
                p.removeEffect(effect);
                if (had.getDuration() > 20) p.addEffect(new MobEffectInstance(effect, had.getDuration() - 20, had.getAmplifier(), had.isAmbient(), had.isVisible()));
            }
        if (is(p, "sensory_link") || is(p, "memory_make"))
            for (var mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(14), m -> m.getTarget() == p))
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, true, false));
    }

    private static boolean warm(ServerPlayer p) { return is(p, "ice_make") || is(p, "ice_devil_slayer") || is(p, "fire_dragon_slayer"); }

    /** Rogue's trick: still and quiet in a dark place, a Shadow Dragon Slayer can't be seen. Casting or a blow ends it. */
    private static void melt(ServerPlayer p) {
        long quiet = p.server.overworld().getGameTime() - PlayerStore.INSTANCE.magic(p).lastCast();
        boolean fought = p.tickCount - p.getLastHurtMobTimestamp() < 60 && p.getLastHurtMobTimestamp() > 0
                || p.tickCount - p.getLastHurtByMobTimestamp() < 60 && p.getLastHurtByMobTimestamp() > 0;
        if (p.isCrouching() && p.level().getMaxLocalRawBrightness(p.blockPosition()) <= 7 && quiet > 60 && !fought)
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, true, false));
    }

    /** Keeps Fire mages' fires alight in rain and water. Once a tick for the whole server. */
    public static void tickFires(net.minecraft.server.MinecraftServer server) {
        if (LIT.isEmpty()) return;
        LIT.entrySet().removeIf(e -> {
            var foe = e.getKey();
            long left = e.getValue() - foe.level().getGameTime();
            if (left <= 0 || !foe.isAlive() || foe.fireImmune()) return true;
            if (foe.isInWaterRainOrBubble() && foe.getRemainingFireTicks() <= 0) foe.setRemainingFireTicks((int) left);
            return false;
        });
    }

    /** A spell set {@code foe} alight for {@code ticks}. */
    static void lit(ServerPlayer p, MoveDef m, LivingEntity foe, int ticks) {
        if (Set.of("arcaneguilds:fire", "arcaneguilds:fire_dragon_slayer", "arcaneguilds:fire_god_slayer").contains(m.school())) LIT.put(foe, foe.level().getGameTime() + ticks);
    }

    /** Harm the world does that this mage's magic takes instead. */
    public static boolean shrugsOff(LivingEntity target, net.minecraft.world.damagesource.DamageSource source) {
        if (!(target instanceof ServerPlayer p) || source.getEntity() instanceof net.minecraft.world.entity.player.Player) return false;
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_LIGHTNING) && is(p, "lightning")) {
            var d = PlayerStore.INSTANCE.magic(p);
            d.regen(d.maxMana());
            return true;
        }
        return source.is(net.minecraft.tags.DamageTypeTags.IS_FREEZING) && warm(p);
    }

    /** How much faster Mana comes back here and now. */
    static float regen(ServerPlayer p) {
        if (is(p, "water") && p.isInWaterRainOrBubble()) return 1.15f;
        if (is(p, "heavenly_body") && p.serverLevel().isNight() && p.serverLevel().canSeeSky(p.blockPosition())) return 1.15f;
        if (is(p, "lightning_god_slayer") && p.serverLevel().isThundering()) return 1.15f;
        if (is(p, "ice_devil_slayer") && p.serverLevel().getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition())) return 1.15f;
        if (is(p, "seith_magic") && p.level().getMaxLocalRawBrightness(p.blockPosition()) <= 7) return 1.15f;
        return 1;
    }

    /** Whether this mage's own light is on (Solid Script, out of sight of the sky). */
    static boolean lights(ServerPlayer p) {
        return is(p, "solid_script") && !p.serverLevel().canSeeSky(p.blockPosition());
    }
}
