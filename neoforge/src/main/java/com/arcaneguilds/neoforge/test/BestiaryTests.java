package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.quest.Bestiary;
import com.arcaneguilds.quest.WildMobs;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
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

    @GameTest(template = "empty", batch = "bestiary")
    public static void petKillAndThreeKillsCreditOwnerAndUnlockDrops(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var other = MagicTrainingTests.survivalPlayer(h);
        var wolf = EntityType.WOLF.create(h.getLevel());
        wolf.tame(p);
        wolf.moveTo(p.position());
        h.getLevel().addFreshEntity(wolf);
        var lord = WildMobs.BANDIT.get().create(h.getLevel());
        lord.moveTo(p.position());
        h.getLevel().addFreshEntity(lord);
        PlayerStore.INSTANCE.extra(lord).putBoolean("arcaneguilds.wild_lord", true);
        lord.hurt(h.getLevel().damageSources().mobAttack(wolf), 10000);
        var afterOne = Bestiary.book(p);
        var rowOne = afterOne.getList("entries", Tag.TAG_COMPOUND).getCompound(0);
        h.assertTrue(afterOne.getInt("seen") == 1 && afterOne.getInt("bosses") == 1 && rowOne.getInt("kills") == 1,
                "Pet kill credits owner and Wild Lord count");
        h.assertTrue(rowOne.contains("hint") && !rowOne.contains("drops"), "One kill unlocks tactics only");
        h.assertTrue(Bestiary.book(other).getInt("seen") == 0, "Bystander gets no pet kill credit");
        for (int i = 0; i < 2; i++) {
            var mob = WildMobs.BANDIT.get().create(h.getLevel());
            mob.moveTo(p.position());
            h.getLevel().addFreshEntity(mob);
            mob.hurt(p.damageSources().playerAttack(p), 10000);
        }
        var afterThree = Bestiary.book(p);
        var rowThree = afterThree.getList("entries", Tag.TAG_COMPOUND).getCompound(0);
        h.assertTrue(rowThree.getInt("kills") == 3 && rowThree.contains("drops"), "Three kills unlock loot odds");
        h.assertTrue("Treasure Map 0.3%".equals(rowThree.getString("drops")), "Drop rate matches bandit loot table");
        wolf.discard();
        h.succeed();
    }
}
