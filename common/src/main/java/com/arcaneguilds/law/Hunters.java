package com.arcaneguilds.law;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.law.LawRules.Crime;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestFoeAi;
import com.arcaneguilds.quest.QuestFoes;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.Quests;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Rune Knights the Magic Council sends after the wanted (Evan, Dec 25 2026; the idea is from GTA). They step out of a
 * circle of runes not far away, follow through warps, and wait outside the land of the mage's own guild. They never come in
 * or near the city, nor during quests, duels, town attacks and other events. Only the mage, their party and their guild can
 * fight them.
 */
public final class Hunters {
    private Hunters() {}

    /** How near and far they appear, and beyond which distance they step through the runes again. */
    static final int NEAR = 22, FAR = 34, LOST = 60;
    private static final int FIRST = 20 * 60, FIRST_MORE = 20 * 60, FOLLOW = 20 * 12;
    private static final List<String> STYLES = List.of("runes", "brawler", "holy", "wind_mail", "sniper");

    private static final class Squad {
        final List<RuneKnight> here = new ArrayList<>();
        /** How many are still to beat, whether they are here or on their way. */
        int left, stars;
        /** When the next step is due: the first arrival, following through a warp, or the next squad. */
        long at;
        boolean told, waiting;
    }

    private static final Map<UUID, Squad> SQUADS = new HashMap<>();

    static void reset() {
        SQUADS.clear();
    }

    static void quit(ServerPlayer p) {
        var s = SQUADS.get(p.getUUID());
        if (s != null) leave(s);
    }

    /** Sends them the wrong way for a while: whoever is there goes, and the next come later. */
    static void mislead(ServerPlayer p, int ticks) {
        callOff(p.getUUID());
        var s = new Squad();
        s.at = p.server.getTickCount() + ticks;
        SQUADS.put(p.getUUID(), s);
    }

    static void callOff(UUID id) {
        var s = SQUADS.remove(id);
        if (s != null) leave(s);
    }

    private static void leave(Squad s) {
        for (var k : s.here) if (!k.isRemoved()) {
            runes((ServerLevel) k.level(), k);
            k.discard();
        }
        s.here.clear();
    }

    /** The knights that are after somebody right now (tests, staff). */
    public static List<RuneKnight> after(UUID id) {
        var s = SQUADS.get(id);
        return s == null ? List.of() : List.copyOf(s.here);
    }

    /** Sends whoever is due at once (staff, tests). False when they can't come here. */
    public static boolean hurry(ServerPlayer p) {
        if (Law.stars(p) == 0 || !open(p)) return false;
        SQUADS.computeIfAbsent(p.getUUID(), k -> new Squad()).at = 0;
        step(p, p.server.getTickCount());
        return !after(p.getUUID()).isEmpty();
    }

    // ---- who may fight whom ----

    static boolean mayFight(ServerPlayer p, RuneKnight k) {
        UUID q = k.quarry();
        if (q == null || q.equals(p.getUUID()) || p.isCreative()) return true;
        var party = Parties.of(q);
        return party != null && party.members().contains(p.getUUID()) || GuildData.get(p.server).sameGuild(p.getUUID(), q);
    }

    /** Knights hurt nobody but their quarry and those at its side, and nobody else hurts them. */
    static boolean allowed(LivingEntity victim, DamageSource source) {
        if (source == null || victim.level().isClientSide) return true;
        if (source.getEntity() instanceof RuneKnight k) return victim instanceof ServerPlayer p ? mayFight(p, k) : !(victim instanceof RuneKnight);
        if (!(victim instanceof RuneKnight k)) return true;
        var p = QuestFoes.player(source.getEntity());
        if (p == null || mayFight(p, k)) return true;
        p.displayClientMessage(Component.literal("These Rune Knights are here for somebody else.").withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    // ---- where they come ----

    /** Whether the Council's officers may come for somebody where they are, and with what they are doing. */
    static boolean open(ServerPlayer p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && p.level().dimension() == Level.OVERWORLD && !(p.getRootVehicle() instanceof com.arcaneguilds.quest.RailCar)
                && !QuestWorld.calm(p.serverLevel(), p.blockPosition()) && Land.zoneType(p) == null && !Duels.inDuel(p) && !Quests.occupied(p);
    }

    /** On the land of their own guild the knights don't set foot. */
    static boolean home(ServerPlayer p) {
        String owner = Land.claimOwner(p.level(), p.blockPosition());
        return owner != null && owner.equals(Land.guildKey(GuildData.get(p.server).of(p.getUUID())));
    }

    private static @Nullable BlockPos spot(ServerPlayer p) {
        var level = p.serverLevel();
        var r = level.getRandom();
        for (int i = 0; i < 24; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = NEAR + r.nextDouble() * (FAR - NEAR) + (i > 12 ? 12 : 0);
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            var at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(at.getY() - p.getY()) > 24 || !QuestWorld.standable(level, at) || com.arcaneguilds.world.Ground.building(level, at) || QuestWorld.calm(level, at) || Land.claimOwner(level, at) != null || Land.zoneType(level, at) != null) continue;
            return at;
        }
        return null;
    }

    // ---- the hunt ----

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (var p : server.getPlayerList().getPlayers()) step(p, server.getTickCount());
    }

    private static void step(ServerPlayer p, long now) {
        int stars = Law.stars(p);
        var s = SQUADS.get(p.getUUID());
        if (stars == 0) {
            if (s != null) callOff(p.getUUID());
            return;
        }
        if (s == null) {
            SQUADS.put(p.getUUID(), s = new Squad());
            s.at = now + FIRST + p.getRandom().nextInt(FIRST_MORE);
        }
        s.here.removeIf(Entity::isRemoved);
        if (!open(p)) {                                                      // they wait until the mage is out in the open again
            if (!s.here.isEmpty()) leave(s);
            s.at = Math.max(s.at, now + FOLLOW);
            return;
        }
        if (s.here.stream().anyMatch(k -> k.level() != p.level() || k.distanceToSqr(p) > LOST * LOST)) {
            leave(s);                                                        // gone through a warp, or just faster: after them
            s.at = now + FOLLOW;
            return;
        }
        if (!s.here.isEmpty() || now < s.at) return;
        if (s.left <= 0) {
            s.left = LawRules.squad(stars);
            s.stars = stars;
            s.told = false;
        }
        send(p, s);
        if (s.here.isEmpty()) s.at = now + 100;
    }

    private static void send(ServerPlayer p, Squad s) {
        int rating = LawRules.knightRating(Quests.rating(p), s.stars);
        for (int i = 0; i < s.left; i++) {
            var at = spot(p);
            if (at == null) continue;
            boolean captain = i == s.left - 1 && s.stars >= 3;
            var k = ModRegistry.RUNE_KNIGHT.get().create(p.serverLevel());
            if (k == null) return;
            k.after(p.getUUID());
            k.setLook(captain ? "rune_knight_captain" : "rune_knight", captain ? "plumed_helm,shoulder,tabard,white_cape,glaive" : i % 3 == 1 ? "helm,shoulder,tabard,sword" : "helm,shoulder,tabard,glaive");
            k.setCustomName(Component.literal(captain ? "Rune Knight Captain" : "Rune Knight").withStyle(ChatFormatting.AQUA));
            k.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, p.getRandom().nextFloat() * 360, 0);
            var role = captain ? Role.MINIBOSS : Role.MINION;
            Quests.scale(k, rating, role);
            if (!p.serverLevel().addFreshEntity(k)) continue;
            QuestFoeAi.track(k, role, captain ? "holy" : STYLES.get(i % STYLES.size()));
            runes(p.serverLevel(), k);
            s.here.add(k);
        }
        if (s.here.isEmpty() || s.told) return;
        s.told = true;
        int n = s.here.size();
        p.sendSystemMessage(Law.red("The Magic Council has found you: " + (n == 1 ? "a Rune Knight steps" : n + " Rune Knights step") + " out of the runes nearby.").withStyle(ChatFormatting.BOLD));
        p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 24, 1.2f);
    }

    /** Circles of runes, where knights come and go. */
    private static void runes(ServerLevel level, RuneKnight k) {
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI * 2 / 28;
            level.sendParticles(ParticleTypes.ENCHANT, k.getX() + Math.cos(a) * 1.3, k.getY() + 1.1, k.getZ() + Math.sin(a) * 1.3, 2, .05, .5, .05, .1);
            level.sendParticles(ParticleTypes.END_ROD, k.getX() + Math.cos(a) * 1.3, k.getY() + .1, k.getZ() + Math.sin(a) * 1.3, 1, 0, .02, 0, .01);
        }
        level.playSound(null, k.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 1.4f, .7f);
    }

    /** What a knight does now: after its quarry, or waiting at the edge of the land of the quarry's guild. */
    static void orders(RuneKnight k) {
        var p = k.quarry() == null ? null : k.level().getPlayerByUUID(k.quarry());
        if (!(p instanceof ServerPlayer q) || !SQUADS.containsKey(k.quarry())) {
            k.discard();
            return;
        }
        if (home(q) || !q.isAlive()) {
            k.setTarget(null);
            if (Land.claimOwner(k.level(), k.blockPosition()) != null) {     // it came too far in: out again
                var away = k.position().subtract(q.position()).multiply(1, 0, 1).normalize().scale(10);
                k.getNavigation().moveTo(k.getX() + away.x, k.getY(), k.getZ() + away.z, 1.1);
            } else {
                k.getNavigation().stop();
                k.getLookControl().setLookAt(q);
            }
            var s = SQUADS.get(k.quarry());
            if (!s.waiting) {
                s.waiting = true;
                q.sendSystemMessage(Law.red("The Rune Knights don't enter your guild's land. They wait outside."));
            }
            return;
        }
        SQUADS.get(k.quarry()).waiting = false;
        var now = k.getTarget();
        if (now instanceof ServerPlayer t && t.isAlive() && mayFight(t, k) && !home(t) && t.distanceToSqr(k) < 16 * 16 && k.tickCount % 200 != 0) return;
        k.setTarget(k.getLastHurtByMob() instanceof ServerPlayer h && h != q && h.isAlive() && mayFight(h, k) && k.getRandom().nextInt(3) == 0 ? h : q);
    }

    /** One of them fell. When the last does, the mage has some peace, and a higher bounty. */
    static void beaten(RuneKnight k) {
        var s = SQUADS.get(k.quarry());
        if (s == null || !s.here.remove(k)) return;
        s.left--;
        if (s.left > 0 || !(k.level().getPlayerByUUID(k.quarry()) instanceof ServerPlayer p)) return;
        s.here.clear();
        Law.crime(p, Crime.KNIGHT, "");
        int wait = LawRules.respite(Law.stars(p));
        s.at = p.server.getTickCount() + wait;
        p.sendSystemMessage(Component.literal("The Rune Knights fall back. You have about " + wait / 1200 + " minutes before the next ones come.").withStyle(ChatFormatting.GRAY));
    }
}
