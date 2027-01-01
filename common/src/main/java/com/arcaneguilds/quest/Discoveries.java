package com.arcaneguilds.quest;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.ItemFinds;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A reason to walk where no quest sends anybody: the first visit to each landmark, town and outer province pays, and so
 * do so many of them together. {@code /discoveries} lists what a mage has seen and what is still out there. Kept with
 * the quest log, once per mage.
 */
public final class Discoveries {
    private Discoveries() {}

    static final String FLAG = "seen:";
    /** Where everybody begins, and stretches of road and rail: nothing to discover there. */
    static final Set<String> KNOWN = Set.of("quest_village", "story_quarters", "training_grounds", "west_road", "oshibana_line", "east_bridge", "council_hall");
    /** What the first visit pays in Jewel. */
    static final int JEWEL = 4000;

    /** What so many places together are worth. The last one is for all of them. */
    record Prize(int places, Rarity satchel, Rarity cache, int maps, int jewel) {}

    static final List<Prize> PRIZES = List.of(new Prize(5, Rarity.UNCOMMON, null, 1, 10_000), new Prize(12, Rarity.RARE, Rarity.UNCOMMON, 1, 15_000),
            new Prize(24, Rarity.EPIC, Rarity.RARE, 2, 25_000), new Prize(36, Rarity.EPIC, Rarity.EPIC, 2, 40_000), new Prize(0, Rarity.LEGENDARY, Rarity.LEGENDARY, 3, 60_000));

    static void init() {
        TickEvent.SERVER_POST.register(Discoveries::tick);
        CommandRegistrationEvent.EVENT.register((d, access, env) -> d.register(Commands.literal("discoveries").executes(c -> {
            show(c.getSource().getPlayerOrException());
            return 1;
        })));
    }

    /** Every place there is to discover, by its id: the landmarks and towns first, then the provinces. */
    static Map<String, String> all(MinecraftServer server) {
        var known = places;
        if (known != null) return known;
        var out = new LinkedHashMap<String, String>();
        for (var e : QuestWorld.titles(server).entrySet()) if (!KNOWN.contains(e.getKey())) out.put(e.getKey(), e.getValue());
        for (var land : QuestGen.LANDS) out.put("land:" + land[0], capital(land[1]));
        return places = java.util.Collections.unmodifiableMap(out);
    }

    private static volatile Map<String, String> places;

    private static String capital(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 40 != 7) return;
        for (var p : server.getPlayerList().getPlayers()) if (!p.isSpectator() && p.isAlive() && p.level().dimension() == Level.OVERWORLD) look(p);
    }

    /** Notes where a mage is, if they were never there. */
    static void look(ServerPlayer p) {
        String site = QuestWorld.siteAt(p.serverLevel(), p.blockPosition());
        if (site != null && !KNOWN.contains(site)) seen(p, site);
        String land = land(p.serverLevel(), p.blockPosition());
        if (land != null) {
            seen(p, "land:" + land);
            BrightAtlas.survey(p, land);
        }
    }

    private static @Nullable String land(ServerLevel level, BlockPos at) {
        var biome = level.getBiome(at).unwrapKey().orElse(null);
        if (biome == null || !biome.location().getNamespace().equals("arcaneguilds")) return null;
        for (var land : QuestGen.LANDS) if (land[0].equals(biome.location().getPath())) return land[0];
        return null;
    }

    static int count(ServerPlayer p, Map<String, String> all) {
        var flags = Quests.log(p).getCompound("flags");
        return (int) all.keySet().stream().filter(k -> flags.contains(FLAG + k)).count();
    }

    /** The prize that is due when so many of all the places are seen, or null. */
    static @Nullable Prize prize(int seen, int all) {
        for (var z : PRIZES) if (seen == (z.places == 0 ? all : z.places) && (z.places == 0 || z.places < all)) return z;
        return null;
    }

    static boolean seen(ServerPlayer p, String id) {
        if (Quests.flag(p, FLAG + id)) return false;
        var all = all(p.server);
        String name = all.get(id);
        if (name == null) return false;
        var log = Quests.log(p);
        var flags = log.getCompound("flags");
        flags.putBoolean(FLAG + id, true);
        log.put("flags", flags);
        Quests.store(p, log);
        int n = count(p, all), rating = Quests.rating(p);
        int xp = Progression.addXp(p, Math.max(20, WorldEvents.xp(rating) / 4));
        Jewels.pay(p, JEWEL, "FairyCraft: discovery");
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal("Discovered, " + n + " of " + all.size()).withStyle(ChatFormatting.GRAY)));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(name).withStyle(ChatFormatting.GOLD)));
        p.playNotifySound(SoundEvents.UI_TOAST_IN, SoundSource.PLAYERS, 1, .9f);
        p.sendSystemMessage(Component.literal("Discovered: ").withStyle(ChatFormatting.GOLD).append(Component.literal(name).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" (" + n + " of " + all.size() + ")" + (xp > 0 ? " +" + xp + " XP" : "") + " +" + Jewels.amount(JEWEL)).withStyle(ChatFormatting.GRAY)));
        var z = prize(n, all.size());
        if (z != null) pay(p, z, n, all.size());
        return true;
    }

    private static void pay(ServerPlayer p, Prize z, int n, int all) {
        ItemFinds.grantReward(p, z.satchel);
        if (z.cache != null) Armour.grantReward(p, z.cache);
        var maps = new ItemStack(ModRegistry.TREASURE_MAP.get(), z.maps);
        if (!p.getInventory().add(maps)) p.drop(maps, false);
        Jewels.pay(p, z.jewel, "FairyCraft: explorer's prize");
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .8f, 1.1f);
        p.sendSystemMessage(Component.literal(n >= all ? "You have seen all of Brightmarch! " : "Explorer's prize for " + n + " places: ").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal("a satchel" + (z.cache != null ? ", an armour cache" : "") + ", " + (z.maps == 1 ? "a treasure map" : z.maps + " treasure maps") + " and " + Jewels.amount(z.jewel) + ".").withStyle(ChatFormatting.WHITE)));
    }

    private static void show(ServerPlayer p) {
        var all = all(p.server);
        var flags = Quests.log(p).getCompound("flags");
        int n = count(p, all);
        p.sendSystemMessage(Component.literal("Discoveries: " + n + " of " + all.size()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (boolean land : new boolean[]{false, true}) {
            var names = new ArrayList<MutableComponent>();
            for (var e : all.entrySet()) if (e.getKey().startsWith("land:") == land) {
                boolean seen = flags.contains(FLAG + e.getKey());
                names.add(Component.literal(e.getValue()).withStyle(seen ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
            }
            var line = Component.literal(land ? "Provinces: " : "Places: ").withStyle(ChatFormatting.YELLOW);
            for (int i = 0; i < names.size(); i++) line.append(i == 0 ? Component.empty() : Component.literal(", ").withStyle(ChatFormatting.GRAY)).append(names.get(i));
            p.sendSystemMessage(line);
        }
        PRIZES.stream().map(z -> z.places == 0 ? all.size() : z.places).filter(k -> k > n && k <= all.size()).findFirst()
                .ifPresent(k -> p.sendSystemMessage(Component.literal("The next prize waits at " + k + ".").withStyle(ChatFormatting.GRAY)));
    }
}
