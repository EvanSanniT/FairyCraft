package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.cosmetic.GuildMark;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Guild marks and the My Look page (Evan, Dec 24). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GuildMarkTests {
    private static final String ART = "f0".repeat(128), OTHER = "0f".repeat(128);

    static GuildData.Guild guild(ServerPlayer leader) {
        return GuildData.get(leader.server).create("Mark" + UUID.randomUUID().toString().substring(0, 8), leader.getUUID());
    }

    @GameTest(template = "empty", batch = "guild_marks")
    public static void onlyTheLeaderDrawsAndEveryMemberWearsIt(GameTestHelper h) {
        var leader = MagicTrainingTests.survivalPlayer(h);
        var member = MagicTrainingTests.survivalPlayer(h);
        var stranger = MagicTrainingTests.survivalPlayer(h);
        var data = GuildData.get(leader.server);
        var guild = guild(leader);
        try {
            data.addMember(guild, member.getUUID());
            h.assertFalse(GuildMark.save(member, ART), "A member can't draw the mark");
            h.assertFalse(GuildMark.save(stranger, ART), "Someone without a guild can't");
            h.assertFalse(GuildMark.save(leader, ART.substring(2)), "A short drawing is refused");
            h.assertFalse(GuildMark.save(leader, "zz" + ART.substring(2)), "Letters that aren't hex are refused");
            h.assertTrue(guild.mark.isEmpty(), "Nothing was saved so far");
            h.assertTrue(GuildMark.save(leader, ART), "The leader draws the mark");
            h.assertFalse(GuildMark.save(leader, OTHER), "Not twice within a few seconds");
            h.assertTrue(ART.equals(Wardrobe.look(leader).markArt()) && ART.equals(Wardrobe.look(member).drawing()), "Every member wears it");
            h.assertTrue("hidden".equals(Wardrobe.look(stranger).markSpot()), "No guild, no guild mark");

            var loaded = GuildData.load(data.save(new CompoundTag(), h.getLevel().registryAccess()), h.getLevel().registryAccess());
            h.assertTrue(ART.equals(loaded.byName(guild.name).mark), "The drawing is saved with the guild");
            data.removeMember(guild, member.getUUID());
            h.assertTrue("hidden".equals(Wardrobe.look(member).markSpot()), "The mark goes when the member leaves");
        } finally {
            data.disband(guild);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_marks")
    public static void staffTakeABadDrawingAway(GameTestHelper h) throws Exception {
        var leader = MagicTrainingTests.survivalPlayer(h);
        var data = GuildData.get(leader.server);
        var guild = guild(leader);
        try {
            guild.mark = ART;
            var dispatcher = leader.server.getCommands().getDispatcher();
            var op = leader.server.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            dispatcher.execute("guild admin mark " + guild.name + " clear", op);
            h.assertTrue(guild.mark.isEmpty() && !guild.markBlocked, "clear removes it and lets the leader draw again");
            guild.mark = ART;
            dispatcher.execute("guild admin mark " + guild.name + " block", op);
            h.assertTrue(guild.mark.isEmpty() && guild.markBlocked, "block removes it");
            h.assertFalse(GuildMark.save(leader, ART), "A blocked guild can't save a drawing");
            var loaded = GuildData.load(data.save(new CompoundTag(), h.getLevel().registryAccess()), h.getLevel().registryAccess());
            h.assertTrue(loaded.byName(guild.name).markBlocked, "The block is saved");
            dispatcher.execute("guild admin mark " + guild.name + " allow", op);
            h.assertTrue(GuildMark.save(leader, ART), "After allow the leader draws again");
            boolean refused = false;
            try {
                dispatcher.execute("guild admin mark " + guild.name + " clear", op.withPermission(0));
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                refused = true;
            }
            h.assertTrue(refused && !guild.mark.isEmpty(), "Players can't use it");
        } finally {
            data.disband(guild);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_marks")
    public static void hiddenPartsAreGoneForOthersButKept(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var guild = guild(p);
        try {
            Wardrobe.grantFromCommand(p, "all");
            Wardrobe.equip(p, "cape_scarlet_mantle");
            Wardrobe.equip(p, "outfit_alpine_parka");
            Wardrobe.equip(p, "acc_lucy_keys");
            Wardrobe.equip(p, "cheek");
            h.assertTrue(Wardrobe.placeMark(p, "2,3,-9"), "Size and nudge");
            var look = Wardrobe.look(p);
            h.assertTrue(look.markSize() == 2 && look.markDx() == 3 && look.markDy() == -GuildMark.NUDGE, "The nudge stays small");
            h.assertFalse(Wardrobe.placeMark(p, "a,b,c") || Wardrobe.placeMark(p, "1"), "Nonsense is refused");

            Wardrobe.toggleHidden(p, "cape");
            h.assertTrue(Wardrobe.look(p).cape().isEmpty() && Wardrobe.picks(p).cape().equals("cape_scarlet_mantle"), "Hidden, but still picked");
            Wardrobe.toggleHidden(p, "all");
            look = Wardrobe.look(p);
            h.assertTrue(look.cape().isEmpty() && look.outfit().isEmpty() && look.accessory().isEmpty() && look.markSpot().equals("hidden"),
                    "Hide all hides every part");
            var sent = new java.util.ArrayList<CompoundTag>();
            ModNetwork.setRankSinkForTest((v, t) -> sent.add(t));
            try {
                ModNetwork.sendRankTo(p, p);
            } finally {
                ModNetwork.setRankSinkForTest(null);
            }
            h.assertFalse(sent.getLast().toString().contains("outfit_alpine_parka"), "Others aren't even told what is hidden");
            Wardrobe.toggleHidden(p, "all");
            look = Wardrobe.look(p);
            h.assertTrue(look.cape().equals("cape_scarlet_mantle") && look.outfit().equals("outfit_alpine_parka")
                    && look.accessory().equals("acc_lucy_keys") && look.markSpot().equals("cheek"), "Show all brings it all back");

            Wardrobe.equip(p, "cape_scarlet_mantle");
            h.assertTrue(Wardrobe.picks(p).cape().isEmpty(), "A second click takes it off");
            Wardrobe.toggleHidden(p, "outfit");
            Wardrobe.equip(p, "outfit_alpine_parka");
            h.assertTrue(Wardrobe.look(p).outfit().equals("outfit_alpine_parka"), "Clicking a hidden thing shows it");
            h.assertFalse(Wardrobe.toggleHidden(p, "nonsense"), "Only real parts");
        } finally {
            GuildData.get(p.server).disband(guild);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_marks")
    public static void theArmourSwitchWorksForArmourAndCosmetics(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var gear = GearSlots.ready(p);
        String set = "arcaneguilds:guild_uniform";
        gear.setItem(Slot.CHEST.ordinal(), FairyArmourItem.stack(Slot.CHEST, set));
        h.assertTrue(GearSlots.look(p, Slot.CHEST).isEmpty(), "Armour isn't shown until asked");
        Wardrobe.toggleHidden(p, "armour");
        h.assertFalse(GearSlots.look(p, Slot.CHEST).isEmpty(), "One click shows it");
        Wardrobe.toggleHidden(p, "armour");
        h.assertTrue(GearSlots.look(p, Slot.CHEST).isEmpty(), "The next hides it");
        gear.setItem(GearSlots.COSMETIC + Slot.HEAD.ordinal(), FairyArmourItem.stack(Slot.HEAD, set));
        h.assertTrue(GearSlots.look(p, Slot.HEAD).isEmpty(), "Cosmetic pieces are hidden too");
        GearSlots.toggleShown(p, Slot.CHEST);
        h.assertFalse(GearSlots.look(p, Slot.CHEST).isEmpty() || GearSlots.look(p, Slot.HEAD).isEmpty(), "Showing one piece shows armour again");
        h.succeed();
    }

    /** Before the switches a mark was hidden by picking the place "hidden"; those players keep it hidden. */
    @GameTest(template = "empty", batch = "guild_marks")
    public static void aMarkHiddenBeforeTheUpdateStaysHidden(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var guild = guild(p);
        try {
            var equipped = new CompoundTag();
            equipped.putString("mark_spot", "hidden");
            equipped.putString("cape", "cape_scarlet_mantle");
            var tag = new CompoundTag();
            tag.put("equipped", equipped);
            com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(p).put(Wardrobe.SAVE_KEY, tag);
            h.assertTrue(Wardrobe.look(p).markSpot().equals("hidden") && Wardrobe.look(p).cape().equals("cape_scarlet_mantle"), "Still hidden");
            Wardrobe.toggleHidden(p, "mark");
            h.assertTrue(Wardrobe.look(p).markSpot().equals("right_shoulder"), "Shown again on the shoulder");
        } finally {
            GuildData.get(p.server).disband(guild);
        }
        h.succeed();
    }
}
