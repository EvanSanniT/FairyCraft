package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.behavior.BehaviorMath;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveShape;
import com.arcaneguilds.magic.kit.RaidDef;
import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/** Server-side pairing, execution and discovery. Intent handlers and ticks run on the server thread. */
public final class UnisonRaids {
    public static final int WINDOW = 80, RAIN_WAVES = 3, RAIN_INTERVAL = 11;
    public static final String COOLDOWN_ID = "arcaneguilds:unison_cooldown";
    private static final double AIM_TOLERANCE_SQ = 36, AIM_REACH = 24;
    private static final Map<ServerPlayer, Press> waiting = new WeakHashMap<>();
    private static final List<Cast> active = new ArrayList<>();
    private static volatile List<RaidDef> serverCatalog;

    private record Press(ServerLevel level, long tick, String school, int revision, Vec3 eye, Vec3 aim) {}
    private record Cast(ServerPlayer first, ServerPlayer second, Press a, Press b, RaidDef raid, MoveDef hit,
                        Vec3 from, Vec3 to, long tick, int wave, boolean discovered) {}

    private UnisonRaids() {}

    private static final class Bundled {
        static final List<RaidDef> RAIDS = load(null);
    }

    public static List<RaidDef> bundled() {
        return Bundled.RAIDS;
    }

    public static List<RaidDef> catalog() {
        var current = serverCatalog;
        return current == null ? bundled() : current;
    }

    static void reload(ResourceManager manager) {
        serverCatalog = load(manager);
    }

    private static List<RaidDef> load(ResourceManager manager) {
        var found = new TreeMap<String, RaidDef>();
        var errors = new ArrayList<String>();
        MagicKits.Entry decode = (id, json) -> found.put(id, RaidDef.parse(id, json));
        if (manager == null) MagicKits.readClasspath("data/arcaneguilds/magic/raids", errors, decode);
        else MagicKits.read(manager, "magic/raids", errors, decode);
        errors.forEach(error -> LogUtils.getLogger().error("FairyCraft raid: {}", error));
        return List.copyOf(found.values());
    }

    public static RaidDef match(List<RaidDef> raids, String a, String b) {
        RaidDef fallback = null;
        for (RaidDef raid : raids) {
            if (raid.generic()) fallback = raid;
            else if (raid.matches(a, b)) return raid;
        }
        return fallback;
    }

    public static void press(ServerPlayer p) {
        if (Exceeds.isCarrying(p)) {
            Casting.hintPublic(p, "You can't cast while carried.");
            return;
        }
        long now = p.server.overworld().getGameTime();
        var data = PlayerStore.INSTANCE.magic(p);
        if (!eligible(p, now)) {
            if (data.readyAt(COOLDOWN_ID) > now)
                p.displayClientMessage(Component.translatable("unison.arcaneguilds.cooling"), true);
            return;
        }
        var level = p.serverLevel();
        var current = new Press(level, now, data.schoolId(), data.revision, p.getEyePosition(), Casting.raidAim(p, AIM_REACH));
        var partner = waiting.entrySet().stream().filter(entry -> {
            var other = entry.getKey();
            var prior = entry.getValue();
            return other != p && prior.level() == level && now - prior.tick() <= WINDOW
                    && readyFor(other, prior, now) && allied(p, other)
                    && current.aim().distanceToSqr(prior.aim()) <= AIM_TOLERANCE_SQ;
        }).min(Comparator.<Map.Entry<ServerPlayer, Press>>comparingDouble(e -> current.aim().distanceToSqr(e.getValue().aim()))
                .thenComparingLong(e -> e.getValue().tick()).thenComparing(e -> e.getKey().getUUID()));
        if (partner.isPresent()) {
            var entry = partner.get();
            launch(entry.getKey(), entry.getValue(), p, current, now);
            return;
        }
        var previous = waiting.get(p);
        if (previous != null && readyFor(p, previous, now) && now - previous.tick() <= WINDOW) return;
        waiting.put(p, current);
        p.displayClientMessage(Component.translatable("unison.arcaneguilds.waiting"), true);
        level.players().stream().filter(other -> other != p && eligible(other, now) && allied(p, other)
                        && other.distanceToSqr(p) <= 54 * 54)
                .min(Comparator.comparingDouble(other -> Casting.raidAim(other, AIM_REACH).distanceToSqr(current.aim())))
                .ifPresent(other -> {
                    other.displayClientMessage(Component.translatable("unison.arcaneguilds.ready", p.getDisplayName(),
                            Component.keybind("key.arcaneguilds.unison_raid")), true);
                    other.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.PLAYERS, .8f, 1.4f);
                });
    }

    private static boolean eligible(ServerPlayer p, long now) {
        var d = PlayerStore.INSTANCE.magic(p);
        return p.isAlive() && !p.isRemoved() && !p.isSpectator() && d.hasChosen() && !PracticeArena.active(p)
                && !Casting.isPinned(p) && d.readyAt(COOLDOWN_ID) <= now;
    }

    private static boolean sameCastState(ServerPlayer p, Press press) {
        var d = PlayerStore.INSTANCE.magic(p);
        return p.isAlive() && !p.isRemoved() && !p.isSpectator() && p.serverLevel() == press.level()
                && d.revision == press.revision() && d.schoolId().equals(press.school()) && !PracticeArena.active(p);
    }

    private static boolean readyFor(ServerPlayer p, Press press, long now) {
        return sameCastState(p, press) && p.getEyePosition().distanceToSqr(press.eye()) <= AIM_REACH * AIM_REACH
                && eligible(p, now);
    }

    private static boolean allied(ServerPlayer a, ServerPlayer b) {
        return a == b || com.arcaneguilds.land.Parties.same(a, b) || a.getTeam() != null && a.getTeam() == b.getTeam()
                || GuildData.get(a.server).sameGuild(a.getUUID(), b.getUUID());
    }

    private static void launch(ServerPlayer a, Press pa, ServerPlayer b, Press pb, long now) {
        waiting.remove(a);
        waiting.remove(b);
        RaidDef raid = match(catalog(), pa.school(), pb.school());
        if (raid == null) return;
        var da = PlayerStore.INSTANCE.magic(a);
        var db = PlayerStore.INSTANCE.magic(b);
        if (da.mana() < raid.costEach() || db.mana() < raid.costEach()) {
            var message = Component.translatable("unison.arcaneguilds.mana", raid.costEach());
            a.displayClientMessage(message, true);
            b.displayClientMessage(message, true);
            return;
        }

        Vec3 from = a.getEyePosition().lerp(b.getEyePosition(), .5);
        Vec3 aim = pa.aim().lerp(pb.aim(), .5);
        Vec3 delta = aim.subtract(from);
        Vec3 end = from.add(delta.normalize().scale(Math.min(raid.range(), delta.length())));
        if ((raid.shape() == MoveShape.CONE || raid.shape() == MoveShape.LANE) && delta.lengthSqr() > 1e-6)
            end = from.add(delta.normalize().scale(raid.range()));
        Vec3 to = Casting.raidClip(a, from, end);
        if (raid.shape() == MoveShape.RAIN) to = Casting.raidFloor(a, to).add(0, .9, 0);

        da.spend(raid.costEach(), now);
        db.spend(raid.costEach(), now);
        da.holdReady(COOLDOWN_ID, now + RaidDef.COOLDOWN);
        db.holdReady(COOLDOWN_ID, now + RaidDef.COOLDOWN);
        active.add(new Cast(a, b, pa, pb, raid, raid.hitMove(), from, to, now + RaidDef.WINDUP, 0, false));
        ModNetwork.sync(a);
        ModNetwork.sync(b);
        broadcast(a, b, raid, from, to);
    }

    public static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        waiting.entrySet().removeIf(entry -> now - entry.getValue().tick() > WINDOW
                || !readyFor(entry.getKey(), entry.getValue(), now));
        if (active.isEmpty()) return;
        var due = new ArrayList<Cast>();
        active.removeIf(cast -> {
            if (cast.tick() > now) return false;
            due.add(cast);
            return true;
        });
        for (var cast : due) {
            if (!sameCastState(cast.first(), cast.a()) || !sameCastState(cast.second(), cast.b())
                    || !allied(cast.first(), cast.second())) {
                if (cast.wave() == 0) giveBack(server, cast);
                continue;
            }
            boolean landed = land(cast);
            if (landed && !cast.discovered()) found(cast);
            if (cast.raid().shape() == MoveShape.RAIN && cast.wave() + 1 < RAIN_WAVES)
                active.add(new Cast(cast.first(), cast.second(), cast.a(), cast.b(), cast.raid(), cast.hit(),
                        cast.from(), cast.to(), now + RAIN_INTERVAL, cast.wave() + 1, landed || cast.discovered()));
        }
    }

    /** One of the two fell, left or changed their magic before the spell was out: neither pays for it. */
    private static void giveBack(MinecraftServer server, Cast cast) {
        for (var id : List.of(cast.first().getUUID(), cast.second().getUUID())) {
            var p = server.getPlayerList().getPlayer(id);
            if (p == null) com.arcaneguilds.quest.WhileAway.keep(server, id, new com.arcaneguilds.quest.WhileAway.Due("", 0, 0, false, cast.raid().costEach()));
            else giveBack(p, cast.raid().costEach());
        }
    }

    /** One player's half of a raid that came to nothing. */
    public static void giveBack(ServerPlayer p, float mana) {
        var data = PlayerStore.INSTANCE.magic(p);
        data.regen(mana);
        data.release(COOLDOWN_ID);
        p.displayClientMessage(Component.translatable("unison.arcaneguilds.broken"), true);
        ModNetwork.sync(p);
    }

    private static boolean land(Cast cast) {
        var a = cast.first();
        var b = cast.second();
        var raid = cast.raid();
        var level = cast.a().level();
        Vec3 from = cast.from(), to = cast.to();
        Predicate<LivingEntity> target = e -> e != a && e != b && Casting.enemy(a, e) && Casting.enemy(b, e);
        List<LivingEntity> targets = switch (raid.shape()) {
            case LANE -> Casting.raidLane(a, from, to, raid.radius()).stream().filter(target).toList();
            case BURST, RAIN -> Casting.raidArea(a, cast.hit(), to, raid.radius(), target);
            case CONE -> {
                Vec3 direction = to.subtract(from).normalize();
                yield level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(raid.range()),
                        e -> {
                            if (!target.test(e)) return false;
                            Vec3 center = e.getBoundingBox().getCenter(), d = center.subtract(from);
                            return BehaviorMath.inCone(d.x, d.y, d.z, direction.x, direction.y, direction.z,
                                    raid.range(), RaidDef.CONE_ANGLE)
                                    && Casting.raidClip(a, from, center).distanceToSqr(center) <= .01;
                        });
            }
            default -> List.of();
        };
        float damage = (float) (raid.shape() == MoveShape.RAIN
                ? BehaviorMath.splitWaveDamage(raid.damage(), RAIN_WAVES) : raid.damage());
        boolean landed = false;
        for (LivingEntity e : CastTargets.nearest(a, RaidDef.TARGET_CAP, targets))
            landed |= Casting.raidHit(a, cast.hit(), e, damage);
        if (raid.heal() > 0) {
            for (var ally : level.getEntitiesOfClass(ServerPlayer.class, new AABB(to, to).inflate(raid.radius()),
                    p -> p.isAlive() && !p.isSpectator() && (allied(a, p) || allied(b, p))
                            && p.distanceToSqr(to) <= raid.radius() * raid.radius()
                            && Casting.raidClip(a, to, p.getEyePosition()).distanceToSqr(p.getEyePosition()) <= .01)) {
                float health = ally.getHealth();
                ally.heal((float) raid.heal());
                landed |= ally.getHealth() > health;
                com.arcaneguilds.quest.Helpers.healed(ally == a ? b : a, ally, ally.getHealth() - health);
            }
        }
        return landed;
    }

    private static void found(Cast cast) {
        String date = LocalDate.now(ZoneOffset.UTC).toString();
        discover(cast.first(), cast.raid(), cast.b().school(), date);
        discover(cast.second(), cast.raid(), cast.a().school(), date);
    }

    private static void discover(ServerPlayer mage, RaidDef raid, String school, String date) {
        var data = PlayerStore.INSTANCE.magic(mage);
        var previous = data.records();
        var next = previous.discoverRaid(raid.id(), school, date);
        if (next == previous) return;
        data.setRecords(next);
        ModNetwork.sync(mage);
    }

    public static CompoundTag discoveryTag(MagicData.Records records) {
        var tag = new CompoundTag();
        for (var id : records.raids()) {
            var entry = new CompoundTag();
            var info = records.raidDetails().get(id);
            if (info != null) {
                entry.putString("partner", info.partner());
                entry.putString("date", info.date());
            }
            tag.put(id, entry);
        }
        return tag;
    }

    public static void writeCatalog(CompoundTag tag) {
        var list = new ListTag();
        for (RaidDef raid : catalog()) if (!raid.generic()) {
            var entry = new CompoundTag();
            entry.putString("id", raid.id());
            entry.putString("title", raid.title());
            entry.putInt("tint", raid.tintA());
            list.add(entry);
        }
        tag.put("unison_raids", list);
    }

    private static void broadcast(ServerPlayer a, ServerPlayer b, RaidDef raid, Vec3 from, Vec3 to) {
        var tag = new CompoundTag();
        tag.putString("phase", "unison");
        tag.putString("raid", raid.id());
        tag.putString("title", raid.title());
        tag.putString("shape", raid.shape().name());
        tag.putInt("owner", a.getId());
        tag.putString("first", a.getDisplayName().getString());
        tag.putString("second", b.getDisplayName().getString());
        tag.putString("school_a", PlayerStore.INSTANCE.magic(a).schoolId());
        tag.putString("school_b", PlayerStore.INSTANCE.magic(b).schoolId());
        tag.putInt("tint_a", raid.tintA());
        tag.putInt("tint_b", raid.tintB());
        tag.putBoolean("generic", raid.generic());
        tag.putDouble("radius", raid.radius());
        vec(tag, "a", a.position());
        vec(tag, "b", b.position());
        vec(tag, "from", from);
        vec(tag, "to", to);
        for (var viewer : a.serverLevel().players())
            if (viewer.distanceToSqr(from) <= 64 * 64 || viewer.distanceToSqr(to) <= 64 * 64)
                ModNetwork.sendEffect(viewer, tag);
    }

    private static void vec(CompoundTag tag, String prefix, Vec3 v) {
        tag.putDouble(prefix + "x", v.x);
        tag.putDouble(prefix + "y", v.y);
        tag.putDouble(prefix + "z", v.z);
    }

    public static void reset() {
        waiting.clear();
        active.clear();
        serverCatalog = null;
    }
}
