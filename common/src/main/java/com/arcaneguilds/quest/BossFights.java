package com.arcaneguilds.quest;

import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArmourUpgrades;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.quest.BossParts.Effect;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The fight against a boss that has {@link BossParts}, in a private story battle: its parts wear down and break, a
 * rematch has two {@link BossTwists}, and Phantom Lord's master has the {@link JupiterCannon}. Never changes a block.
 */
public final class BossFights {
    private BossFights() {}

    static final int STAGGER = 40, FURY_EVERY = 300, FURY_LASTS = 120, SWAP_EVERY = 200, SWAP_TELL = 20, STAR_EVERY = 45, STAR_FALL = 30;
    static final double STAR_RADIUS = 2.4, EXPOSED = 1.2, GLASS_DEALT = 1.4, GLASS_TAKEN = 1.5, ENRAGED = 1.3, WEAKER = .8, DRINKS = .015;
    private static final double SEE_EVERY = 10;
    private static final String TWISTS = "twists";

    private record Star(Vec3 at, long lands) {}

    static final class Fight {
        final StoryBattles.Battle battle;
        final BossParts.Boss boss;
        final UUID foe;
        final List<BossTwists> twists;
        final float[] worn;
        final boolean[] broken;
        final JupiterCannon cannon;
        final Set<UUID> light = new HashSet<>();
        final List<Star> stars = new ArrayList<>();
        /** The part the last hit of this tick was aimed at, or -1; and the boss's health the tick before. */
        int aimed = -1;
        float health = 1;
        long furyAt, furyUntil, swapAt, starAt;
        UUID swapWith;
        String lastSpell;
        boolean mirrored, told;

        Fight(StoryBattles.Battle battle, BossParts.Boss boss, Mob foe, List<BossTwists> twists, long now) {
            this.battle = battle;
            this.boss = boss;
            this.foe = foe.getUUID();
            this.twists = twists;
            worn = new float[boss.parts().size()];
            broken = new boolean[worn.length];
            cannon = "phantom_lord_master".equals(boss.look()) ? new JupiterCannon() : null;
            furyAt = now + FURY_EVERY / 2;
            swapAt = now + SWAP_EVERY;
            starAt = now + 60;
        }

        boolean has(BossTwists t) {
            return twists.contains(t);
        }

        boolean lost(Effect e) {
            for (int i = 0; i < broken.length; i++) if (broken[i] && boss.parts().get(i).effect() == e) return true;
            return false;
        }

        boolean furious(long now) {
            return now < furyUntil;
        }
    }

    private static final Map<UUID, Fight> FIGHTS = new HashMap<>();

    static Fight of(LivingEntity foe) {
        return foe == null || FIGHTS.isEmpty() ? null : FIGHTS.get(foe.getUUID());
    }

    static Fight in(StoryBattles.Battle b) {
        for (var f : FIGHTS.values()) if (f.battle == b) return f;
        return null;
    }

    // ------------------------------------------------------------------ the twists a player has next

    /** The two twists of {@code p}'s next rematch of a boss. They stay the same until that boss is beaten. */
    public static List<BossTwists> next(ServerPlayer p, String questId) {
        var all = BossRematches.data(p).getCompound(TWISTS);
        var twists = BossTwists.read(all.getString(questId));
        if (twists.size() == 2) return twists;
        return roll(p, questId);
    }

    private static List<BossTwists> roll(ServerPlayer p, String questId) {
        return set(p, questId, BossTwists.roll(p.getRandom()));
    }

    /** Also for tests, which need to know what they get. */
    public static List<BossTwists> set(ServerPlayer p, String questId, List<BossTwists> twists) {
        var data = BossRematches.data(p);
        var all = data.getCompound(TWISTS);
        all.putString(questId, BossTwists.save(twists));
        data.put(TWISTS, all);
        return twists;
    }

    // ------------------------------------------------------------------ one fight

    /** The foes of a battle were just raised. */
    static void begin(ServerLevel level, StoryBattles.Battle b) {
        var boss = BossParts.of(b.questId);
        var quest = QuestCatalog.active().quest(b.questId);
        if (boss == null || quest == null) return;
        for (UUID id : b.foeIds) {
            if (!(level.getEntity(id) instanceof Mob foe)) continue;
            int task = PlayerStore.INSTANCE.extra(foe).getInt(StoryBattles.FOE_TASK);
            if (!boss.look().equals(quest.tasks().get(task).look())) continue;
            var owner = level.getServer().getPlayerList().getPlayer(b.owner);
            List<BossTwists> twists = b.rematchLevel == 0 || owner == null ? List.of() : next(owner, b.questId);
            var f = new Fight(b, boss, foe, twists, level.getGameTime());
            FIGHTS.put(id, f);
            strength(f, foe, level.getGameTime());
            if (f.has(BossTwists.FEATHERWEIGHT)) lighten(foe, true);
            return;
        }
    }

    /** Ends whatever a battle had going on. */
    static void end(ServerLevel level, StoryBattles.Battle b) {
        FIGHTS.values().removeIf(f -> {
            if (f.battle != b) return false;
            if (f.cannon != null) f.cannon.clear(level);
            for (UUID id : f.light) lighten(level.getServer().getPlayerList().getPlayer(id), false);
            return true;
        });
    }

    static void reset() {
        FIGHTS.clear();
    }

    static void tick(ServerLevel level, StoryBattles.Battle b) {
        var f = in(b);
        if (f == null) return;
        long now = level.getGameTime();
        var inside = new ArrayList<ServerPlayer>();
        for (UUID id : b.inside) {
            var p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && p.isAlive()) inside.add(p);
        }
        if (f.has(BossTwists.FEATHERWEIGHT)) {
            for (var p : inside) if (f.light.add(p.getUUID())) lighten(p, true);
            f.light.removeIf(id -> {
                if (b.inside.contains(id)) return false;
                lighten(level.getServer().getPlayerList().getPlayer(id), false);
                return true;
            });
        }
        if (!(level.getEntity(f.foe) instanceof Mob foe) || !foe.isAlive()) {
            if (f.cannon != null && f.cannon.charging()) f.cannon.clear(level);
            f.stars.clear();
            if (now % SEE_EVERY == 0) show(level, f, null, inside, now);
            return;
        }
        if (!f.told) {
            f.told = true;
            inside.forEach(p -> tell(f, p));
        }
        wear(level, f, foe, inside);
        if (f.cannon != null && !inside.isEmpty()) cannon(level, f, foe, inside, now);
        if (!inside.isEmpty()) {
            if (f.has(BossTwists.FURY)) fury(level, f, foe, now);
            if (f.has(BossTwists.TRADING_PLACES)) swap(level, f, foe, inside, now);
            if (f.has(BossTwists.STARFALL)) stars(level, f, foe, inside, now);
        }
        if (now % SEE_EVERY == 0) show(level, f, foe, inside, now);
    }

    private static void tell(Fight f, ServerPlayer p) {
        p.sendSystemMessage(Component.literal("Aim at its " + String.join(" and ", f.boss.parts().stream().map(BossParts.Part::title).toList())
                + " to break " + (f.boss.parts().size() == 1 ? "it" : "them") + " and take the materials.").withStyle(ChatFormatting.GOLD));
        for (var t : f.twists) p.sendSystemMessage(Component.literal(t.title + ": ").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(t.tells).withStyle(ChatFormatting.GRAY)));
    }

    // ------------------------------------------------------------------ parts

    /** Gives what the boss lost since the last tick to the part that was aimed at. */
    private static void wear(ServerLevel level, Fight f, Mob foe, List<ServerPlayer> inside) {
        float health = foe.getHealth() / foe.getMaxHealth(), lost = f.health - health;
        f.health = health;
        int i = f.aimed;
        f.aimed = -1;
        if (i < 0 || lost <= 0 || f.broken[i]) return;
        f.worn[i] += lost;
        if (f.worn[i] >= f.boss.parts().get(i).share()) snap(level, f, foe, i, inside);
    }

    private static void snap(ServerLevel level, Fight f, Mob foe, int i, List<ServerPlayer> inside) {
        var part = f.boss.parts().get(i);
        f.broken[i] = true;
        QuestFoeAi.stagger(foe, STAGGER);
        strength(f, foe, level.getGameTime());
        var at = part.at(foe.position(), foe.getBbWidth(), foe.getBbHeight(), foe.yBodyRot);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.4f, .7f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.4f, .8f);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 30, .3, .3, .3, .5);
        for (var p : inside) {
            p.sendSystemMessage(Component.literal(part.title() + " broken! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(part.effect().tells).withStyle(s -> s.withBold(false).withColor(ChatFormatting.GRAY))));
            SpellStyles.did(p, SpellStyles.Feat.PARTS);
            give(p, f.boss.family(), !part.core() ? 1 + f.battle.rematchLevel / 2 : 1,
                    part.core() && p.getRandom().nextDouble() < partCore(f.battle.rematchLevel) ? 1 : 0);
        }
        show(level, f, foe, inside, level.getGameTime());
    }

    /** The chance that the part with the rare material drops it. */
    static double partCore(int level) {
        return .25 + .1 * level;
    }

    /** Puts materials straight into the bag and says so. */
    static void give(ServerPlayer p, ArmourUpgrades.Family family, int basic, int core) {
        MutableComponent line = null;
        for (var drop : List.of(Map.entry(family.basic(), basic), Map.entry(family.core(), core))) {
            if (drop.getValue() <= 0) continue;
            var stack = new net.minecraft.world.item.ItemStack(drop.getKey(), drop.getValue());
            var text = Component.literal("+" + drop.getValue() + " ").append(stack.getHoverName());
            line = line == null ? text : line.append(", ").append(text);
            if (!p.getInventory().add(stack)) p.drop(stack, false);
        }
        if (line == null) return;
        p.sendSystemMessage(line.withStyle(core > 0 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .6f, core > 0 ? 1.6f : 1);
    }

    // ------------------------------------------------------------------ hits

    /** What a hit on the boss counts for, after its toughness. Remembers which part it was aimed at. */
    static float hit(LivingEntity victim, DamageSource source, float amount) {
        var f = of(victim);
        if (f == null || amount <= 0) return amount;
        long now = victim.level().getGameTime();
        var by = QuestFoes.player(source.getEntity());
        if (by != null) {
            int part = BossParts.aimed(f.boss, f.broken, victim, by.getEyePosition(), by.getLookAngle());
            if (part >= 0) f.aimed = part;
        }
        if (f.lost(Effect.EXPOSED)) amount *= (float) EXPOSED;
        if (f.has(BossTwists.GLASS)) amount *= (float) GLASS_DEALT;
        if (f.furious(now)) amount *= (float) ENRAGED;
        if (f.cannon != null && f.cannon.charging()) amount *= JupiterCannon.SHIELDED;
        return amount;
    }

    /** The boss hurt {@code p}. */
    public static void struck(ServerPlayer p, DamageSource source, float amount) {
        if (FIGHTS.isEmpty() || amount <= 0 || !(source.getEntity() instanceof Mob foe)) return;
        var f = of(foe);
        if (f == null || !f.has(BossTwists.THIRST) || !foe.isAlive() || p.invulnerableTime > 10) return;
        foe.setHealth(Math.min(foe.getMaxHealth(), foe.getHealth() + foe.getMaxHealth() * (float) DRINKS));
        f.health = Math.max(f.health, foe.getHealth() / foe.getMaxHealth());
        p.serverLevel().sendParticles(ParticleTypes.HEART, foe.getX(), foe.getY() + foe.getBbHeight(), foe.getZ(), 4, .5, .3, .5, 0);
    }

    /** {@code p} cast {@code m}: Mirror Magic remembers it if it is an attack. */
    public static void cast(ServerPlayer p, MoveDef m) {
        if (FIGHTS.isEmpty() || m.damage() <= 0) return;
        var b = StoryBattles.battleOf(p.getUUID());
        var f = b == null ? null : in(b);
        if (f != null && f.has(BossTwists.MIRROR_MAGIC)) f.lastSpell = m.id();
    }

    // ------------------------------------------------------------------ what QuestFoeAi asks

    /** The spell the boss throws back this time, or null for one of its own. Every second big attack is a copy. */
    static String mirror(Mob foe, int cast) {
        var f = of(foe);
        if (f == null) return null;
        f.mirrored = f.lastSpell != null && cast % 2 == 1;
        return f.mirrored ? f.lastSpell : null;
    }

    static boolean mirrored(Mob foe) {
        var f = of(foe);
        return f != null && f.mirrored;
    }

    static boolean grounded(Mob foe) {
        var f = of(foe);
        return f != null && f.lost(Effect.GROUNDED);
    }

    /** How much longer (or shorter) the boss waits between big attacks. */
    static double pace(Mob foe) {
        var f = of(foe);
        if (f == null) return 1;
        return (f.lost(Effect.SLOWER) ? 1.4 : 1) * (f.furious(foe.level().getGameTime()) ? .6 : 1);
    }

    // ------------------------------------------------------------------ twists

    private static void strength(Fight f, Mob foe, long now) {
        double hits = (f.lost(Effect.WEAKER) ? WEAKER : 1) * (f.has(BossTwists.GLASS) ? GLASS_TAKEN : 1);
        change(foe, Attributes.ATTACK_DAMAGE, "boss_fight_strength", hits - 1);
        change(foe, Attributes.MOVEMENT_SPEED, "boss_fight_speed", f.furious(now) ? .35 : 0);
    }

    private static void lighten(LivingEntity e, boolean on) {
        if (e == null) return;
        change(e, Attributes.GRAVITY, "boss_fight_gravity", on ? -.6 : 0);
        change(e, Attributes.JUMP_STRENGTH, "boss_fight_jump", on ? .15 : 0);
        change(e, Attributes.FALL_DAMAGE_MULTIPLIER, "boss_fight_fall", on ? -1 : 0);
    }

    private static void change(LivingEntity e, Holder<Attribute> what, String key, double by) {
        var a = e.getAttribute(what);
        if (a == null) return;
        var id = ArcaneGuilds.id(key);
        a.removeModifier(id);
        if (by != 0) a.addTransientModifier(new AttributeModifier(id, by, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void fury(ServerLevel level, Fight f, Mob foe, long now) {
        if (now >= f.furyAt) {
            f.furyAt = now + FURY_EVERY;
            f.furyUntil = now + FURY_LASTS;
            strength(f, foe, now);
            level.playSound(null, foe.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.3f, .8f);
        } else if (now == f.furyUntil) strength(f, foe, now);
        if (f.furious(now) && now % 4 == 0) level.sendParticles(ParticleTypes.FLAME, foe.getX(), foe.getY() + foe.getBbHeight() * .6, foe.getZ(),
                6, foe.getBbWidth() * .5, foe.getBbHeight() * .3, foe.getBbWidth() * .5, .03);
    }

    private static void swap(ServerLevel level, Fight f, Mob foe, List<ServerPlayer> inside, long now) {
        if (now == f.swapAt - SWAP_TELL) {
            f.swapWith = inside.get(foe.getRandom().nextInt(inside.size())).getUUID();
            level.playSound(null, foe.blockPosition(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 1.2f, 1);
        }
        if (now < f.swapAt - SWAP_TELL) return;
        var p = inside.stream().filter(i -> i.getUUID().equals(f.swapWith)).findFirst().orElse(null);
        if (p != null) for (LivingEntity e : List.of(p, foe))
            level.sendParticles(ParticleTypes.PORTAL, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 6, .4, .6, .4, .4);
        if (now < f.swapAt) return;
        f.swapAt = now + SWAP_EVERY;
        if (p == null || p.isSpectator() || !p.onGround() || !foe.onGround() || QuestFoeAi.windingUp(foe)) return;
        Vec3 mage = p.position(), boss = foe.position();
        if (!level.noCollision(foe, foe.getDimensions(foe.getPose()).makeBoundingBox(mage).deflate(.05))) return;
        foe.teleportTo(mage.x, mage.y, mage.z);
        p.teleportTo(level, boss.x, boss.y, boss.z, p.getYRot() + 180, p.getXRot());
        QuestFoeAi.stagger(foe, 10);
        level.playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.2f, 1);
    }

    private static void stars(ServerLevel level, Fight f, Mob foe, List<ServerPlayer> inside, long now) {
        if (now >= f.starAt) {
            f.starAt = now + STAR_EVERY;
            var p = inside.get(foe.getRandom().nextInt(inside.size()));
            var r = foe.getRandom();
            var at = p.position().add(p.getDeltaMovement().multiply(8, 0, 8)).add(r.nextGaussian() * 1.6, 0, r.nextGaussian() * 1.6);
            f.stars.add(new Star(at, now + STAR_FALL));
            var t = new CompoundTag();
            t.putString("phase", "boss_star");
            t.putDouble("x", at.x);
            t.putDouble("y", at.y);
            t.putDouble("z", at.z);
            t.putInt("ticks", STAR_FALL);
            ModNetwork.broadcastEffect(level, at, t);
        }
        f.stars.removeIf(s -> {
            if (now < s.lands) return false;
            level.playSound(null, s.at.x, s.at.y, s.at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, .7f, 1.5f);
            var hit = foe.getAttributeValue(Attributes.ATTACK_DAMAGE);
            for (var p : inside) if (!p.isCreative() && !p.isSpectator() && p.position().distanceTo(s.at) < STAR_RADIUS)
                p.hurt(level.damageSources().mobAttack(foe), (float) hit);
            if (foe.position().multiply(1, 0, 1).distanceTo(s.at.multiply(1, 0, 1)) < STAR_RADIUS + foe.getBbWidth() / 2)
                foe.setHealth(Math.max(1, foe.getHealth() - foe.getMaxHealth() * .03f));
            return true;
        });
    }

    // ------------------------------------------------------------------ the cannon

    private static void cannon(ServerLevel level, Fight f, Mob foe, List<ServerPlayer> inside, long now) {
        boolean before = f.cannon.charging();
        var how = f.cannon.tick(level, f.battle, foe.getHealth() / foe.getMaxHealth(), inside, now);
        if (f.cannon.charging() && now % 5 == 0) level.sendParticles(ParticleTypes.DOLPHIN, foe.getX(), foe.getY() + foe.getBbHeight() / 2, foe.getZ(),
                8, foe.getBbWidth() * .7, foe.getBbHeight() * .4, foe.getBbWidth() * .7, 0);
        if (how == JupiterCannon.State.BROKEN) {
            foe.setHealth(Math.max(1, foe.getHealth() - foe.getMaxHealth() * JupiterCannon.BURST));
            QuestFoeAi.stagger(foe, 60);
            for (var p : inside) {
                p.sendSystemMessage(Component.literal("You stopped the Jupiter cannon! It blew up in his face.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                give(p, f.boss.family(), 2, 1);
                SpellStyles.did(p, SpellStyles.Feat.CANNONS);
            }
            level.playSound(null, foe.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3, .6f);
        } else if (how == JupiterCannon.State.FIRED) {
            for (var p : inside) {
                p.sendSystemMessage(Component.literal("The Jupiter cannon fires!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                if (p.isCreative() || p.isSpectator()) continue;
                p.setHealth(Math.max(Math.min(1, p.getHealth()), p.getHealth() - p.getMaxHealth() * JupiterCannon.BEAM));
                p.indicateDamage(0, 1);
                p.level().broadcastEntityEvent(p, (byte) 2);
            }
            level.playSound(null, foe.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3, .6f);
        }
        if (how == JupiterCannon.State.BROKEN || how == JupiterCannon.State.FIRED) {
            var t = f.cannon.tag(level, f.battle, now);
            t.putString("phase", "boss_cannon");
            t.putBoolean("burst", how == JupiterCannon.State.BROKEN);
            inside.forEach(p -> ModNetwork.sendEffect(p, t.copy()));
        }
        if (before != f.cannon.charging()) show(level, f, foe, inside, now);
    }

    // ------------------------------------------------------------------ winning

    /** {@code p} beat the boss in a rematch: materials for its level and twists, and the owner gets new twists for next time. */
    static void win(ServerPlayer p, StoryBattles.Battle b) {
        var f = in(b);
        if (f == null || b.rematchLevel <= 0) return;
        SpellStyles.twists(p, f.twists);
        com.arcaneguilds.relic.Relics.search(p, com.arcaneguilds.relic.Relic.ofBoss(b.questId), 1);
        give(p, f.boss.family(), BossTwists.pay(b.rematchLevel, f.twists),
                p.getRandom().nextDouble() < BossTwists.coreChance(b.rematchLevel, f.twists) ? 1 : 0);
        if (p.getUUID().equals(b.owner)) roll(p, b.questId);
    }

    // ------------------------------------------------------------------ what the players' games draw

    private static void show(ServerLevel level, Fight f, Mob foe, List<ServerPlayer> inside, long now) {
        var t = new CompoundTag();
        t.putString("phase", "boss_fight");
        t.putInt("foe", foe == null ? -1 : foe.getId());
        t.putBoolean("ice", f.has(BossTwists.FROZEN_FLOOR));
        var parts = new ListTag();
        for (int i = 0; i < f.broken.length; i++) {
            var part = f.boss.parts().get(i);
            var pt = new CompoundTag();
            pt.putString("title", part.title());
            pt.putDouble("side", part.side());
            pt.putDouble("up", part.up());
            pt.putDouble("front", part.front());
            pt.putBoolean("core", part.core());
            pt.putBoolean("broken", f.broken[i]);
            pt.putFloat("left", Math.max(0, 1 - f.worn[i] / (float) part.share()));
            parts.add(pt);
        }
        t.put("parts", parts);
        if (f.cannon != null) t.put("cannon", f.cannon.tag(level, f.battle, now));
        for (var p : inside) ModNetwork.sendEffect(p, t.copy());
    }

    // ------------------------------------------------------------------ for tests

    public static boolean broken(LivingEntity foe, int part) {
        var f = of(foe);
        return f != null && f.broken[part];
    }

    public static boolean fighting(LivingEntity foe) {
        return of(foe) != null;
    }

    public static boolean charging(LivingEntity foe) {
        var f = of(foe);
        return f != null && f.cannon != null && f.cannon.charging();
    }
}
