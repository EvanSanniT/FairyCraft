package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The lords of the wild: now and then a great beast turns up near someone in the wilds or the outer provinces, one kind
 * for each biome. Everyone within a day's walk hears of it, everyone who hurts it is paid by their share, and each of
 * them gets a treasure map. It is as strong as the mages near it, lasts as long as a story boss, and leaves when nobody
 * comes. Never in the country round the city. They come by themselves only on a dedicated server; staff call one with
 * {@code /fc wild lord}.
 */
public final class WildLords {
    private WildLords() {}

    /** Ticks from one to the next: 25 to 45 minutes. The first comes after 10 to 30. */
    static final int LEAST = 20 * 60 * 25, MORE = 20 * 60 * 20, FIRST = 20 * 60 * 10;
    /** How long one stays, and how long it waits for someone to come near. */
    static final int STAY = 20 * 60 * 20, ALONE = 20 * 60 * 4;
    /** Blocks within which players hear of it, see its health bar, and count for its strength. */
    static final int HEARD = 1000, SEEN = 90, HELP = 128;
    static final String TAG = "arcaneguilds.wild_lord";

    /** One of them: its body, its name, how much bigger than usual it is, and its colour. */
    record Lord(String biome, String mob, String name, double size, int tint) {}

    static final List<Lord> ALL = List.of(
            new Lord("hakobe_snowfields", "vulcan", "Old Frostback", 2.2, 0x9FD8FF), new Lord("worth_woodsea", "weretiger", "Dusk Stalker", 2.1, 0x6A4FA0),
            new Lord("east_forest", "goblin", "Chief Grumbletusk", 2.7, 0x6FA04F), new Lord("oshibana_woods", "rollidillo", "Ironshell", 2.1, 0xD88A3A),
            new Lord("crocus_fields", "harpy", "Queen of Petals", 2.3, 0xF29AC4), new Lord("clover_hills", "doscadon", "Thunderhoof", 1.5, 0x7FD060),
            new Lord("clover_canyonlands", "golem", "Redrock Colossus", 2.1, 0xD0603A), new Lord("desierto", "sand_beast", "King of the Dunes", 1.9, 0xE8C878),
            new Lord("ashen_wastes", "wyvern", "Cinderwing", 1.9, 0xE0482A), new Lord("lacrima_vale", "golem", "Lacrima Titan", 2.1, 0x60E0D0),
            new Lord("moonlit_glade", "weretiger", "Moonfang", 2.2, 0xB0B8FF), new Lord("tenrou_jungle", "doscadon", "Emerald Tyrant", 1.6, 0x38B048),
            new Lord("sunlit_sea", "sea_serpent", "Goldenscale", 2.2, 0xF0C840), new Lord("storm_sea", "sea_serpent", "Deepcoil", 2.4, 0x4068D0),
            new Lord("", "golem", "Wandering Colossus", 2, 0xA8A8A8));

    private static final class Hunt {
        final Lord lord;
        final Mob foe;
        final int rating;
        final long start;
        final ServerBossEvent bar;
        final Helpers helped = new Helpers();
        long near;

        Hunt(Lord lord, Mob foe, int rating, long now) {
            this.lord = lord;
            this.foe = foe;
            this.rating = rating;
            start = near = now;
            bar = new OverheadBar(foe, foe.getName(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
        }
    }

    private static @Nullable Hunt current;
    private static long nextAt = -1;

    static void init() {
        TickEvent.SERVER_POST.register(WildLords::tick);
        EntityEvent.LIVING_HURT.register((victim, source, amount) -> {
            var h = current;
            if (h != null && victim == h.foe && source.getEntity() instanceof ServerPlayer p) h.helped.hurt(p.getUUID(), Math.min(amount, victim.getHealth()));
            return EventResult.pass();
        });
        EntityEvent.LIVING_DEATH.register((victim, source) -> {
            if (current != null && victim == current.foe) beaten(source);
            return EventResult.pass();
        });
        EntityEvent.ADD.register((e, level) -> !level.isClientSide && e instanceof Mob m && PlayerStore.INSTANCE.extra(m).contains(TAG)
                && (current == null || current.foe != m) ? EventResult.interruptFalse() : EventResult.pass());      // left over from before a restart
        LifecycleEvent.SERVER_STOPPING.register(s -> {
            leave();
            nextAt = -1;
        });
    }

    static Lord of(ServerLevel level, BlockPos at) {
        var key = level.getBiome(at).unwrapKey().orElse(null);
        String name = key != null && key.location().getNamespace().equals("arcaneguilds") ? key.location().getPath() : "";
        for (var l : ALL) if (l.biome.equals(name)) return l;
        return ALL.getLast();
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        long now = server.getTickCount();
        if (current != null) {
            watch(now);
            return;
        }
        if (!server.isDedicatedServer() || server.overworld().getDifficulty() == Difficulty.PEACEFUL) return;
        var r = server.overworld().getRandom();
        if (nextAt < 0) nextAt = now + FIRST + r.nextInt(MORE);
        if (now < nextAt) return;
        nextAt = now + 20 * 60;                                              // nobody out there: look again in a minute
        var out = new ArrayList<ServerPlayer>();
        for (var p : server.overworld().players()) if (!p.isSpectator() && !p.isCreative() && WildMobs.wilds(server.overworld(), p.blockPosition())
                && p.getY() > server.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - 12) out.add(p);
        if (!out.isEmpty() && start(out.get(r.nextInt(out.size())))) nextAt = now + LEAST + r.nextInt(MORE);
    }

    /** Brings the lord of the land 40 to 65 blocks from a player. False: there is one already, or no room for it. */
    public static boolean start(ServerPlayer p) {
        if (current != null) return false;
        var level = p.serverLevel();
        var r = level.getRandom();
        for (int i = 0; i < 24; i++) {
            double turn = r.nextDouble() * Math.PI * 2, far = 40 + r.nextInt(26);
            var at = BlockPos.containing(p.getX() + Math.cos(turn) * far, p.getY(), p.getZ() + Math.sin(turn) * far);
            if (!level.isPositionEntityTicking(at) || !WildMobs.wilds(level, at)) continue;
            at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            var lord = of(level, at);
            var type = EntityType.byString("arcaneguilds:" + lord.mob).orElseThrow();
            boolean sea = lord.mob.equals("sea_serpent"), water = !level.getFluidState(at.below()).isEmpty();
            if (sea != water || com.arcaneguilds.world.Ground.building(level, at)) continue;
            if (sea) at = at.below(4);
            else if (!level.noCollision(type.getDimensions().scale((float) lord.size).makeBoundingBox(at.getBottomCenter()).deflate(.1).move(0, .6, 0))) continue;
            if (spawn(level, lord, at, p)) return true;
        }
        return false;
    }

    static boolean spawn(ServerLevel level, Lord lord, BlockPos at, ServerPlayer p) {
        int rating = WorldEvents.ratingAround(level, at, p), helpers = 0;
        for (var q : level.players()) if (!q.isSpectator() && q.blockPosition().closerThan(at, HELP)) helpers++;
        var task = new Task(TaskType.DEFEAT, "arcaneguilds:" + lord.mob, 1, "", lord.name, Role.BOSS, "", lord.size, lord.tint, "");
        var quest = new QuestCatalog.Quest("event:wild_lord", "", lord.name, "", "", "", rating, 1, List.of(), List.of(), QuestCatalog.Reward.NONE, "", "", 0, 0);
        var foe = Quests.spawnFoe(level, task, quest, p.getUUID(), at);
        if (foe == null || foe.isRemoved()) return false;
        if (lord.mob.equals("sea_serpent")) foe.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        @SuppressWarnings("unchecked") var body = (EntityType<? extends LivingEntity>) foe.getType();
        StoryFights.armWorldBoss(foe, DefaultAttributes.getSupplier(body).getBaseValue(Attributes.MAX_HEALTH), rating, Math.max(1, helpers));
        PlayerStore.INSTANCE.extra(foe).putBoolean(TAG, true);
        current = new Hunt(lord, foe, rating, level.getServer().getTickCount());
        for (var q : level.players()) if (q.blockPosition().closerThan(at, HEARD)) {
            q.sendSystemMessage(Component.literal("[The wilds] ").withStyle(ChatFormatting.DARK_GREEN).append(Component.literal(lord.name + " has been seen near "
                    + at.getX() + ", " + at.getZ() + ". Everyone who helps to defeat it is paid.").withStyle(ChatFormatting.YELLOW)));
            q.playNotifySound(SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, .5f, .6f);
        }
        return true;
    }

    private static void watch(long now) {
        var h = current;
        if (h.foe.isRemoved() || !h.foe.isAlive()) {
            leave();
            return;
        }
        h.bar.setProgress(h.foe.getHealth() / h.foe.getMaxHealth());
        for (var p : ((ServerLevel) h.foe.level()).players()) {
            boolean near = p.level() == h.foe.level() && p.distanceToSqr(h.foe) < SEEN * SEEN;
            if (near) h.bar.addPlayer(p);
            else h.bar.removePlayer(p);
            if (near && !p.isSpectator()) h.near = now;
        }
        for (var p : List.copyOf(h.bar.getPlayers())) if (p.hasDisconnected() || p.level() != h.foe.level()) h.bar.removePlayer(p);
        if (now - h.near > ALONE || now - h.start > STAY && h.foe.getTarget() == null) leave();
    }

    private static void beaten(DamageSource last) {
        var h = current;
        current = null;
        h.bar.removeAllPlayers();
        var level = (ServerLevel) h.foe.level();
        var helpers = h.helped.paid(level.getServer(), new Helpers.Kept(h.lord.name, WorldEvents.jewel(h.rating) * .8, WorldEvents.xp(h.rating)));
        ServerPlayer top = helpers.isEmpty() ? null : helpers.getFirst().player();
        for (var e : helpers) {
            var p = e.player();
            double share = e.share();
            com.arcaneguilds.guild.GuildGoals.helped(p);
            int jewel = (int) Math.round(WorldEvents.jewel(h.rating) * .8 * share);
            long xp = Math.round(WorldEvents.xp(h.rating) * share);
            com.arcaneguilds.curse.Curses.earn(p, jewel, "FairyCraft: " + h.lord.name);
            Progression.addXp(p, xp);
            com.arcaneguilds.relic.Relics.search(p, com.arcaneguilds.relic.Relic.STAR, 1);
            com.arcaneguilds.curse.Curses.search(p, com.arcaneguilds.curse.Curses.LORD);
            MapPiece.search(p, MapPiece.Part.WILD, 1);
            Quests.give(p, TreasureMap.stack());
            if (p == top) com.arcaneguilds.magic.ItemFinds.grantReward(p, WorldEvents.satchel(h.rating));
            p.sendSystemMessage(Component.literal("[The wilds] " + h.lord.name + " is beaten: +" + Jewels.amount(jewel) + ", +" + xp + " XP and a treasure map.").withStyle(ChatFormatting.GOLD));
        }
    }

    static Helpers helpersAgainst(net.minecraft.world.entity.Entity foe) {
        return current != null && current.foe == foe ? current.helped : null;
    }

    static Helpers helpersAt(ServerPlayer p) {
        return current != null && current.foe.isAlive() && current.foe.level() == p.level() && p.distanceToSqr(current.foe) < HELP * HELP ? current.helped : null;
    }

    /** It goes its way. */
    static void leave() {
        var h = current;
        current = null;
        if (h == null) return;
        h.bar.removeAllPlayers();
        if (!h.foe.isRemoved()) h.foe.remove(Entity.RemovalReason.DISCARDED);
    }

    /** For tests: the lord of a biome, at a spot. */
    public static boolean call(ServerPlayer p, String biome, BlockPos at) {
        leave();
        for (var l : ALL) if (l.biome.equals(biome)) return spawn(p.serverLevel(), l, at, p);
        return false;
    }

    /** For tests and staff. */
    public static @Nullable Mob foe() {
        return current == null ? null : current.foe;
    }

    public static void stop() {
        leave();
    }
}
