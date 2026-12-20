package com.arcaneguilds.magic;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step 4.8b (plan D3, Evan Dec 18: "spirits come out with the mage from Prestige I"): a Celestial mage picks one of
 * their keys and that spirit walks and fights beside them with its own two moves.
 *
 * <ul>
 *     <li>Prestige I: one spirit out; Prestige III: two at once.</li>
 *     <li>Holding a gate open costs Mana every second: Zodiac (Epic and Legendary keys) the most, silver (Rare)
 *     less, the small bronze-and-silver keys (Common, Uncommon) least. It doesn't stop Mana regen, so it is a
 *     steady tax rather than a wall. Running dry sends the spirits home.</li>
 *     <li>Leo opens his own gate (canon): he costs nothing and stays out when the Mana runs dry.</li>
 *     <li>A knocked-out spirit goes back to the Spirit World and rests for 60 s before it can come out again.</li>
 *     <li>Spirits hit with the key moves at half their listed damage (through the mage's own damage pipeline, so the
 *     kill and its XP are the mage's), and use a guard move (no damage) to shield their mage.</li>
 * </ul>
 */
public final class SpiritCompanions {
    private SpiritCompanions() {}

    public static final String SAVE_KEY = "arcaneguilds.spirit_companions";
    public static final float BASE_HEALTH = 30;
    public static final float HEALTH_PER_PRESTIGE = 8;
    public static final float DAMAGE_SHARE = 0.5f;
    public static final int REST_TICKS = 60 * 20;
    public static final float DRAIN_ZODIAC = 1.5f, DRAIN_SILVER = 0.8f, DRAIN_SMALL = 0.4f;
    public static final double FOLLOW = 3.5, TELEPORT = 20, SIGHT = 10;
    public static final int MIN_GAP = 40;

    /** The spirits each mage has out right now (server side). */
    private static final Map<UUID, List<SpiritCompanion>> OUT = new HashMap<>();

    // ---------------------------------------------------------------- rules

    public static boolean open(MagicData d) {
        return d != null && d.hasChosen() && d.school == School.CELESTIAL_SPIRIT && d.prestige() >= 1;
    }

    /** How many spirits may be out at once: one from Prestige I, two from Prestige III. */
    public static int slots(MagicData d) {
        return !open(d) ? 0 : d.prestige() >= 3 ? 2 : 1;
    }

    public static boolean isLeo(String key) {
        return key.endsWith(":key_leo");
    }

    /** Mana per second to hold this key's gate open. */
    public static float drain(ArsenalEntry.Rarity rarity, String key) {
        if (isLeo(key)) return 0;
        return switch (rarity) {
            case EPIC, LEGENDARY -> DRAIN_ZODIAC;
            case RARE -> DRAIN_SILVER;
            default -> DRAIN_SMALL;
        };
    }

    public static float maxHealth(MagicData d) {
        return BASE_HEALTH + HEALTH_PER_PRESTIGE * Math.max(0, d.prestige());
    }

    /** The key's own moves (the moves whose form is the key), in id order. */
    public static List<MoveDef> moves(String key) {
        var out = new ArrayList<MoveDef>();
        for (var m : MagicKits.active().moves().values())
            if (key.equals(m.form())) out.add(m);
        out.sort(java.util.Comparator.comparing(MoveDef::id));
        return out;
    }

    /** The mage's keys, in the order collected (only keys with moves of their own). */
    public static List<ArsenalEntry> keys(MagicData d) {
        var out = new ArrayList<ArsenalEntry>();
        for (var e : ArsenalRules.shelf(MagicKits.active(), d))
            if (e.id().contains(":key_") && !moves(e.id()).isEmpty()) out.add(e);
        return out;
    }

    private static ArsenalEntry entry(MagicData d, String key) {
        for (var e : keys(d)) if (e.id().equals(key)) return e;
        return null;
    }

    // ---------------------------------------------------------------- saved choice

    private static CompoundTag saved(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(SAVE_KEY);
    }

    private static void store(ServerPlayer p, CompoundTag t) {
        PlayerStore.INSTANCE.extra(p).put(SAVE_KEY, t);
    }

    /** The picked keys, one per slot ("" = empty), at most {@link #slots}. */
    public static List<String> picked(ServerPlayer p) {
        var list = saved(p).getList("picked", Tag.TAG_STRING);
        var out = new ArrayList<String>();
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }

    private static void setPicked(ServerPlayer p, List<String> keys) {
        var t = saved(p);
        var list = new ListTag();
        for (String k : keys) list.add(StringTag.valueOf(k));
        t.put("picked", list);
        store(p, t);
    }

    public static boolean wantsOut(ServerPlayer p) {
        return saved(p).getBoolean("out");
    }

    private static void setOut(ServerPlayer p, boolean out) {
        var t = saved(p);
        t.putBoolean("out", out);
        store(p, t);
    }

    /** Game time until which this key's spirit rests after a knock-out (0 = ready). */
    public static long restingUntil(ServerPlayer p, String key) {
        return saved(p).getCompound("rest").getLong(key);
    }

    private static void rest(ServerPlayer p, String key, long until) {
        var t = saved(p);
        var r = t.getCompound("rest");
        r.putLong(key, until);
        t.put("rest", r);
        store(p, t);
    }

    // ---------------------------------------------------------------- player actions

    /**
     * Steps slot {@code slot} to the mage's next key (skipping the other slot's key). Changing a key while it is out
     * sends the old spirit home and calls the new one.
     */
    public static void cycle(ServerPlayer p, int slot) {
        var d = PlayerStore.INSTANCE.magic(p);
        int slots = slots(d);
        if (slot < 0 || slot >= slots) return;
        var keys = keys(d);
        if (keys.isEmpty()) {
            say(p, "You have no key with a spirit to call yet.");
            return;
        }
        var picked = new ArrayList<>(picked(p));
        while (picked.size() < slots) picked.add("");
        String now = picked.get(slot), other = slots > 1 ? picked.get(1 - slot) : "";
        var options = new ArrayList<String>();
        for (var k : keys) if (!k.id().equals(other)) options.add(k.id());
        if (slot == 1) options.add("");  // the second slot may stay empty
        if (options.isEmpty()) return;
        String next = options.get((options.indexOf(now) + 1) % options.size());
        picked.set(slot, next);
        setPicked(p, picked);
        if (wantsOut(p) && slot == 0) Casting.setDrawnItem(p, next);
        if (wantsOut(p)) refresh(p);
    }

    /** Calls the picked spirits out (drawing the first key), or sends them home; for tests and staff. */
    public static void toggle(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (!open(d)) {
            say(p, "Celestial spirits walk with you from Prestige I.");
            return;
        }
        if (wantsOut(p)) {
            setOut(p, false);
            dismissAll(p);
            say(p, "Your spirits return to the Spirit World.");
            return;
        }
        if (picked(p).stream().allMatch(String::isEmpty)) cycle(p, 0);
        if (picked(p).stream().allMatch(String::isEmpty)) return;
        Casting.setDrawnItem(p, picked(p).get(0));  // the first key is in hand while its spirit is out
        setOut(p, true);
        refresh(p);
    }

    /**
     * Evan (Dec 20): spirits are called in battle, not from the K menu. Drawing a key with the item key (X) opens its
     * gate and its spirit steps out to fight; drawing the next key swaps spirits (at Prestige III the last one stays
     * out beside the new one) and putting the keys away sends them home. Called from {@link Casting#swapItem}.
     */
    public static void drawn(ServerPlayer p, ArsenalEntry item) {
        var d = PlayerStore.INSTANCE.magic(p);
        boolean key = item != null && item.id().contains(":key_") && !moves(item.id()).isEmpty();
        if (!key) {
            if (wantsOut(p) || !out(p).isEmpty()) {
                setOut(p, false);
                dismissAll(p);
                say(p, "Your spirits return to the Spirit World.");
            }
            return;
        }
        if (!open(d)) return;  // the key's spells still work; its spirit walks with you from Prestige I
        var picked = new ArrayList<String>();
        picked.add(item.id());
        var before = picked(p);
        String last = before.isEmpty() ? "" : before.get(0);
        if (slots(d) > 1 && !last.isEmpty() && !last.equals(item.id()) && wantsOut(p)) picked.add(last);
        setPicked(p, picked);
        setOut(p, true);
        refresh(p);
        long rest = restingUntil(p, item.id()) - p.serverLevel().getGameTime();
        String name = item.title().replace("'s Key", "");
        if (rest > 0) say(p, name + " is resting in the Spirit World for " + (rest + 19) / 20 + " s.");
        else say(p, "Open, gate of " + name + "!");
    }

    // ---------------------------------------------------------------- server tick

    /** Every server tick from {@link Casting#tick}: keeps the right spirits out and charges their Mana. */
    public static void tick(ServerPlayer p) {
        if (p.tickCount % 10 != 0) return;
        var d = PlayerStore.INSTANCE.magic(p);
        if (wantsOut(p) && !picked(p).contains(Casting.drawnItem(p))) {
            setOut(p, false);  // the keys were put away (death, a new loadout, a command): the gates close
        }
        if (!open(d) || !wantsOut(p) || !p.isAlive() || p.isSpectator()) {
            if (OUT.containsKey(p.getUUID())) dismissAll(p);
            return;
        }
        refresh(p);
        if (p.tickCount % 20 == 0) charge(p);
    }

    /** One second of open gates: spends their Mana, and closes them (all but Leo's) when it runs dry. */
    public static void charge(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        float cost = 0;
        for (var s : out(p)) {
            var e = entry(d, s.key());
            if (e != null) cost += drain(e.rarity(), s.key());
        }
        if (cost <= 0) return;
        if (d.mana() < cost) {
            // Out of Mana: every gate but Leo's closes.
            for (var s : new ArrayList<>(out(p))) if (!isLeo(s.key())) send(p, s);
            var keepLeo = picked(p).stream().anyMatch(SpiritCompanions::isLeo);
            if (!keepLeo) setOut(p, false);
            say(p, "Your Mana ran dry and the gates closed.");
            return;
        }
        d.bleed(cost);
        PlayerStore.INSTANCE.setMagic(p, d);
    }

    /** Spawns missing spirits and sends home any that are no longer picked. */
    static void refresh(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        var want = new ArrayList<String>();
        var picked = picked(p);
        for (int i = 0; i < Math.min(slots(d), picked.size()); i++)
            if (!picked.get(i).isEmpty() && entry(d, picked.get(i)) != null) want.add(picked.get(i));
        var list = OUT.computeIfAbsent(p.getUUID(), u -> new ArrayList<>());
        list.removeIf(s -> s.isRemoved() || !s.isAlive());
        for (var s : new ArrayList<>(list)) if (!want.contains(s.key())) send(p, s);
        long now = p.serverLevel().getGameTime();
        for (String key : want) {
            if (list.stream().anyMatch(s -> s.key().equals(key))) continue;
            if (restingUntil(p, key) > now) continue;
            var s = ModRegistry.SPIRIT_COMPANION.get().create(p.serverLevel());
            if (s == null) continue;
            s.setKey(key);
            s.setOwner(p);
            var at = beside(p, list.size());
            s.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
            var hp = s.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            if (hp != null) hp.setBaseValue(maxHealth(d));
            s.setHealth(maxHealth(d));
            s.nextMove = now + 20;
            p.serverLevel().addFreshEntity(s);
            list.add(s);
            fx(p, s, "arrive");
        }
    }

    private static Vec3 beside(ServerPlayer p, int index) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : new Vec3(look.x, 0, look.z).normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x).scale(index == 0 ? 1.6 : -1.6);
        return p.position().add(side).add(flat.scale(-.6));
    }

    public static List<SpiritCompanion> out(ServerPlayer p) {
        var list = OUT.get(p.getUUID());
        if (list == null) return List.of();
        list.removeIf(s -> s.isRemoved() || !s.isAlive());
        return list;
    }

    private static void send(ServerPlayer p, SpiritCompanion s) {
        fx(p, s, "leave");
        s.discard();
        var list = OUT.get(p.getUUID());
        if (list != null) list.remove(s);
    }

    static void dismissAll(ServerPlayer p) {
        var list = OUT.remove(p.getUUID());
        if (list == null) return;
        for (var s : list) {
            if (!s.isRemoved()) fx(p, s, "leave");
            s.discard();
        }
    }

    /** A spirit's own tick (server): follow the mage, pick a target, use a move. */
    static void serverTick(SpiritCompanion s) {
        if (!(s.level() instanceof ServerLevel level) || s.isDeadOrDying()) return;
        ServerPlayer owner = s.ownerId == null ? null : level.getServer().getPlayerList().getPlayer(s.ownerId);
        if (owner == null || !owner.isAlive() || !out(owner).contains(s)) {
            s.discard();
            return;
        }
        if (owner.level() != level) {
            s.discard();  // the owner's tick calls it out again in the new dimension
            return;
        }
        double toOwner = s.distanceTo(owner);
        if (toOwner > TELEPORT) {
            var at = beside(owner, out(owner).indexOf(s));
            s.teleportTo(at.x, at.y, at.z);
            s.getNavigation().stop();
            return;
        }
        LivingEntity target = target(owner, s);
        long now = level.getGameTime();
        Role role = role(s.key());
        if (target == null) {
            if (toOwner > FOLLOW) s.getNavigation().moveTo(owner, 1.15);
            else s.getNavigation().stop();
            if (s.tickCount % 5 == 0) s.getLookControl().setLookAt(owner);
            return;
        }
        var moves = moves(s.key());
        if (moves.isEmpty()) return;
        // A guard spirit shields its mage first whenever the mage is under attack.
        boolean pressed = owner.hurtTime > 0 || owner.tickCount - owner.getLastHurtByMobTimestamp() < 40;
        MoveDef m = moves.get(Math.floorMod(s.moveTurn, moves.size()));
        if (role == Role.GUARD && pressed)
            for (var g : moves) if (g.damage() <= 0) m = g;
        double reach = Math.max(3, Math.min(12, m.range() * .8));
        double want = switch (role) {                       // where each kind of spirit likes to stand
            case MELEE, AMBUSH -> 2.0;
            case RANGED -> Math.min(reach, 7);
            case AREA -> Math.min(reach, 4.5);
            case GUARD -> 0;                                // guards stay by the mage and fight from there
        };
        double gap = s.distanceTo(target);
        s.getLookControl().setLookAt(target);
        if (role == Role.GUARD) {
            if (toOwner > 2.5) s.getNavigation().moveTo(owner, 1.25);
            else s.getNavigation().stop();
        } else if (role == Role.RANGED && gap < 3.5) {
            Vec3 away = s.position().subtract(target.position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) {
                Vec3 to = s.position().add(away.normalize().scale(4));
                s.getNavigation().moveTo(to.x, to.y, to.z, 1.3);   // keeps its distance
            }
        } else if (m.damage() > 0 && gap > want) s.getNavigation().moveTo(target, role == Role.MELEE ? 1.35 : 1.2);
        else s.getNavigation().stop();
        if (now < s.nextMove) return;
        if (role == Role.AMBUSH && m.damage() > 0 && gap > 2.5 && gap < SIGHT * 1.5) {
            // Virgo and the other ambushers slip under the ground's surface (no block is touched) and rise beside
            // the foe.
            Vec3 dir = target.position().subtract(s.position()).multiply(1, 0, 1);
            Vec3 at = dir.lengthSqr() < 1e-4 ? target.position() : target.position().subtract(dir.normalize().scale(1.3));
            fx(owner, s, "sink");
            s.teleportTo(at.x, target.getY(), at.z);
            s.getNavigation().stop();
            fx(owner, s, "rise");
            gap = s.distanceTo(target);
        }
        if (m.damage() > 0 && (gap > reach || !s.hasLineOfSight(target))) return;
        use(owner, s, m, target);
        s.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        s.moveTurn++;
        s.nextMove = now + Math.max(MIN_GAP, m.cooldownTicks() * 2);
    }

    /** How a spirit fights: what it does in battle decides where it stands. */
    public enum Role { MELEE, RANGED, AREA, GUARD, AMBUSH }

    /** Each spirit's way of fighting (Evan, Dec 20: they fight on your behalf, each as itself). */
    public static Role role(String key) {
        return switch (SpiritCompanion.spirit(key)) {
            case "leo", "taurus", "cancer", "capricorn", "ursa_minor", "perseus", "orion", "lacerta", "draco",
                 "sculptor", "fornax", "pegasus" -> Role.MELEE;
            case "sagittarius", "corvus", "caelum", "sagitta", "phoenix", "tucana", "apus", "cygnus", "lyra",
                 "andromeda" -> Role.RANGED;
            case "aquarius", "scorpio", "pisces", "hydra", "gemini", "delphinus", "triangulum", "cassiopeia" -> Role.AREA;
            case "virgo", "lepus", "ophiuchus" -> Role.AMBUSH;
            default -> Role.GUARD;  // aries, libra, plue, horologium, crux, pyxis, columba, grus, norma
        };
    }

    /** Uses one of the key's moves: a strike at the target, or a guard on the mage. */
    static void use(ServerPlayer owner, SpiritCompanion s, MoveDef m, LivingEntity target) {
        Vec3 from = s.position().add(0, 1.1, 0);
        if (m.damage() <= 0) {
            owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0, false, true));
            Casting.companionFx(owner, m, owner.position(), owner.position().add(owner.getLookAngle()), 24, 1.6);
            return;
        }
        Vec3 to = target.position().add(0, target.getBbHeight() * .5, 0);
        float dmg = (float) m.damage() * DAMAGE_SHARE;
        int ticks = Math.max(4, (int) Math.round(from.distanceTo(to) / 1.6));
        Casting.companionFx(owner, m, from, to, ticks, Math.max(1, m.radius()));
        if (m.radius() >= 2) {
            for (var e : Casting.raidArea(owner, m, to, m.radius(), x -> !friendly(s, x)))
                Casting.raidHit(owner, m, e, dmg);
        } else Casting.raidHit(owner, m, target, dmg);
    }

    /** Who the spirit fights: what its mage is fighting (last hit either way), else a monster near the mage. */
    static LivingEntity target(ServerPlayer owner, SpiritCompanion s) {
        int now = owner.tickCount;
        LivingEntity hit = owner.getLastHurtMob();
        if (fair(owner, s, hit) && now - owner.getLastHurtMobTimestamp() < 200) return hit;
        LivingEntity by = owner.getLastHurtByMob();
        if (fair(owner, s, by) && now - owner.getLastHurtByMobTimestamp() < 200) return by;
        LivingEntity best = null;
        double bestD = SIGHT * SIGHT;
        for (var e : owner.serverLevel().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(SIGHT),
                x -> x instanceof Enemy && fair(owner, s, x))) {
            double dd = e.distanceToSqr(owner);
            if (dd < bestD) { bestD = dd; best = e; }
        }
        return best;
    }

    private static boolean fair(ServerPlayer owner, SpiritCompanion s, LivingEntity e) {
        return e != null && e.isAlive() && !friendly(s, e) && e.distanceTo(owner) < SIGHT * 1.6
                && !(e instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator()));
    }

    /** The mage, the mage's own spirits and other spirits of the same mage never hurt each other. */
    static boolean friendly(SpiritCompanion s, Entity other) {
        if (other == null) return false;
        if (other == s) return true;
        if (s.ownerId != null && other.getUUID().equals(s.ownerId)) return true;
        return other instanceof SpiritCompanion o && o.ownerId != null && o.ownerId.equals(s.ownerId);
    }

    /** Knocked out: back to the Spirit World for {@link #REST_TICKS}; it comes out again on its own after that. */
    static void knockedOut(SpiritCompanion s) {
        if (!(s.level() instanceof ServerLevel level) || s.ownerId == null) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(s.ownerId);
        if (owner == null) return;
        rest(owner, s.key(), level.getGameTime() + REST_TICKS);
        var list = OUT.get(owner.getUUID());
        if (list != null) list.remove(s);
        fx(owner, s, "leave");
        var e = entry(PlayerStore.INSTANCE.magic(owner), s.key());
        say(owner, (e == null ? "Your spirit" : e.title().replace("'s Key", "")) + " was knocked out and rests for 60 s.");
    }

    private static void fx(ServerPlayer p, SpiritCompanion s, String kind) {
        var t = new CompoundTag();
        t.putString("phase", "spirit_companion");
        t.putString("kind", kind);
        t.putString("key", s.key());
        t.putDouble("x", s.getX());
        t.putDouble("y", s.getY());
        t.putDouble("z", s.getZ());
        com.arcaneguilds.core.network.ModNetwork.broadcastEffect(p.serverLevel(), s.position(), t);
    }

    private static void say(ServerPlayer p, String text) {
        if (p.connection != null) p.displayClientMessage(Component.literal(text), true);
    }

    /** Tests: forget every spirit (they are discarded with their test). */
    public static void resetForTest() {
        OUT.clear();
    }
}
