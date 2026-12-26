package com.arcaneguilds.magic;

import com.arcaneguilds.core.config.ServerSettings;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.kit.MoveShape;
import com.arcaneguilds.magic.kit.WeaponTuning.Perk;
import com.arcaneguilds.magic.progress.Mastery;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Server authority for the Arsenal's left-click weapons and their combat progress. */
public final class WeaponArts {
    private WeaponArts() {}

    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();
    private static final Map<LivingEntity, Mark> MARKS = new WeakHashMap<>();

    private static final class State {
        String lastWeapon = "", armed = "";
        long ready, lastHit = Long.MIN_VALUE / 2, swapReady;
        int combo, chamber;
    }

    record Round(ArsenalEntry entry, MoveDef move, Perk perk, Vec3 origin) {}
    private record Mark(ServerPlayer owner, ArsenalEntry entry, net.minecraft.world.level.Level level,
                        long due, float damage) {}

    public static ArsenalEntry drawn(ServerPlayer p) {
        var d = Casting.state(p);
        if (!d.hasChosen() || !ServerSettings.schoolEnabled(d.school) || p.isSpectator()
                || PracticeArena.active(p) || Casting.hasForm(p)) return null;
        var kit = MagicKits.active().schools().get(d.schoolId());
        var item = kit == null ? null : kit.arsenalEntry(Casting.drawnItem(p));
        return item != null && item.weapon() != null && d.collection().arsenal().contains(item.id()) ? item : null;
    }

    public static int level(MagicData d, String item) {
        return Mastery.level(d.collection().weaponHits().getOrDefault(item, 0));
    }

    public static double baseDamage(ArsenalEntry entry, int level) {
        return MagicKits.weapons().stats(entry, level).damage();
    }

    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    /** The input hook also serves combat integrations that supply their own click timing. */
    public static boolean swing(ServerPlayer p, ArsenalEntry entry) {
        if (entry == null || !entry.equals(drawn(p)) || !p.isAlive() || Casting.isPinned(p)) return false;
        var tuning = MagicKits.weapons();
        var kind = entry.weapon().kind();
        if (kind == ArsenalEntry.Kind.CARD && com.arcaneguilds.world.edolas.EdolasMagic.blocks(p)) return false;
        var attack = tuning.kinds().get(kind);
        var state = STATES.computeIfAbsent(p, ignored -> new State());
        var d = Casting.state(p);
        long time = now(p);
        if (time < state.ready) return false;
        if (attack.mana() > 0 && !d.spend(attack.mana(), time)) return false;
        ManaCharge.stop(p);
        var stats = tuning.stats(entry, level(d, entry.id()));
        int cooldown = ItemUpgrades.swing(p, entry.id(), stats.cooldown());
        state.ready = time + cooldown;
        float base = (float) stats.damage();
        var from = p.getEyePosition();
        double reach = stats.reach() + Armour.reach(p);
        var to = from.add(p.getLookAngle().scale(reach));
        if (kind.ranged()) {
            var rounds = chambers(entry);
            String element = rounds.isEmpty() ? "none" : rounds.get(Math.floorMod(state.chamber, rounds.size()));
            if (element.equals("none")) element = element(stats.perk());
            var move = new MoveDef("arcaneguilds:weapon_round", d.schoolId(), 0, MoveRole.SINGLE_TARGET,
                    MoveShape.BOLT, false, 0, attack.mana(), cooldown, base, reach, 0, 1,
                    List.of(), false, null, entry.title(), BehaviorDef.NONE, MoveDef.Fx.NONE, element, "magic", false);
            Casting.weaponShot(p, new Round(entry, move, stats.perk(), from), base, kind.gun() ? tuning.shotSpeed() : 1.6);
            effect(p, entry, "weapon_shot", from, to, element);
            ModNetwork.sync(p);
            return true;
        }

        int combo = state.lastWeapon.equals(entry.id()) && time - state.lastHit <= tuning.comboTimeout()
                ? state.combo + 1 : 1;
        boolean last = combo == attack.combo();
        int targetsOnFinish = attack.lastTargets();
        var armour = Armour.requipped(p);
        if (armour != null && armour.bonus() == com.arcaneguilds.magic.kit.ArmourCatalog.Bonus.HEAVENS_WHEEL)
            targetsOnFinish++;
        var targets = Casting.weaponTargets(p, from, to, last ? targetsOnFinish : 1);
        effect(p, entry, "weapon_swing", from, to, "none");
        // Give the slow weapons room to finish on time, then pay the interval back in recovery.
        if (attack.combo() > 0) {
            int gap = Math.min(cooldown, Math.max(1, tuning.comboTimeout() - 4));
            state.ready = time + (last ? cooldown + (cooldown - gap) * (attack.combo() - 1) : gap);
        }
        boolean landed = false;
        for (var target : targets) {
            boolean swapStrike = state.armed.equals(entry.id());
            float before = target.getHealth() + target.getAbsorptionAmount();
            float raw = base * (float) (last ? attack.lastMultiplier() : 1);
            if (swapStrike) raw *= (float) tuning.requipDamage();
            raw *= ItemUpgrades.weapon(p, entry.id(), target);
            raw = Armour.meleeDamage(p, last, damage(stats.perk(), target, from, reach, raw));
            if (!Casting.weaponMeleeHit(p, target, raw)) continue;
            landed = true;
            float dealt = Math.max(0, before - target.getHealth() - target.getAbsorptionAmount());
            if (swapStrike) {
                state.armed = "";
                state.swapReady = time + tuning.requipCooldown();
                p.displayClientMessage(Component.translatable("weapon.arcaneguilds.requip_strike"), true);
                effect(p, entry, "weapon_requip", target.position(), target.position(), "none");
            }
            if (last && atLeast(entry, Rarity.UNCOMMON)) {
                var aim = p.getLookAngle();
                target.knockback(tuning.finisherKnockback(), -aim.x, -aim.z);
            }
            if (last && attack.slowTicks() > 0 && target.isAlive())
                SlowBreak.slow(target, attack.slowTicks(), 0, p);
            applyPerk(p, target, stats.perk(), "none");
            landed(p, entry, target, dealt, element(stats.perk()));
        }
        if (landed) {
            state.lastHit = time;
            state.lastWeapon = entry.id();
            state.combo = last ? 0 : combo;
            ModNetwork.sync(p);
        }
        return true;
    }

    static void swapped(ServerPlayer p, ArsenalEntry previous, ArsenalEntry next) {
        drawEffect(p, drawn(p));
        var state = STATES.get(p);
        if (state == null) return;
        var tuning = MagicKits.weapons();
        long time = now(p);
        state.chamber = 0;
        state.armed = "";
        if (Casting.state(p).school == School.SWORD_MAGIC && next != null && next.weapon() != null
                && (previous == null || state.lastWeapon.equals(previous.id())) && !state.lastWeapon.isEmpty()
                && !state.lastWeapon.equals(next.id()) && time >= state.swapReady && time - state.lastHit <= tuning.requipWindow())
            state.armed = next.id();
        state.combo = 0;
        if (next != null) state.lastWeapon = "";
    }

    public static MoveDef art(ArsenalEntry entry) {
        if (entry == null || entry.weapon() == null || !atLeast(entry, Rarity.EPIC)) return null;
        String id = entry.weapon().art().isEmpty() ? MagicKits.weapons().kinds().get(entry.weapon().kind()).art()
                : entry.weapon().art();
        var move = id.isEmpty() ? null : MagicKits.def(id);
        return move != null && move.behavior().flag("item", false)
                && (ItemKits.belongsTo(move, entry.id()) || move.behavior().flag("weapon_art", false)) ? move : null;
    }

    public static List<String> chambers(ArsenalEntry entry) {
        if (entry.weapon() == null || !entry.weapon().kind().gun()) return List.of();
        var rounds = new ArrayList<>(List.of("none"));
        if (atLeast(entry, Rarity.UNCOMMON)) rounds.add("fire");
        if (atLeast(entry, Rarity.RARE)) rounds.add("ice");
        if (atLeast(entry, Rarity.EPIC)) rounds.add("lightning");
        if (atLeast(entry, Rarity.LEGENDARY)) {
            var signature = MagicKits.def(entry.weapon().signature());
            if (signature != null && ItemKits.belongsTo(signature, entry.id())) rounds.add(signature.element());
        }
        return List.copyOf(rounds);
    }

    static void cycleAmmo(ServerPlayer p) {
        var entry = drawn(p);
        if (entry == null) return;
        var rounds = chambers(entry);
        if (rounds.isEmpty()) return;
        var state = STATES.computeIfAbsent(p, ignored -> new State());
        state.chamber = (state.chamber + 1) % rounds.size();
        String element = rounds.get(state.chamber);
        p.displayClientMessage(Component.translatable("weapon.arcaneguilds.ammo",
                Component.translatableWithFallback("weapon.arcaneguilds.ammo." + element, element)), true);
        ModNetwork.sync(p);
    }

    static boolean roundHit(ServerPlayer p, Round round, LivingEntity target, float damage, float spellScale) {
        if (!Casting.enemy(p, target) || SlayerPassives.spell(p, target, round.move())) return false;
        float before = target.getHealth() + target.getAbsorptionAmount();
        String element = round.move().element();
        float raw = damage(round.perk(), target, round.origin(), round.move().range(), damage);
        float scaled = Armour.magicDamageTaken(target, element, Power.applySpellScale(spellScale, target, raw));
        if (!target.hurt(p.damageSources().indirectMagic(p, p), scaled)) return false;
        float dealt = Math.max(0, before - target.getHealth() - target.getAbsorptionAmount());
        var tuning = MagicKits.weapons();
        if (element.equals("fire") && target.isAlive()) target.igniteForTicks(tuning.fireTicks());
        if (element.equals("ice") && target.isAlive())
            SlowBreak.slow(target, tuning.iceTicks(), 0, p);
        applyPerk(p, target, round.perk(), element);
        if ((element.equals("lightning") || round.perk() == Perk.SHOCK) && dealt > 0) {
            var next = Casting.weaponArcTarget(p, target, tuning.arcRange());
            if (next != null && !SlayerPassives.spell(p, next, round.move())) {
                next.hurt(p.damageSources().indirectMagic(p, p),
                        Armour.magicDamageTaken(next, "lightning", dealt * (float) tuning.arcDamage()));
                effect(p, round.entry(), "weapon_arc", target.getBoundingBox().getCenter(),
                        next.getBoundingBox().getCenter(), "lightning");
            }
        }
        landed(p, round.entry(), target, dealt, element);
        ModNetwork.sync(p);
        return true;
    }

    private static String element(Perk perk) {
        return switch (perk) {
            case BURN -> "fire";
            case CHILL -> "ice";
            case SHOCK -> "lightning";
            case VENOM -> "poison";
            default -> "none";
        };
    }

    private static float damage(Perk perk, LivingEntity target, Vec3 origin, double reach, float amount) {
        return switch (perk) {
            case KEEN -> amount * 1.07f;
            case PIERCE -> target.getArmorValue() > 0 ? amount * 1.15f : amount;
            case DEMON -> SlayerPassives.slays(target, SlayerPassives.DEMONS) ? amount * 1.25f : amount;
            case PRECISION -> target.getBoundingBox().getCenter().distanceToSqr(origin) > reach * reach / 4
                    ? amount * 1.12f : amount;
            case BURN -> amount + Armour.magicDamageTaken(target, "fire", amount * .08f);
            default -> amount;
        };
    }

    private static void applyPerk(ServerPlayer p, LivingEntity target, Perk perk, String ammo) {
        if (!target.isAlive()) return;
        switch (perk) {
            case BURN -> {
                if (!ammo.equals("fire")) target.igniteForTicks(40);
            }
            case CHILL -> {
                if (!ammo.equals("ice")) SlowBreak.slow(target, 30, 0, p);
            }
            case SHOCK -> {
                if (!ammo.equals("lightning")) SlowBreak.slow(target, 16, 0, p);
            }
            case VENOM -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 50), p);
            case REPEL -> target.knockback(.28, p.getX() - target.getX(), p.getZ() - target.getZ());
            default -> {}
        }
    }

    static void artHit(ServerPlayer p, MoveDef move, LivingEntity target, float damage) {
        var entry = drawn(p);
        if (entry == null) return;
        if (move.equals(art(entry)) || move.id().equals(entry.weapon().signature()))
            landed(p, entry, target, damage, move.element());
    }

    private static void landed(ServerPlayer p, ArsenalEntry entry, LivingEntity target, float damage, String element) {
        var d = Casting.state(p);
        if (d.collection().arsenal().contains(entry.id())) {
            int before = level(d, entry.id());
            d.setCollection(d.collection().withWeaponHit(entry.id()));
            HolderItems.announce(p, d, entry, before);
        }
        var at = target.getBoundingBox().getCenter();
        effect(p, entry, "weapon_hit", at, at, element);
        if (atLeast(entry, Rarity.RARE) && damage > 0 && target.isAlive() && !MARKS.containsKey(target)) {
            var tuning = MagicKits.weapons();
            MARKS.put(target, new Mark(p, entry, p.level(), now(p) + tuning.markTicks(), damage * (float) tuning.markDamage()));
            var tag = packet(p, entry, "weapon_mark", at, at, element);
            tag.putInt("victim", target.getId());
            tag.putInt("ticks", tuning.markTicks());
            send(p, tag, at, at);
        }
    }

    static void tick(MinecraftServer server) {
        long time = server.overworld().getGameTime();
        if (time % 40 == 0) for (var p : server.getPlayerList().getPlayers()) {
            var entry = drawn(p);
            if (entry != null) drawEffect(p, entry);
        }
        var it = MARKS.entrySet().iterator();
        while (it.hasNext()) {
            var row = it.next();
            var target = row.getKey();
            var mark = row.getValue();
            var owner = mark.owner();
            if (owner.server != server) continue;
            if (target.isRemoved() || !target.isAlive() || !owner.isAlive() || owner.isRemoved()
                    || owner.level() != mark.level() || target.level() != mark.level()
                    || !Casting.state(owner).collection().arsenal().contains(mark.entry().id())) {
                it.remove();
                continue;
            }
            if (time < mark.due()) continue;
            it.remove();
            if (Casting.enemy(owner, target)) {
                int recovery = target.invulnerableTime;
                target.invulnerableTime = 0;
                try {
                    target.hurt(owner.damageSources().indirectMagic(owner, owner), mark.damage());
                } finally {
                    target.invulnerableTime = recovery;
                }
                var at = target.getBoundingBox().getCenter();
                effect(owner, mark.entry(), "weapon_pop", at, at, "none");
            }
        }
    }

    static void clear(ServerPlayer p) {
        if (drawn(p) != null && !p.isRemoved()) drawEffect(p, null);
        STATES.remove(p);
    }

    public static void sync(ServerPlayer p, MagicData data, CompoundTag tag) {
        var current = drawn(p);
        tag.putBoolean("weapon_drawn", current != null);
        tag.putBoolean("weapon_art", art(current) != null);
        var uses = new CompoundTag();
        data.collection().weaponHits().forEach(uses::putInt);
        tag.put("weapon_hits", uses);
        var stats = new CompoundTag();
        var tuning = MagicKits.weapons();
        for (var item : ArsenalRules.shelf(MagicKits.active(), data)) {
            if (item.weapon() == null) continue;
            var values = tuning.stats(item, level(data, item.id()));
            var row = new CompoundTag();
            row.putDouble("damage", values.damage());
            row.putDouble("rate", values.rate());
            double reach = values.reach();
            if (item.equals(current)) reach += Armour.reach(p);
            row.putDouble("reach", reach);
            row.putString("perk", values.perk().id());
            stats.put(item.id(), row);
        }
        tag.put("weapon_stats", stats);
    }

    private static boolean atLeast(ArsenalEntry entry, Rarity rarity) { return entry.rarity().ordinal() >= rarity.ordinal(); }

    static void artEffect(ServerPlayer p, MoveDef move) {
        var entry = drawn(p);
        if (entry == null || !move.equals(art(entry))) return;
        Vec3 eye = p.getEyePosition();
        effect(p, entry, "weapon_art_fx", eye, eye.add(p.getLookAngle()), move.element());
    }

    /** Dec 24: quick-drawing a gun, card or blade for one of its spells shows it in hand for the cast and briefly after. */
    static void quickDrawEffect(ServerPlayer p, MoveDef move, int ticks) {
        var owner = ItemKits.owner(MagicKits.active(), move);
        if (owner == null || owner.weapon() == null && !HolderItems.linked(MagicKits.active(), Casting.state(p))
                || MagicKits.armour().requip().containsKey(owner.id())) return;
        if (owner.id().equals(Casting.drawnItem(p))) return;
        var at = p.position();
        var tag = packet(p, owner, "weapon_draw", at, at, "none");
        tag.putInt("ticks", Math.max(1, ticks));
        tag.putString("item", owner.id());
        send(p, tag, at, at);
    }

    private static void drawEffect(ServerPlayer p, ArsenalEntry entry) {
        var at = p.position();
        effect(p, entry, entry == null ? "weapon_sheathe" : "weapon_draw", at, at, "none");
    }

    static void onRequipChanged(ServerPlayer p, boolean drawnNow) {
        drawEffect(p, drawnNow ? drawn(p) : null);
    }

    static void effect(ServerPlayer p, ArsenalEntry entry, String phase, Vec3 a, Vec3 b, String element) {
        send(p, packet(p, entry, phase, a, b, element), a, b);
    }

    private static CompoundTag packet(ServerPlayer p, ArsenalEntry entry, String phase, Vec3 a, Vec3 b, String element) {
        var tag = new CompoundTag();
        tag.putString("phase", phase);
        tag.putInt("owner", p.getId());
        if (entry != null) {
            if (entry.weapon() != null) tag.putString("kind", entry.weapon().kind().id());
            tag.putInt("tint", entry.rarity().color);
        }
        tag.putString("element", element);
        tag.putDouble("x", a.x); tag.putDouble("y", a.y); tag.putDouble("z", a.z);
        tag.putDouble("u", b.x); tag.putDouble("v", b.y); tag.putDouble("w", b.z);
        return tag;
    }

    private static void send(ServerPlayer p, CompoundTag tag, Vec3 a, Vec3 b) {
        for (var viewer : p.serverLevel().players())
            if (viewer.distanceToSqr(a) <= 64 * 64 || viewer.distanceToSqr(b) <= 64 * 64)
                ModNetwork.sendEffect(viewer, tag);
    }
}
