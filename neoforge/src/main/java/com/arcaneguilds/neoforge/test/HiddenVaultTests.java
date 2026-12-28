package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.quest.HiddenVault;
import com.arcaneguilds.quest.MapPiece;
import com.arcaneguilds.quest.StoryBattleRules;
import com.arcaneguilds.quest.StoryBattles;
import com.arcaneguilds.quest.TreasureMap;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Torn map pieces, the map they make and the vault it opens. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class HiddenVaultTests {
    private static int maps(ServerPlayer p) {
        return p.getInventory().countItem(ModRegistry.VAULT_MAP.get());
    }

    private static ServerPlayer withMap(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var map = new ItemStack(ModRegistry.VAULT_MAP.get());
        TreasureMap.mark(map, p.blockPosition());
        p.getInventory().setItem(9, map);
        return p;
    }

    @GameTest(template = "empty", batch = "vault_pieces")
    public static void fivePiecesMakeOneMap(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var parts = MapPiece.Part.values();
        for (int i = 1; i < parts.length; i++) MapPiece.find(p, parts[i]);
        MapPiece.find(p, parts[1]);
        p.setItemInHand(InteractionHand.MAIN_HAND, p.getInventory().getItem(0));
        p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(maps(p) == 0, "Four kinds aren't enough");
        MapPiece.find(p, parts[0]);
        p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(maps(p) == 1, "Five are");
        int left = 0;
        for (var part : parts) left += p.getInventory().countItem(part.item());
        h.assertTrue(left == 1, "One of each is used, the spare stays: " + left);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "vault", timeoutTicks = 12000)
    public static void aVaultOpensOnceAndPaysChestByChest(GameTestHelper h) {
        var p = withMap(h);
        long before = Jewels.balance(p);
        int slot = HiddenVault.enter(p);
        h.assertTrue(slot >= 0, "The map opens the vault");
        var story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(StoryBattles.contains(p) && HiddenVault.opened(p) == 0, "Still outside"))
                .thenExecute(() -> h.assertTrue(maps(p) == 0, "The map is spent"))
                .thenWaitUntil(() -> {
                    p.setHealth(p.getMaxHealth());
                    HiddenVault.step(p);
                    for (var foe : story.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(StoryBattleRules.originX(slot), StoryBattleRules.BASE_Y, 0)).inflate(110), Mob::isAlive)) {
                        foe.setHealth(.01f);
                        foe.invulnerableTime = 0;
                        foe.hurt(story.damageSources().playerAttack(p), 100000);
                    }
                    h.assertTrue(Wardrobe.unlockedIds(p).contains(HiddenVault.KEY), "Not empty yet: " + HiddenVault.opened(p));
                }).thenExecute(() -> {
                    h.assertTrue(HiddenVault.opened(p) == 5, "All five chests");
                    h.assertTrue(Jewels.balance(p) - before >= 70_000, "Every chest and the Keeper paid: " + (Jewels.balance(p) - before));
                    StoryBattles.end(h.getLevel().getServer(), slot);
                    h.assertTrue(maps(p) == 0 && !StoryBattles.contains(p), "Home, and the map is gone");
                }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "vault", timeoutTicks = 12000)
    public static void anUntouchedVaultGivesTheMapBackAndAFallKeepsTheLoot(GameTestHelper h) {
        var p = withMap(h);
        int slot = HiddenVault.enter(p);
        var story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
        long before = Jewels.balance(p);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(HiddenVault.opened(p) == 0, "Still outside"))
                .thenExecute(() -> {
                    StoryBattles.end(h.getLevel().getServer(), slot);
                    h.assertTrue(maps(p) == 1, "Nothing opened, so the map is back");
                    for (var s : p.getInventory().items) if (s.is(ModRegistry.VAULT_MAP.get())) TreasureMap.mark(s, p.blockPosition());
                    h.assertTrue(HiddenVault.enter(p) >= 0, "And works again");
                }).thenWaitUntil(() -> {
                    HiddenVault.step(p);
                    h.assertTrue(HiddenVault.opened(p) == 1, "The first chest is still shut");
                }).thenExecute(() -> {
                    p.setHealth(0);
                    p.die(story.damageSources().generic());
                    h.assertTrue(p.isAlive() && !StoryBattles.contains(p) && maps(p) == 0, "They wake up outside without a map");
                    h.assertTrue(Jewels.balance(p) - before == 5_000, "And keep the first chest: " + (Jewels.balance(p) - before));
                }).thenSucceed();
    }
}
