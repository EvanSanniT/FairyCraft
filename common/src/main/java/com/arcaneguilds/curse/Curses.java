package com.arcaneguilds.curse;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.ArmourUpgrades;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.staff.StaffSetups;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the cursed treasures do (docs/magic/cursed-treasures.md). One is awake at a time, it clings for ten minutes, and it
 * sleeps through fair duels and the practice arena. Nothing here helps against players.
 */
public final class Curses {
    private Curses() {}

    public static final String WORN = "curse_worn";
    /** How long a woken one refuses to sleep, how often it is looked for, and how often others are told. */
    static final int CLING = 20 * 60 * 10, EVERY = 20;
    /** Most Jewel the gloves add in one day. */
    static final long EXTRA_A_DAY = 10_000;
    static final int CHASE = 32, SHOUT = 20 * 60 * 3, SHOUT_ALL = 20 * 60;
    private static final int LINES = 5;

    /** Chance of finding one: at a boss, at the end of a dungeon, under a treasure map, with a lord of the wild. */
    public static final double BOSS = .03, DUNGEON = .06, TREASURE = .04, LORD = .08;

    private static final class Now {
        Curse curse;
        int next, fought = -100_000, clucked;
    }

    private static final Map<UUID, Now> NOW = new HashMap<>();
    private static int lastShout = -100_000;

    public static void init() {
        TickEvent.SERVER_POST.register(s -> {
            for (var p : s.getPlayerList().getPlayers()) if ((s.getTickCount() + p.getId()) % EVERY == 0) tick(p);
        });
        PlayerEvent.PLAYER_QUIT.register(p -> NOW.remove(p.getUUID()));
        PlayerEvent.PLAYER_RESPAWN.register((p, end, reason) -> NOW.remove(p.getUUID()));
    }

    // ---------------------------------------------------------------- finding

    public static void search(ServerPlayer p, double chance) {
        if (p.getRandom().nextDouble() < chance && !StaffSetups.testing(p)) find(p, Curse.values()[p.getRandom().nextInt(Curse.values().length)]);
    }

    public static void find(ServerPlayer p, Curse c) {
        Crates.hand(p.server, p.getUUID(), new ItemStack(ModRegistry.CURSES.get(c).get()));
        p.playNotifySound(SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, .7f, 1.5f);
        p.server.getPlayerList().broadcastSystemMessage(Component.translatable("curse.arcaneguilds.found", p.getDisplayName(), name(c)).withColor(Crates.GOLD), false);
    }

    static Component name(Curse c) {
        return Component.translatable("item.arcaneguilds.curse_" + c.id()).withColor(c.colour);
    }

    // ---------------------------------------------------------------- waking

    static void use(ServerPlayer p, ItemStack stack, CurseItem item) {
        long now = p.server.overworld().getGameTime();
        if (CurseItem.awake(stack, p.getUUID())) {
            long left = CurseItem.clingsUntil(stack) - now;
            if (left > 0 && !p.isCreative()) {
                p.displayClientMessage(Component.translatable("curse.arcaneguilds.clings", name(item.curse), (left + 1199) / 1200).withStyle(ChatFormatting.RED), true);
                sound(p, SoundEvents.VILLAGER_NO, 1.3f);
                return;
            }
            CurseItem.sleep(stack);
            p.displayClientMessage(Component.translatable("curse.arcaneguilds.sleeps", name(item.curse)), true);
            sound(p, SoundEvents.FOX_SLEEP, 1);
        } else {
            for (var other : p.getInventory().items) if (other != stack && other.getItem() instanceof CurseItem && CurseItem.awake(other, p.getUUID())) {
                p.displayClientMessage(Component.translatable("curse.arcaneguilds.one").withStyle(ChatFormatting.RED), true);
                return;
            }
            CurseItem.wake(stack, p.getUUID(), now + CLING);
            p.sendSystemMessage(Component.translatable("curse.arcaneguilds.wakes", name(item.curse)).withStyle(ChatFormatting.GRAY));
            p.level().playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, .8f, 1.4f);
        }
        tick(p);
    }

    /** The one awake now, or null. */
    public static Curse worn(ServerPlayer p) {
        var n = NOW.get(p.getUUID());
        return n == null ? null : n.curse;
    }

    private static Curse look(ServerPlayer p) {
        if (p.isDeadOrDying() || ArmourUpgrades.off(p)) return null;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var stack = p.getInventory().getItem(i);
            if (stack.getItem() instanceof CurseItem c && CurseItem.awake(stack, p.getUUID())) return c.curse;
        }
        return null;
    }

    static void tick(ServerPlayer p) {
        var n = NOW.computeIfAbsent(p.getUUID(), k -> new Now());
        var c = look(p);
        int time = p.server.getTickCount();
        if (n.curse != c) {
            n.curse = c;
            n.next = time + (c == Curse.CROWN ? 2400 : 100);
            attribute(p, Attributes.JUMP_STRENGTH, c == Curse.BOOTS ? .45 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            attribute(p, Attributes.SAFE_FALL_DISTANCE, c == Curse.BOOTS ? 1000 : 0, AttributeModifier.Operation.ADD_VALUE);
        }
        if (c == null) return;
        if (time / EVERY % 2 == 0) {
            var t = new CompoundTag();
            t.putString("phase", WORN);
            t.putInt("owner", p.getId());
            t.putString("curse", c.id());
            for (var viewer : p.serverLevel().players()) if (viewer.distanceToSqr(p) < 48 * 48) ModNetwork.sendEffect(viewer, t.copy());
        }
        if (!p.isCreative()) trouble(p, n, c, time);
    }

    private static void attribute(ServerPlayer p, Holder<Attribute> what, double much, AttributeModifier.Operation how) {
        var a = p.getAttribute(what);
        if (a == null) return;
        var id = ArcaneGuilds.id("curse_boots");
        a.removeModifier(id);
        if (much != 0) a.addTransientModifier(new AttributeModifier(id, much, how));
    }

    // ---------------------------------------------------------------- the good

    /** What {@code p}'s spell does to {@code target}, from {@link com.arcaneguilds.magic.Casting}. */
    public static float damage(ServerPlayer p, LivingEntity target) {
        var c = worn(p);
        if (c == null || target instanceof ServerPlayer || !(target instanceof Enemy) || ArmourUpgrades.off(p)) return 1;
        var n = NOW.get(p.getUUID());
        int time = p.server.getTickCount();
        n.fought = time;
        double much = c.hit(p.getRandom().nextDouble());
        if (c == Curse.CROWN && time - n.clucked > 16) {
            n.clucked = time;
            boolean peck = much > 1;
            sound(p, peck ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.CHICKEN_AMBIENT, peck ? .8f : 1);
            if (peck) p.serverLevel().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)), target.getX(), target.getY() + target.getBbHeight() * .7, target.getZ(), 18, .3, .3, .3, .12);
        }
        if (c == Curse.COIN) p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, .3f, much > 1 ? 1.7f : .6f);
        return (float) much;
    }

    /** A monster was beaten; {@code share} is its anti-farming share. */
    public static void beat(ServerPlayer p, float share) {
        if (worn(p) != Curse.SPOON) return;
        p.heal(p.getMaxHealth() * .1f * share);
        sound(p, SoundEvents.GENERIC_EAT, 1);
    }

    /** Pays what a fight or a quest earned, and what the gloves add to it. */
    public static void earn(ServerPlayer p, long jewel, String reason) {
        Jewels.pay(p, jewel, reason);
        if (jewel <= 0 || worn(p) != Curse.GLOVES) return;
        var tag = Wardrobe.savedTag(p);
        long day = Math.floorDiv(System.currentTimeMillis(), 86_400_000L), had = tag.getLong("gloves_day") == day ? tag.getLong("gloves_paid") : 0;
        long extra = Math.min(jewel, EXTRA_A_DAY - had);
        if (extra <= 0) return;
        tag.putLong("gloves_day", day);
        tag.putLong("gloves_paid", had + extra);
        Wardrobe.writeTag(p, tag);
        Jewels.pay(p, extra, "FairyCraft: Greedy Gloves");
        p.sendSystemMessage(Component.translatable("curse.arcaneguilds.gloves.paid", Jewels.amount(extra)).withColor(Curse.GLOVES.colour));
    }

    // ---------------------------------------------------------------- the catch

    private static void trouble(ServerPlayer p, Now n, Curse c, int time) {
        var r = p.getRandom();
        boolean fighting = time - n.fought < 200;
        switch (c) {
            case SWORD -> {
                if (!fighting || time < n.next || time - lastShout < SHOUT_ALL) return;
                n.next = time + SHOUT;
                lastShout = time;
                var line = Component.translatable("curse.arcaneguilds.sword.shout" + r.nextInt(LINES), p.getDisplayName(), p.getBlockX(), p.getBlockZ()).withColor(c.colour);
                // a private arena has no place anyone could go to
                if (p.level().dimension() == Level.OVERWORLD) p.server.getPlayerList().broadcastSystemMessage(line, false);
                else for (var near : p.serverLevel().players()) if (near.distanceToSqr(p) < 64 * 64) near.sendSystemMessage(line);
                p.level().playSound(null, p.blockPosition(), SoundEvents.GOAT_SCREAMING_AMBIENT, SoundSource.PLAYERS, 2, 1.1f);
            }
            case GLOVES -> {
                for (var m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(CHASE), m -> m instanceof Enemy && m.getTarget() == null
                        && !m.isPersistenceRequired() && !m.isNoAi() && m.canAttack(p))) m.setTarget(p);
            }
            case SPOON -> {
                p.causeFoodExhaustion(.3f);
                if (time < n.next) return;
                n.next = time + 20 * (60 + r.nextInt(90));
                p.displayClientMessage(Component.translatable("curse.arcaneguilds.spoon.asks" + r.nextInt(LINES)).withColor(c.colour), true);
                sound(p, SoundEvents.PLAYER_BURP, 1.2f);
            }
            case CROWN -> {
                for (var hen : p.level().getEntitiesOfClass(Chicken.class, p.getBoundingBox().inflate(14)))
                    if (hen.distanceToSqr(p) > 6) hen.getNavigation().moveTo(p, 1.4);
                if (time < n.next) return;
                n.next = time + 20 * (120 + r.nextInt(180));
                p.spawnAtLocation(Items.EGG);
                sound(p, SoundEvents.CHICKEN_EGG, 1);
                p.displayClientMessage(Component.translatable("curse.arcaneguilds.crown.egg").withColor(c.colour), true);
            }
            case COIN -> {
                if (!fighting || time < n.next) return;
                n.next = time + 20 * (35 + r.nextInt(30));
                var inv = p.getInventory();
                int a = r.nextInt(9), b = (a + 1 + r.nextInt(8)) % 9;
                // never what is in the hand: many mages cast with it
                if (a == inv.selected || b == inv.selected || inv.getItem(a).isEmpty() && inv.getItem(b).isEmpty()) return;
                var swap = inv.getItem(a);
                inv.setItem(a, inv.getItem(b));
                inv.setItem(b, swap);
                p.displayClientMessage(Component.translatable("curse.arcaneguilds.coin.swap").withColor(c.colour), true);
                sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.5f);
            }
            case BOOTS -> {
                if (time < n.next || !p.onGround() || p.isPassenger() || p.isShiftKeyDown()) return;
                n.next = time + 20 * (4 + r.nextInt(8));
                p.push((r.nextDouble() - .5) * .3, .62, (r.nextDouble() - .5) * .3);
                p.hurtMarked = true;
                sound(p, SoundEvents.FROG_LONG_JUMP, 1);
                sound(p, SoundEvents.FROG_AMBIENT, .9f);
            }
        }
    }

    private static void sound(ServerPlayer p, SoundEvent what, float pitch) {
        p.level().playSound(null, p.blockPosition(), what, SoundSource.PLAYERS, .8f, pitch);
    }

    /** For tests: the next trouble comes now. */
    public static void hurry(ServerPlayer p) {
        var n = NOW.get(p.getUUID());
        if (n == null) return;
        n.next = 1;
        lastShout = -100_000;
        tick(p);
    }
}
