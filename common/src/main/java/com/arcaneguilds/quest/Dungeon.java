package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArmourUpgrades.Family;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Reward;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A dungeon to do again and again. Each visit is a private battle of {@link StoryBattles}, which builds the place, invites the
 * party, wakes the fallen outside and cleans up; the dungeon itself says what happens in there. Its battles are told apart from
 * stories and rematches by a {@code rematchLevel} below zero.
 */
interface Dungeon {
    List<Dungeon> ALL = List.of(Pandemonium.DUNGEON, SkyLabyrinth.DUNGEON, HiddenVault.DUNGEON);

    /** Its portal and arena, and its number: below zero, another one for each dungeon. */
    String place();

    int number();

    /** Why {@code p} can't go in, or null. */
    String refusal(ServerPlayer p);

    /** Shows {@code p} its page. */
    boolean open(ServerPlayer p);

    /** The mages have arrived. */
    void begin(ServerLevel level, StoryBattles.Battle b);

    void tick(ServerLevel level, StoryBattles.Battle b, long now);

    /** One of its foes was beaten. */
    void fell(StoryBattles.Battle b, LivingEntity foe);

    /** {@code p} was beaten and is about to wake up outside. */
    void down(ServerPlayer p, StoryBattles.Battle b);

    void end(ServerLevel level, StoryBattles.Battle b);

    void reset();

    /** The dungeon {@code b} is a visit to, or null for a story battle or a rematch. */
    static Dungeon of(StoryBattles.Battle b) {
        if (b.rematchLevel < 0) for (var d : ALL) if (d.number() == b.rematchLevel) return d;
        return null;
    }

    static Dungeon at(String place) {
        for (var d : ALL) if (d.place().equals(place)) return d;
        return null;
    }

    // ------------------------------------------------------------------ what they share

    static Quest quest(String place, String title, int rating) {
        return new Quest("dungeon:" + place, "", title, "", "", "", rating, 1, List.of(),
                List.of(new Task(TaskType.DEFEAT, "arcaneguilds:story_mage", 1, "", "", Role.MINION, place, 1, -1, "")), Reward.NONE, "", "", 0, 0);
    }

    static List<ServerPlayer> inside(MinecraftServer server, StoryBattles.Battle b) {
        var out = new ArrayList<ServerPlayer>();
        for (UUID id : b.inside) {
            var p = server.getPlayerList().getPlayer(id);
            if (p != null && p.isAlive()) out.add(p);
        }
        return out;
    }

    static void title(ServerPlayer p, String big, String small) {
        if (p.connection == null) return;
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 35, 12));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(small).withStyle(ChatFormatting.GRAY)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(big).withStyle(ChatFormatting.GOLD)));
    }

    /** How a dungeon foe differs from a story foe of its role; {@code blow} is told as a share of a story mage's. */
    record Foe(String body, String name, Role role, double scale, int tint, String look, String extra, String fx, double health, double blow) {}

    /** One foe of a visit, as strong as a story foe at the mage's own rating. */
    @SuppressWarnings("unchecked")
    static Mob spawn(ServerLevel level, StoryBattles.Battle b, Foe f, String place, BlockPos at) {
        var here = inside(level.getServer(), b);
        var owner = level.getServer().getPlayerList().getPlayer(b.owner);
        if (owner == null || !here.contains(owner)) owner = here.isEmpty() ? owner : here.getFirst();
        int rating = owner == null ? 1 : Quests.rating(owner);
        var random = level.getRandom();
        var task = new Task(TaskType.DEFEAT, ArcaneGuilds.MODID + ":" + f.body, 1, "", f.name, f.role, "", f.scale, f.tint, "", f.fx, false, f.look, f.extra);
        var foe = Quests.spawnFoe(level, task, quest(place, b.arena.title(), rating), owner == null ? b.owner : owner.getUUID(), at);
        if (foe == null) return null;
        foe.moveTo(at.getX() + .3 + random.nextDouble() * .4, at.getY(), at.getZ() + .3 + random.nextDouble() * .4, foe.getYRot(), 0);
        StoryFights.arm(foe, 0, rating, f.role, Math.max(1, b.members.size()));
        StoryFights.moreHealth(foe, f.health);
        foe.setHealth(foe.getMaxHealth());
        // A goblin and a toad of the same class hit as hard.
        var hit = foe.getAttribute(Attributes.ATTACK_DAMAGE);
        if (hit != null) hit.setBaseValue(hit.getBaseValue() * blow(EntityType.byString(ArcaneGuilds.MODID + ":story_mage").orElseThrow()) / blow(foe.getType()) * f.blow);
        PlayerStore.INSTANCE.extra(foe).putInt(StoryBattles.FOE_SLOT, b.slot);
        b.foeIds.add(foe.getUUID());
        if (f.role != Role.MINION) StoryBattles.bar(b, foe, f.role == Role.BOSS);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 8, .3, .6, .3, .02);
        return foe;
    }

    @SuppressWarnings("unchecked")
    private static double blow(EntityType<?> type) {
        var base = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
        return base.hasAttribute(Attributes.ATTACK_DAMAGE) ? Math.max(1, base.getBaseValue(Attributes.ATTACK_DAMAGE)) : 1;
    }

    /** Armour materials of any kind. */
    static void materials(ServerPlayer p, int basic, int core) {
        var kinds = Family.values();
        int[] basics = new int[kinds.length], cores = new int[kinds.length];
        for (int i = 0; i < basic; i++) basics[p.getRandom().nextInt(kinds.length)]++;
        for (int i = 0; i < core; i++) cores[p.getRandom().nextInt(kinds.length)]++;
        for (var f : kinds) BossFights.give(p, f, basics[f.ordinal()], cores[f.ordinal()]);
    }

    /** The best visit of the week to one dungeon on this server. */
    final class Records extends SavedData {
        private static final Factory<Records> FACTORY = new Factory<>(Records::new, Records::load, null);
        private long week;
        private int points;
        private String name = "";

        static Records of(MinecraftServer server, String place) {
            var r = server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_" + place);
            long now = Math.floorDiv(BossRematches.todayUtc() + 3, 7);  // weeks start on Mondays
            if (r.week != now) {
                r.week = now;
                r.points = 0;
                r.name = "";
                r.setDirty();
            }
            return r;
        }

        private static Records load(CompoundTag t, HolderLookup.Provider lookup) {
            var r = new Records();
            r.week = t.getLong("week");
            r.points = t.getInt("points");
            r.name = t.getString("name");
            return r;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider lookup) {
            t.putLong("week", week);
            t.putInt("points", points);
            t.putString("name", name);
            return t;
        }

        int points() {
            return points;
        }

        String name() {
            return name;
        }

        /** Keeps {@code with} if it is the best so far, and tells the server. */
        void offer(ServerPlayer p, int with, String title) {
            if (with <= points) return;
            points = with;
            name = p.getGameProfile().getName();
            setDirty();
            p.server.getPlayerList().broadcastSystemMessage(Component.literal(name + " has the best " + title + " run of the week: " + with + " points!")
                    .withStyle(ChatFormatting.GOLD), false);
        }
    }
}
