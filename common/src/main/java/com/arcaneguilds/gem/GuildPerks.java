package com.arcaneguilds.gem;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.moderation.Moderation;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.JukeboxSong;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What a guild can buy for its land: a line that greets whoever comes in, and music. Its leader chooses both. */
public final class GuildPerks {
    private GuildPerks() {}

    public static final String WELCOME = "welcome", MUSIC = "music";
    /** Minecraft's own jukebox songs that suit a guild hall. */
    static final List<String> SONGS = List.of("cat", "blocks", "chirp", "far", "mall", "mellohi", "strad", "wait", "otherside", "relic", "pigstep", "creator_music_box");
    private static final int BREAK_TICKS = 20 * 20, GREET_TICKS = 20 * 60 * 5;

    private static final class Visit {
        String guild = "", song = "";
        long songEnds, greeted = Long.MIN_VALUE / 2;
        String greetedBy = "";
    }

    private static final Map<UUID, Visit> VISITS = new HashMap<>();

    static void init() {
        TickEvent.SERVER_POST.register(GuildPerks::tick);
        PlayerEvent.PLAYER_QUIT.register(p -> VISITS.remove(p.getUUID()));
        LifecycleEvent.SERVER_STOPPED.register(s -> VISITS.clear());
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 7) return;
        long now = server.getTickCount();
        for (var p : server.getPlayerList().getPlayers()) {
            String owner = Land.claimOwner(p.level(), p.blockPosition());
            var guild = owner == null ? null : GuildData.get(server).byName(owner);
            var v = VISITS.computeIfAbsent(p.getUUID(), id -> new Visit());
            String here = guild == null ? "" : owner;
            if (!here.equals(v.guild)) {
                v.guild = here;
                if (guild != null && guild.perks.contains(WELCOME) && !guild.welcome.isEmpty() && (!here.equals(v.greetedBy) || now - v.greeted > GREET_TICKS)) {
                    v.greeted = now;
                    v.greetedBy = here;
                    p.sendSystemMessage(Component.literal("[" + guild.name + "] ").withStyle(guild.color).append(Component.literal(guild.welcome).withStyle(ChatFormatting.WHITE)));
                }
            }
            String song = guild != null && guild.perks.contains(MUSIC) ? guild.music : "";
            if (!song.equals(v.song)) {
                stop(p, v.song);
                v.song = song;
                v.songEnds = now;
            }
            if (!song.isEmpty() && now >= v.songEnds) v.songEnds = now + play(p, song) + BREAK_TICKS;
        }
    }

    private static JukeboxSong song(ServerPlayer p, String id) {
        return SONGS.contains(id) ? p.registryAccess().registryOrThrow(Registries.JUKEBOX_SONG)
                .get(ResourceKey.create(Registries.JUKEBOX_SONG, ResourceLocation.withDefaultNamespace(id))) : null;
    }

    /** Plays it to this player only, wherever they walk. Returns its length in ticks. */
    private static int play(ServerPlayer p, String id) {
        var song = song(p, id);
        if (song == null) return 0;
        p.connection.send(new ClientboundSoundEntityPacket(song.soundEvent(), SoundSource.RECORDS, p, .35f, 1, p.getRandom().nextLong()));
        return song.lengthInTicks();
    }

    private static void stop(ServerPlayer p, String id) {
        var song = song(p, id);
        if (song != null) p.connection.send(new ClientboundStopSoundPacket(song.soundEvent().value().getLocation(), SoundSource.RECORDS));
    }

    // ---- /guildhall ----

    private static int no(ServerPlayer p, String key) {
        p.sendSystemMessage(Gems.text("hall." + key).withStyle(ChatFormatting.RED));
        return 0;
    }

    static int status(ServerPlayer p) {
        var g = GuildData.get(p.server).of(p.getUUID());
        if (g == null) return no(p, "no_guild");
        p.sendSystemMessage(Gems.text("hall.title", g.name).withColor(Gems.COLOUR));
        for (String perk : List.of(WELCOME, MUSIC)) {
            String set = perk.equals(WELCOME) ? g.welcome : g.music;
            p.sendSystemMessage(Component.literal("  ").append(Component.translatable("gem.arcaneguilds.good." + perk)).append(": ")
                    .append(!g.perks.contains(perk) ? Gems.text("hall.buy") : set.isEmpty() ? Gems.text("hall.unset." + perk) : Component.literal(set)).withStyle(ChatFormatting.GRAY));
        }
        return 1;
    }

    private static GuildData.Guild leads(ServerPlayer p, String perk) {
        var g = GuildData.get(p.server).of(p.getUUID());
        if (g == null) no(p, "no_guild");
        else if (!g.leader.equals(p.getUUID())) no(p, "leader");
        else if (!g.perks.contains(perk)) no(p, "buy_first");
        else return g;
        return null;
    }

    static int welcome(ServerPlayer p, String raw) {
        var g = leads(p, WELCOME);
        if (g == null) return 0;
        if (Moderation.mute(p.server, p.getUUID()) != null) return no(p, "muted");
        g.welcome = GemRules.line(raw);
        GuildData.get(p.server).setDirty();
        com.mojang.logging.LogUtils.getLogger().info("{} set the welcome of {}: {}", p.getScoreboardName(), g.name, g.welcome);
        p.sendSystemMessage(Gems.text("hall.welcome", g.welcome).withColor(Gems.COLOUR));
        return 1;
    }

    static int music(ServerPlayer p, String song) {
        var g = leads(p, MUSIC);
        if (g == null) return 0;
        if (!song.equals("off") && !SONGS.contains(song)) return no(p, "song");
        g.music = song.equals("off") ? "" : song;
        GuildData.get(p.server).setDirty();
        p.sendSystemMessage(Gems.text(g.music.isEmpty() ? "hall.quiet" : "hall.music", song).withColor(Gems.COLOUR));
        return 1;
    }
}
