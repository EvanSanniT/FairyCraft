package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.land.LandData;
import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.pet.PetData;
import com.arcaneguilds.pet.PetKind;
import com.arcaneguilds.pet.PetRules;
import com.arcaneguilds.pet.Pets;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Pets: only owned ones come out, PvP zones hide them from everyone, and names and pets are kept. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class PetTests {
    private static String out(ServerPlayer p) {
        return Pets.shown(p).getString("pet");
    }

    private static void console(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), cmd);
    }

    @GameTest(template = "empty", batch = "pet_1", timeoutTicks = 100)
    public static void onlyYourOwnPetsComeOut(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        String name = p.getGameProfile().getName();
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(0), "pet give " + name + " fox");
        h.assertFalse(Pets.owns(p.server, p.getUUID(), PetKind.FOX), "players can't give themselves pets");
        Pets.act(p, "out|fox");
        h.assertTrue(out(p).isEmpty(), "nor call one they don't have");
        console(p, "pet give " + name + " fox");
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(0), "pet out fox");
        h.assertTrue(out(p).equals("fox"), "a given pet comes when called");
        Pets.act(p, "name|§cBolt");
        h.assertTrue(Pets.shown(p).getString("name").equals("cBolt"), "no colour codes in names");
        console(p, "staff names pet " + name + " block");
        h.assertTrue(Pets.shown(p).getString("name").isEmpty() && !Pets.name(p, "Again"), "staff can take names away");
        console(p, "staff names pet " + name + " clear");
        h.assertFalse(Pets.name(p, "Again"), "clearing doesn't lift the block");
        console(p, "staff names pet " + name + " allow");
        h.assertTrue(Pets.name(p, "Again"), "and allow does");
        for (String bad : new String[]{"", "|", "out", "out|", "out|x", "name", "trick|", "trick|x", "trick|-1", "|||"}) Pets.act(p, bad);
        Pets.act(p, "name|Again");
        h.assertTrue(Pets.trick(p, p) && !Pets.trick(p, p), "one trick at a time");

        var again = PetData.load(PetData.get(p.server).save(new CompoundTag(), p.registryAccess()), p.registryAccess()).save(new CompoundTag(), p.registryAccess());
        h.assertTrue(again.toString().contains("Again"), "pets and names are saved");
        p.setGameMode(GameType.SPECTATOR);
        h.runAfterDelay(2, () -> {
            h.assertTrue(out(p).isEmpty(), "a spectator's pet gives nobody away");
            console(p, "pet take " + name + " fox");
            h.assertFalse(Pets.owns(p.server, p.getUUID(), PetKind.FOX), "taken");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "pet_2", timeoutTicks = 200)
    public static void aPvpZoneHidesItAndItComesBack(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var land = LandData.get(p.server);
        Pets.give(p.server, p.getUUID(), PetKind.CAT);
        Pets.call(p, PetKind.CAT);
        h.assertTrue(out(p).equals("cat") && !Pets.shown(p).contains("keep_out"), "out, with no zone near");
        var at = p.blockPosition();
        String dim = p.level().dimension().location().toString();
        console(p, "execute in " + dim + " run zone create pet_test pvp " + (at.getX() + 5) + " " + (at.getY() - 2) + " " + at.getZ() + " " + (at.getX() + 6) + " " + (at.getY() + 4) + " " + (at.getZ() + 1));
        h.runAfterDelay(2, () -> {
            h.assertTrue(out(p).equals("cat") && Pets.shown(p).getList("keep_out", 11).size() == 1, "still out beside a zone, which it keeps out of");
            console(p, "zone remove pet_test");
            console(p, "execute in " + dim + " run zone create pet_test pvp " + (at.getX() - 2) + " " + (at.getY() - 2) + " " + (at.getZ() - 2) + " " + (at.getX() + 2) + " " + (at.getY() + 4) + " " + (at.getZ() + 2));
        });
        h.runAfterDelay(4, () -> {
            h.assertTrue(land.zones().stream().anyMatch(z -> z.name().equals("pet_test") && z.type() == LandRules.ZoneType.PVP), "the zone is there");
            h.assertTrue(out(p).isEmpty(), "hidden from everyone in the zone");
            console(p, "zone remove pet_test");
        });
        h.runAfterDelay(4 + PetRules.BACK_TICKS / 2, () -> {
            Pets.call(p, PetKind.CAT);
            h.assertTrue(out(p).isEmpty(), "not back yet, not even when called again");
        });
        h.runAfterDelay(8 + PetRules.BACK_TICKS, () -> {
            h.assertTrue(out(p).equals("cat"), "back three seconds later");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "pet_3", timeoutTicks = 200)
    public static void aDuelHidesItFromTheCountdownOn(GameTestHelper h) {
        var a = MagicTrainingTests.survivalPlayer(h);
        var b = MagicTrainingTests.survivalPlayer(h);
        Pets.give(a.server, a.getUUID(), PetKind.OWL);
        Pets.call(a, PetKind.OWL);
        h.assertTrue(out(a).equals("owl"), "out before the duel");
        a.server.getCommands().performPrefixedCommand(a.createCommandSourceStack(), "duel " + b.getGameProfile().getName());
        b.server.getCommands().performPrefixedCommand(b.createCommandSourceStack(), "duel accept");
        h.assertTrue(com.arcaneguilds.land.Duels.inDuel(a), "the duel started");
        h.runAfterDelay(2, () -> {
            h.assertTrue(out(a).isEmpty(), "hidden during the countdown");
            a.server.getCommands().performPrefixedCommand(a.createCommandSourceStack(), "duel cancel");
            h.assertFalse(com.arcaneguilds.land.Duels.inDuel(a), "the duel is over");
        });
        h.runAfterDelay(6 + PetRules.BACK_TICKS, () -> {
            h.assertTrue(out(a).equals("owl"), "back after it");
            h.succeed();
        });
    }
}
