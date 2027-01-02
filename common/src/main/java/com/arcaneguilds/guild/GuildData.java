package com.arcaneguilds.guild;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public class GuildData extends SavedData {
   private static final String FILE = "arcaneguilds_guilds";
   private static final Factory<GuildData> FACTORY = new Factory<>(GuildData::new, GuildData::load, null);
   /** How long an invitation can be accepted. */
   public static final int INVITE_MINUTES = 5;
   /** How long after founding a guild somebody may found the next one, in milliseconds. */
   public static final long FOUND_AGAIN = 24 * 3_600_000L;
   private int lastPort;
   private final Map<UUID, Long> founded = new HashMap<>();
   private final MagicRequests.Progress jobs = new MagicRequests.Progress();
   private final Map<String, GuildData.Guild> guilds = new LinkedHashMap<>();
   private final Map<UUID, GuildData.Guild> byPlayer = new HashMap<>();
   private final Map<UUID, Set<String>> completedRequests = new HashMap<>();

   public static GuildData get(MinecraftServer server) {
      return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
   }

   public int allocatePort(Guild guild) {
      if (guild.portId == 0) {
         guild.portId = ++lastPort;
         setDirty();
      }
      return guild.portId;
   }

   public Collection<GuildData.Guild> all() {
      return this.guilds.values();
   }

   public GuildData.Guild byName(String name) {
      return this.guilds.get(name.toLowerCase(Locale.ROOT));
   }

   public GuildData.Guild of(UUID player) {
      return this.byPlayer.get(player);
   }

   public boolean sameGuild(UUID a, UUID b) {
      GuildData.Guild g = this.byPlayer.get(a);
      return g != null && g == this.byPlayer.get(b);
   }

   public GuildData.Guild create(String name, UUID leader) {
      GuildData.Guild g = new GuildData.Guild(name, leader);
      this.guilds.put(name.toLowerCase(Locale.ROOT), g);
      this.byPlayer.put(leader, g);
      this.setDirty();
      return g;
   }

   /** Milliseconds until this player may found another guild (0 or less: now). */
   public long foundWait(UUID player) {
      return founded.getOrDefault(player, 0L) + FOUND_AGAIN - System.currentTimeMillis();
   }

   public void markFounded(UUID player) {
      founded.values().removeIf(at -> at + FOUND_AGAIN < System.currentTimeMillis());
      founded.put(player, System.currentTimeMillis());
      this.setDirty();
   }

   /** How far everybody is with today's magic jobs. */
   public MagicRequests.Progress jobs() {
      return jobs;
   }

   /** Gives a guild another name; its land and its wars go by the name too (see StaffGuilds). */
   public void rename(GuildData.Guild g, String name) {
      this.guilds.remove(g.name.toLowerCase(Locale.ROOT));
      g.name = name;
      this.guilds.put(name.toLowerCase(Locale.ROOT), g);
      this.setDirty();
   }

   public void addMember(GuildData.Guild g, UUID player) {
      g.members.add(player);
      g.invites.remove(player);
      g.door.out.remove(player);
      Joining.joined(this, player);
      this.byPlayer.put(player, g);
      this.setDirty();
   }

   public void removeMember(GuildData.Guild g, UUID player) {
      g.members.remove(player);
      this.byPlayer.remove(player);
      if (g.members.isEmpty()) {
         this.guilds.remove(g.name.toLowerCase(Locale.ROOT));
      } else if (g.leader.equals(player)) {
         g.leader = g.members.iterator().next();
      }

      this.setDirty();
   }

   public void disband(GuildData.Guild g) {
      for (UUID m : g.members) {
         this.byPlayer.remove(m);
      }

      this.guilds.remove(g.name.toLowerCase(Locale.ROOT));
      this.setDirty();
   }

   /** What a point of fame, earned with guild jobs, is worth in reputation. */
   private static final int FAME = 5;

   /** Changes the name the guild goes by: its reputation, or how feared it is while it is a dark guild. */
   public void addReputation(GuildData.Guild g, int points) {
      if (g.dark) g.infamy = Math.clamp((long) g.infamy + points, 0, 1_000_000);
      else g.reputation = Math.clamp((long) g.reputation + points, -20_000, 1_000_000);
      this.setDirty();
   }

   public void addFame(GuildData.Guild g, int amount) {
      g.fame += amount;
      addReputation(g, amount * FAME);
      this.setDirty();
   }

   /** Step 4.18: guild XP earned from completing magic guild jobs (saved alongside fame). */
   public void addGuildXp(GuildData.Guild g, long amount) {
      if (g == null || amount <= 0) return;
      g.guildXp = Math.max(0L, g.guildXp + amount);
      this.setDirty();
   }

   public void changed() {
      this.setDirty();
   }

   public boolean hasCompleted(UUID player, long day, int index) {
      Set<String> done = this.completedRequests.get(player);
      return done != null && done.contains(day + ":" + index);
   }

   public void markCompleted(UUID player, long day, int index) {
      Set<String> done = this.completedRequests.computeIfAbsent(player, k -> new HashSet<>());
      done.removeIf(s -> !s.startsWith(day + ":"));
      done.add(day + ":" + index);
      this.setDirty();
   }

   @Override
   public CompoundTag save(CompoundTag tag, Provider registries) {
      tag.putInt("last_port", lastPort);
      ListTag list = new ListTag();

      for (GuildData.Guild g : this.guilds.values()) {
         CompoundTag gt = new CompoundTag();
         gt.putString("name", g.name);
         gt.putInt("port_id", g.portId);
         gt.put("port", g.port.copy());
         gt.putUUID("leader", g.leader);
         gt.putString("color", g.color.getName());
         gt.putInt("fame", g.fame);
         gt.putLong("guild_xp", g.guildXp);
         gt.putInt("reputation", g.reputation);
         gt.put("goals", g.goals.save());
         gt.put("door", g.door.save());
         gt.putBoolean("board_given", g.boardGiven);
         gt.putBoolean("dark", g.dark);
         gt.putInt("infamy", g.infamy);
         gt.putLong("lawful_since", g.lawfulSince);
         gt.putString("mark", g.mark);
         gt.putBoolean("mark_blocked", g.markBlocked);
         ListTag perks = new ListTag();
         for (String perk : g.perks) perks.add(net.minecraft.nbt.StringTag.valueOf(perk));
         gt.put("perks", perks);
         gt.putString("welcome", g.welcome);
         gt.putString("music", g.music);
         ListTag members = new ListTag();

         for (UUID m : g.members) {
            members.add(NbtUtils.createUUID(m));
         }

         gt.put("members", members);
         list.add(gt);
      }

      tag.put("guilds", list);
      CompoundTag done = new CompoundTag();
      this.completedRequests.forEach((uuid, set) -> {
         ListTag l = new ListTag();

         for (String s : set) {
            l.add(StringTag.valueOf(s));
         }

         done.put(uuid.toString(), l);
      });
      tag.put("completed", done);
      CompoundTag f = new CompoundTag();
      founded.forEach((id, at) -> f.putLong(id.toString(), at));
      tag.put("founded", f);
      tag.put("jobs", jobs.save());
      return tag;
   }

   public static GuildData load(CompoundTag tag, Provider registries) {
      GuildData data = new GuildData();
      data.lastPort = tag.getInt("last_port");

      for (Tag t : tag.getList("guilds", 10)) {
         CompoundTag gt = (CompoundTag)t;
         GuildData.Guild g = new GuildData.Guild(gt.getString("name"), gt.getUUID("leader"));
         ChatFormatting color = ChatFormatting.getByName(gt.getString("color"));
         if (color != null) {
            g.color = color;
         }

         g.fame = gt.getInt("fame");
         g.guildXp = gt.getLong("guild_xp");
         g.reputation = gt.contains("reputation") ? gt.getInt("reputation") : g.fame * FAME;   // guilds from before start with what they earned
         g.goals.load(gt.getCompound("goals"));
         g.door.load(gt.getCompound("door"));
         g.boardGiven = gt.getBoolean("board_given");
         g.dark = gt.getBoolean("dark");
         g.infamy = gt.getInt("infamy");
         g.lawfulSince = gt.getLong("lawful_since");
         g.mark = com.arcaneguilds.magic.cosmetic.GuildMark.clean(gt.getString("mark"));
         g.markBlocked = gt.getBoolean("mark_blocked");
         for (Tag perk : gt.getList("perks", Tag.TAG_STRING)) g.perks.add(perk.getAsString());
         g.welcome = gt.getString("welcome");
         g.music = gt.getString("music");
         g.portId = gt.getInt("port_id");
         g.port = gt.getCompound("port");

         for (Tag m : gt.getList("members", 11)) {
            g.members.add(NbtUtils.loadUUID(m));
         }

         data.guilds.put(g.name.toLowerCase(Locale.ROOT), g);

         for (UUID m : g.members) {
            data.byPlayer.put(m, g);
         }
      }

      CompoundTag f = tag.getCompound("founded");
      for (String key : f.getAllKeys()) data.founded.put(UUID.fromString(key), f.getLong(key));
      data.jobs.load(tag.getCompound("jobs"));
      CompoundTag done = tag.getCompound("completed");

      for (String key : done.getAllKeys()) {
         Set<String> set = new HashSet<>();

         for (Tag s : done.getList(key, 8)) {
            set.add(s.getAsString());
         }

         data.completedRequests.put(UUID.fromString(key), set);
      }

      return data;
   }

   public static class Guild {
      /** Changed only by {@link GuildData#rename}. */
      public String name;
      public UUID leader;
      public final Set<UUID> members = new LinkedHashSet<>();
      public ChatFormatting color = ChatFormatting.LIGHT_PURPLE;
      public int fame;
      public long guildXp;
      /** What its members did together this week. */
      GuildGoals.Week goals = new GuildGoals.Week();
      /** Who may walk in, and who would like to. */
      public final Joining.Door door = new Joining.Door();
      /** What people think of the guild: its members' deeds and crimes added up (see LawRules.GuildRank). */
      public int reputation;
      /** A dark guild: outside the law, with jobs and an {@link #infamy} of its own (see com.arcaneguilds.law.Dark). */
      public boolean dark;
      public int infamy;
      /** When it found its way back to the law, in milliseconds, or 0. */
      public long lawfulSince;
      /** Whether the leader got the Quest Board that comes with a guild. */
      public boolean boardGiven;
      /** The leader's drawing (see GuildMark), or "" for the plain crest. */
      public String mark = "";
      /** Staff took the drawing away and the leader can't save a new one. */
      public boolean markBlocked;
      /** Bought in the gem shop for the whole guild, and what its leader chose (see com.arcaneguilds.gem.GuildPerks). */
      public final Set<String> perks = new LinkedHashSet<>();
      public String welcome = "", music = "";
      public int portId;
      public CompoundTag port = new CompoundTag();
      /** Who was asked to join, and until when (in milliseconds). */
      private final Map<UUID, Long> invites = new HashMap<>();

      public void invite(UUID player) {
         invites.put(player, System.currentTimeMillis() + INVITE_MINUTES * 60_000L);
      }

      public boolean invited(UUID player) {
         return invites.getOrDefault(player, 0L) > System.currentTimeMillis();
      }

      Guild(String name, UUID leader) {
         this.name = name;
         this.leader = leader;
         this.members.add(leader);
      }

      /** What its rank goes by: its reputation, or for a dark guild its infamy. */
      public int standing() {
         return dark ? infamy : reputation;
      }
   }
}
