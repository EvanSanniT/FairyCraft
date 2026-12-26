package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.LostDef;
import com.arcaneguilds.magic.kit.MoveDef;
import dev.architectury.event.CompoundEventResult;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.WeakHashMap;

public final class SlayerPassives {
    private SlayerPassives() {}
    private static final WeakHashMap<ServerPlayer, Meals> meals = new WeakHashMap<>();
    static final class Meals {
        final School school;
        long older = -1000, newer = -1000, fullUntil, mealReady;
        Meals(School school) { this.school = school; }
        boolean full(long now) { return now < fullUntil; }
        boolean hit(long now) {
            if (full(now)) return false;
            if (now - older < 200) {
                fullUntil = now + 200;
                older = newer = -1000;
            } else {
                older = newer;
                newer = now;
            }
            return true;
        }
    }

    private static Meals meals(ServerPlayer p, School school) {
        var result = meals.get(p);
        if (result == null || result.school != school) {
            result = new Meals(school);
            meals.put(p, result);
        }
        return result;
    }

    static boolean immune(LostDef target, String element, String fromSchool, boolean slayerAttacker,
                          boolean attackerPowered, boolean defenderPowered) {
        return target != null && target.elements().contains(element) && !target.notFrom().contains(fromSchool)
                && !(slayerAttacker && (attackerPowered || defenderPowered));
    }

    public static boolean spell(ServerPlayer caster, LivingEntity victim, MoveDef move) {
        return spell(caster, victim, move.element(), PowerUps.extraElement(caster, move), move.school());
    }

    static boolean spell(ServerPlayer caster, LivingEntity victim, String element, String extra, String school) {
        if (!(victim instanceof ServerPlayer p) || caster == p) return false;
        School from = PlayerStore.INSTANCE.magic(caster).school, to = PlayerStore.INSTANCE.magic(p).school;
        var attacker = LostMagic.rules(from);
        var target = LostMagic.rules(to);
        var fromId = from == null ? "" : from.id;
        // Nobody eats their own flames, so a Slayer's spell that Memory Make throws back at them still hurts.
        if (target != null && to != null && to != from && to.id.equals(school)) return false;
        boolean slayer = attacker != null && attacker.slayer();
        boolean powered = PowerUps.active(caster) || PowerUps.active(p);
        return (immune(target, element, fromId, slayer, powered, false)
                || (!extra.isEmpty() && immune(target, extra, fromId, slayer, powered, false)))
                && absorb(p, target, to);
    }

    static boolean mirrorSpell(School from, ServerPlayer target, MoveDef move) {
        School to = PlayerStore.INSTANCE.magic(target).school;
        var attacker = LostMagic.rules(from);
        var defender = LostMagic.rules(to);
        return immune(defender, move.element(), from == null ? "" : from.id, attacker != null && attacker.slayer(),
                false, PowerUps.active(target)) && absorb(target, defender, to);
    }

    public static boolean vanilla(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer p) || source.getEntity() == p) return false;
        var school = PlayerStore.INSTANCE.magic(p).school;
        var def = LostMagic.rules(school);
        if (def == null) return false;
        for (String id : def.damageTags())
            if (source.is(TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.parse(id)))) {
                // The world's own element (lava, burning, lightning, frost) never hurts a Slayer and never
                // counts toward Full: Full is counterplay against other mages' spells only (Evan, Dec 10).
                var counter = meals(p, school);
                feed(p, def, counter, p.server.overworld().getGameTime());
                PowerUps.feast(p);
                return true;
            }
        return false;
    }

    public static boolean rejectsEffect(LivingEntity entity, MobEffectInstance effect) {
        if (!(entity instanceof ServerPlayer p)) return false;
        School school = PlayerStore.INSTANCE.magic(p).school;
        var def = LostMagic.rules(school);
        return def != null && effect.getEffect().unwrapKey().map(k -> def.effects().contains(k.location().toString())).orElse(false)
                && !meals(p, school).full(p.server.overworld().getGameTime());
    }

    private static boolean absorb(ServerPlayer p, LostDef def, School school) {
        long now = p.server.overworld().getGameTime();
        var counter = meals(p, school);
        if (!counter.hit(now)) return false;
        feed(p, def, counter, now);
        PowerUps.feast(p);
        if (counter.full(now)) {
            p.displayClientMessage(Component.translatable("lost.arcaneguilds.full"), true);
            var t = new net.minecraft.nbt.CompoundTag();
            t.putString("phase", "slayer_full");
            t.putInt("owner", p.getId());
            t.putString("element", def.element());
            t.putLong("until", counter.fullUntil);
            ModNetwork.sendEffect(p, t);
        }
        return true;
    }

    /** Hunger a Slayer's meal gives: 3 drumsticks, with the saturation of bread (Claude's numbers). */
    public static final int MEAL_FOOD = 6;
    public static final float MEAL_SATURATION = 0.6f;

    private static boolean feed(ServerPlayer p, LostDef def, Meals counter, long now) {
        var d = PlayerStore.INSTANCE.magic(p);
        // Evan (Dec 18): eating your element fills your hunger too, so a Slayer with full Mana can still eat it.
        boolean hungry = p.getFoodData().needsFood();
        if (now < counter.mealReady || (d.mana() >= d.maxMana() && !hungry)) return false;
        float before = d.mana();
        d.regen(def.mana());
        p.getFoodData().eat(MEAL_FOOD, MEAL_SATURATION);
        counter.mealReady = now + def.mealCooldown();
        chomp(p, def.element());
        p.displayClientMessage(Component.translatable("lost.arcaneguilds.meal", Math.round(d.mana() - before)), true);
        ModNetwork.sync(p);
        return true;
    }

    /** Step 3.2 (3.1 rec 3): everyone nearby sees and hears a Slayer eat. Visual only. */
    static void chomp(ServerPlayer p, String element) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.GENERIC_EAT,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.9f, 1.35f);
        var t = new net.minecraft.nbt.CompoundTag();
        t.putString("phase", "slayer_meal");
        t.putInt("owner", p.getId());
        t.putString("element", element);
        for (var viewer : p.serverLevel().players())
            if (viewer.distanceToSqr(p) <= 64 * 64) ModNetwork.sendEffect(viewer, t);
    }

    public static CompoundEventResult<ItemStack> useItem(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p) {
            var school = PlayerStore.INSTANCE.magic(p).school;
            var def = LostMagic.rules(school);
            var item = p.getItemInHand(hand);
            if (def != null && def.mealType().equals("eat_item:" + BuiltInRegistries.ITEM.getKey(item.getItem()))) {
                var counter = meals(p, school);
                long now = p.server.overworld().getGameTime();
                if (!counter.full(now) && feed(p, def, counter, now)) {
                    item.consume(1, p);
                    PowerUps.feast(p);
                    return CompoundEventResult.interruptTrue(item);
                }
            }
        }
        return CompoundEventResult.pass();
    }

    public static void tick(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        var def = LostMagic.rules(d.school);
        if (def == null || !def.slayer()) return;
        MotionSickness.tick(p);
        if (p.tickCount % 20 != 0) return;
        boolean environment = switch (def.mealType()) {
            case "high_open_air" -> p.getY() >= p.level().getSeaLevel() + 32 && p.level().canSeeSky(p.blockPosition());
            case "darkness" -> p.level().getMaxLocalRawBrightness(p.blockPosition()) <= 4;
            default -> false;
        };
        if (environment) {
            var counter = meals(p, d.school);
            long now = p.server.overworld().getGameTime();
            if (!counter.full(now)) feed(p, def, counter, now);
        }
    }

    public static float damage(ServerPlayer p, MoveDef move, LivingEntity target, float base) {
        var d = PlayerStore.INSTANCE.magic(p);
        var def = LostMagic.rules(d.school);
        if (def == null || !def.slayer() || !d.schoolId().equals(move.school())) return base;
        double multiplier = d.lost().generation() == 1 && def.family().equals("dragon") ? 1.1 : 1;
        if (slays(target, def.slays())) multiplier *= 1 + def.slayBonus();
        return (float) (base * multiplier);
    }

    /** Demons the Devil Slayers' bonus covers among players: a Demon mage while Satan Soul (any form) is up. */
    public static final String DEMONS = "arcaneguilds:demons";

    /**
     * True when {@code target} is what a Slayer with {@code slays} hunts: its entity tag, or (Evan, Dec 12) a
     * Demon mage in their Satan Soul, full or mini, for the Devil Slayers.
     */
    public static boolean slays(LivingEntity target, String slays) {
        if (target.getType().is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(slays)))) return true;
        return DEMONS.equals(slays) && target instanceof ServerPlayer p
                && PlayerStore.INSTANCE.magic(p).school == School.DEMON && Casting.hasForm(p);
    }

    /** The Mirror Demon's own spells, with the same Slayer bonus a player of {@code from} would get. */
    static float mirrorDamage(School from, ServerPlayer target, float base) {
        var def = LostMagic.rules(from);
        return def != null && def.slayer() && slays(target, def.slays()) ? (float) (base * (1 + def.slayBonus())) : base;
    }
}
