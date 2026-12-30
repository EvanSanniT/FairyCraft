package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.Bestiary;
import com.arcaneguilds.quest.WildMobs;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class BestiaryTests {
    @GameTest(template = "empty", batch = "bestiary")
    public static void aKillDiscoversOnlyForTheHunter(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var other = MagicTrainingTests.survivalPlayer(h);
        var mob = WildMobs.BANDIT.get().create(h.getLevel());
        mob.moveTo(p.position());
        h.getLevel().addFreshEntity(mob);
        mob.hurt(p.damageSources().playerAttack(p), 10000);
        var book = Bestiary.book(p);
        var first = book.getList("entries", Tag.TAG_COMPOUND).getCompound(0);
        h.assertTrue(book.getInt("seen") == 1 && first.getInt("kills") == 1, "First kill reveals a species");
        h.assertTrue(first.contains("hint") && !first.contains("drops"), "One kill unlocks tactics only");
        h.assertTrue(Bestiary.book(other).getInt("seen") == 0, "No automatic credit for a bystander");
        h.succeed();
    }
}
