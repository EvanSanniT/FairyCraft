package com.arcaneguilds.staff;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SecondOrigin;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.magic.progress.XpCurve;
import com.arcaneguilds.quest.QuestStaff;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Test setups for the staff menu: turns a player into a ready-made test character. The real character (magic, quests,
 * armour, bag, ender chest, vanilla XP, Jewel and where they stood) is saved with the world first and comes back with
 * {@link #restore}. Trying a second setup keeps the first save, so the real character is never overwritten by a test one.
 */
public final class StaffSetups {
    private StaffSetups() {}

    public enum Setup {
        NEW("New mage", "No magic yet, empty bag, no quests done.", 1, 0),
        MID("Level 50", "Rank C, armour to match, story done up to there.", 50, 0),
        TARTAROS("Ready for the Dark Cube", "Prestige V Level 29, strong gear, story done up to the Dark Cube.", 29, 5),
        MAX("Maxed", "Prestige V Level 100, every spell and look, full Arsenal, story done.", 100, 5);

        public final String title, about;
        final int level, prestige;

        Setup(String title, String about, int level, int prestige) {
            this.title = title;
            this.about = about;
            this.level = level;
            this.prestige = prestige;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Setup find(String id) {
            for (var s : values()) if (s.id().equals(id)) return s;
            return null;
        }
    }

    /** True while a player is a test character: they claim no server firsts. */
    public static boolean testing(ServerPlayer p) {
        return p != null && p.server != null && Data.get(p.server).saved.containsKey(p.getUUID());
    }

    public static void apply(ServerPlayer p, Setup setup) {
        var data = Data.get(p.server);
        if (!data.saved.containsKey(p.getUUID())) {
            data.saved.put(p.getUUID(), save(p));
            data.setDirty();
        }
        School school = PlayerStore.INSTANCE.magic(p).school;
        stopEverything(p);
        p.getInventory().clearContent();
        var gear = GearSlots.ready(p);
        for (int i = 0; i < GearSlots.SIZE; i++) gear.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
        Quests.reset(p, null);
        // A fresh record keeps growing revisions, so foci and offers from before can't be mistaken for current ones.
        var magic = new MagicData();
        magic.revision = PlayerStore.INSTANCE.magic(p).revision + 1;
        PlayerStore.INSTANCE.setMagic(p, magic);
        if (setup != Setup.NEW) build(p, magic, setup, school == null ? School.FIRE : school);
        LoadoutRules.setBypass(p, setup != Setup.NEW);
        refresh(p);
        if (setup == Setup.NEW) ModNetwork.openChoiceScreen(p);
        else SecondOrigin.login(p);
    }

    private static void build(ServerPlayer p, MagicData d, Setup setup, School school) {
        setSchool(d, school);
        spread(d, setup.level, setup.prestige);
        var catalog = MagicKits.active();
        var def = catalog.schools().get(school.id);
        int rating = setup.prestige * 100 + setup.level;
        if (def != null) {
            boolean all = setup == Setup.MAX;
            if (def.itemsOnly()) for (var m : catalog.moves().values())
                if (all && com.arcaneguilds.magic.ItemKits.owner(catalog, m) != null) LoadoutRules.learn(catalog, d, m.id());
            for (String id : def.poolMoves())
                if (all || LoadoutRules.scrollProblem(catalog, d, MagicKits.def(id)) == null) LoadoutRules.learn(catalog, d, id);
            fillArsenal(d);
            for (var e : catalog.powerUps().entrySet())
                if (all && e.getValue().matches(school.id) && !e.getValue().unlock().eatMagic().isEmpty()
                        && !d.lost().powerups().contains(e.getKey())) d.setLost(d.lost().learnPowerUp(e.getKey()));
        }
        // The best four-piece set the character could have by now.
        MagicKits.armour().town().values().stream().filter(s -> s.rating() <= rating)
                .max(Comparator.comparingInt(ArmourCatalog.TownSet::rating).thenComparingInt(ArmourCatalog.TownSet::defense))
                .ifPresent(set -> {
                    for (var slot : ArmourCatalog.Slot.values())
                        GearSlots.ready(p).setItem(slot.ordinal(), FairyArmourItem.stack(slot, set.id()));
                });
        QuestStaff.storyUpTo(p, setup == Setup.MAX ? Integer.MAX_VALUE : setup == Setup.TARTAROS ? tartaros() : rating);
        if (setup == Setup.MAX) Wardrobe.grantFromCommand(p, "all");
    }

    private static int tartaros() {
        var c = com.arcaneguilds.quest.QuestCatalog.active().chapter("tartaros");
        return c == null ? 500 : c.rating();
    }

    /** As many of the school's items as the shelf holds, the rarest first. */
    static int fillArsenal(MagicData d) {
        var catalog = MagicKits.active();
        var def = catalog.schools().get(d.schoolId());
        if (def == null) return 0;
        int n = 0;
        for (var e : def.arsenal().stream().sorted(Comparator.comparingInt((com.arcaneguilds.magic.kit.ArsenalEntry a) ->
                -a.rarity().ordinal())).toList())
            if (com.arcaneguilds.magic.ArsenalRules.grant(catalog, d, e.id())) n++;
        return n;
    }

    static void setSchool(MagicData d, School school) {
        if (school.lostMagic) LostMagic.switchSchool(d, school);
        else d.rebind(school);
    }

    /** Level and prestige with every stat point already placed the school's usual way, with no fanfare. */
    static void spread(MagicData d, int level, int prestige) {
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, Progression.config()), prestige);
        d.recomputeAutoStats(Stats.config());
        if (prestige >= Stats.config().manualPrestige()) d.setManualStats(true, 0);
        d.clampMana();
    }

    // ------------------------------------------------------------------ saving and bringing back

    private static CompoundTag save(ServerPlayer p) {
        var t = new CompoundTag();
        t.put("magic", MagicData.CODEC.encodeStart(NbtOps.INSTANCE, PlayerStore.INSTANCE.magic(p)).getOrThrow());
        t.put("extra", PlayerStore.INSTANCE.extra(p).copy());
        t.put("bag", p.getInventory().save(new ListTag()));
        t.put("ender", p.getEnderChestInventory().createTag(p.registryAccess()));
        t.putInt("xp_level", p.experienceLevel);
        t.putInt("xp_total", p.totalExperience);
        t.putFloat("xp_bar", p.experienceProgress);
        t.putLong("jewel", Jewels.balance(p));
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX());
        t.putDouble("y", p.getY());
        t.putDouble("z", p.getZ());
        return t;
    }

    /** Brings the real character back. False when none was saved. */
    public static boolean restore(ServerPlayer p) {
        var data = Data.get(p.server);
        var t = data.saved.get(p.getUUID());
        if (t == null) return false;
        var magic = MagicData.CODEC.parse(NbtOps.INSTANCE, t.getCompound("magic")).result().orElse(null);
        if (magic == null) return false;             // keep the save: nothing was changed
        stopEverything(p);
        var dim = ResourceLocation.tryParse(t.getString("dim"));
        var level = dim == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        if (level != null) p.teleportTo(level, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), p.getYRot(), p.getXRot());
        // With Jewel Economy the money lives in its bank, not in the save: undo what the test earned or spent.
        if (Jewels.usingJewelEconomy()) {
            long change = Jewels.balance(p) - t.getLong("jewel");
            if (change > 0) Jewels.charge(p, change, "FairyCraft: test character's Jewel removed");
            else if (change < 0) Jewels.pay(p, -change, "FairyCraft: test character's Jewel returned");
        }
        var extra = PlayerStore.INSTANCE.extra(p);
        for (String key : List.copyOf(extra.getAllKeys())) extra.remove(key);
        extra.merge(t.getCompound("extra").copy());
        PlayerStore.INSTANCE.setMagic(p, magic);
        p.getInventory().load(t.getList("bag", Tag.TAG_COMPOUND));
        p.getEnderChestInventory().fromTag(t.getList("ender", Tag.TAG_COMPOUND), p.registryAccess());
        p.experienceLevel = t.getInt("xp_level");
        p.totalExperience = t.getInt("xp_total");
        p.experienceProgress = t.getFloat("xp_bar");
        p.setExperienceLevels(p.experienceLevel);
        GearSlots.load(p);
        LoadoutRules.setBypass(p, false);
        data.saved.remove(p.getUUID());
        data.setDirty();
        refresh(p);
        return true;
    }

    private static void stopEverything(ServerPlayer p) {
        PracticeArena.leave(p);
        PowerUps.stop(p, false);
        Casting.clear(p);
        p.removeAllEffects();
        if (p.isPassenger()) p.stopRiding();
        p.closeContainer();
    }

    /** Everything that follows from the saved record: attributes, foci, name tag, screen. Full health, food and Mana. */
    static void refresh(ServerPlayer p) {
        Power.syncAttributes(p);
        heal(p);
        GearSlots.onChange.accept(p);
        ModNetwork.claim(p);
        ModNetwork.sync(p);
        ModNetwork.broadcastRank(p, false);
        PlayerStore.INSTANCE.refreshName(p);
        p.inventoryMenu.broadcastFullState();
    }

    static void heal(ServerPlayer p) {
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(5);
        p.clearFire();
        var d = PlayerStore.INSTANCE.magic(p);
        d.clearCooldownsForTest();
        d.regen(d.maxMana());
    }

    static final class Data extends SavedData {
        final Map<UUID, CompoundTag> saved = new HashMap<>();
        static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_staff_tests");
        }

        static Data load(CompoundTag tag, HolderLookup.Provider lookup) {
            var d = new Data();
            for (String id : new ArrayList<>(tag.getAllKeys())) d.saved.put(UUID.fromString(id), tag.getCompound(id));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            saved.forEach((id, t) -> tag.put(id.toString(), t));
            return tag;
        }
    }
}
