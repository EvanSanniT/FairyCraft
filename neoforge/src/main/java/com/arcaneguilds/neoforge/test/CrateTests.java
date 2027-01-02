package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.crate.CrateBlock;
import com.arcaneguilds.crate.CrateData;
import com.arcaneguilds.crate.CrateKind;
import com.arcaneguilds.crate.CrateRegistry;
import com.arcaneguilds.crate.CrateRules;
import com.arcaneguilds.crate.CrateTables;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Crates: one key buys one prize, nothing is lost or copied, and keys belong to whoever earned them. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CrateTests {
    private static final BlockPos AT = new BlockPos(1, 2, 1);

    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    private static ServerPlayer player(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.getInventory().clearContent();
        var at = h.absolutePos(AT);
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + 2.5);
        return p;
    }

    /** Puts a crate down next to the player. */
    private static BlockPos crate(GameTestHelper h, CrateKind kind) {
        h.setBlock(AT, CrateRegistry.BLOCKS.get(kind).get());
        return h.absolutePos(AT);
    }

    private static Item key(CrateKind kind) {
        return CrateRegistry.KEYS.get(kind).get();
    }

    private static Item fragment(CrateKind kind) {
        return CrateRegistry.FRAGMENTS.get(kind).get();
    }

    /** The roll that wins this prize for somebody who owns no looks. */
    private static double roll(CrateKind kind, int prize) {
        var t = CrateTables.get(kind);
        double before = 0;
        for (int i = 0; i < prize; i++) before += t.prizes().get(i).chance();
        return (before + t.prizes().get(prize).chance() / 2) / 100;
    }

    private static int first(CrateKind kind, java.util.function.Predicate<CrateRules.Prize> what) {
        var list = CrateTables.get(kind).prizes();
        for (int i = 0; i < list.size(); i++) if (what.test(list.get(i))) return i;
        throw new IllegalStateException("no such prize in " + kind);
    }

    @GameTest(template = "empty", batch = "crate_1", timeoutTicks = 100)
    public static void aKeyBuysExactlyOnePrize(GameTestHelper h) {
        h.assertTrue(CrateTables.problems().isEmpty(), "every crate's file is fine: " + CrateTables.problems());
        var p = player(h);
        var pos = crate(h, CrateKind.RARE);
        int prize = first(CrateKind.RARE, r -> r.item().equals("minecraft:diamond"));
        h.assertTrue(Crates.open(p, CrateKind.RARE, pos, roll(CrateKind.RARE, prize)) == -2, "no key, no prize");
        Crates.giveKeys(p.server, p.getUUID(), CrateKind.RARE, 2);
        h.assertTrue(Crates.open(p, CrateKind.RARE, pos, roll(CrateKind.RARE, prize)) == prize, "the roll picks the prize");
        int won = p.getInventory().countItem(Items.DIAMOND);
        h.assertTrue(won == CrateTables.get(CrateKind.RARE).prizes().get(prize).count() && Crates.keys(p, CrateKind.RARE) == 1, "one key for the diamonds");
        h.assertTrue(Crates.open(p, CrateKind.RARE, pos, 0) == -2 && Crates.keys(p, CrateKind.RARE) == 1, "a second press while it plays does nothing");
        Crates.act(p, "skip");
        long before = Jewels.balance(p.server, p.getUUID());
        int money = first(CrateKind.RARE, CrateRules.Prize::jewel);
        h.assertTrue(Crates.open(p, CrateKind.RARE, pos, roll(CrateKind.RARE, money)) == money, "after skipping, the next one opens");
        h.assertTrue(Jewels.balance(p.server, p.getUUID()) == before + CrateTables.get(CrateKind.RARE).prizes().get(money).count(), "Jewel goes to the bank");
        h.assertTrue(CrateData.get(p.server).log(p.getUUID()).size() == 2, "both are in the log");
        h.succeed();
    }

    /** Brad (Jan 2 2027): three at once, for three keys. */
    @GameTest(template = "empty", batch = "crate_1b", timeoutTicks = 100)
    public static void threeAtOnceTakeExactlyThreeKeys(GameTestHelper h) {
        var p = player(h);
        var pos = crate(h, CrateKind.RARE);
        int gems = first(CrateKind.RARE, r -> r.item().equals("minecraft:diamond")), money = first(CrateKind.RARE, CrateRules.Prize::jewel);
        double[] rolls = {roll(CrateKind.RARE, gems), roll(CrateKind.RARE, money), roll(CrateKind.RARE, gems)};
        Crates.giveKeys(p.server, p.getUUID(), CrateKind.RARE, 2);
        h.assertTrue(Crates.open(p, CrateKind.RARE, pos, rolls).length == 0 && Crates.keys(p, CrateKind.RARE) == 2, "two keys aren't enough, and stay");
        Crates.giveKeys(p.server, p.getUUID(), CrateKind.RARE, 3);
        long before = Jewels.balance(p.server, p.getUUID());
        int[] won = Crates.open(p, CrateKind.RARE, pos, rolls);
        var table = CrateTables.get(CrateKind.RARE).prizes();
        h.assertTrue(java.util.Arrays.equals(won, new int[]{gems, money, gems}), "each roll picks its own prize");
        h.assertTrue(Crates.keys(p, CrateKind.RARE) == 2, "three keys are gone, not more");
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 2 * table.get(gems).count()
                && Jewels.balance(p.server, p.getUUID()) == before + table.get(money).count(), "and all three prizes are there");
        h.assertTrue(CrateData.get(p.server).log(p.getUUID()).size() == 3, "each is in the log");
        h.assertTrue(Crates.open(p, CrateKind.RARE, pos, 0) == -2, "and the next waits until it has played");
        Crates.act(p, "skip");
        for (String bad : new String[]{"|4", "|0", "|-3", "|x", "|", "|3|3"}) Crates.act(p, "open|rare|" + pos.asLong() + bad);
        h.assertTrue(Crates.keys(p, CrateKind.RARE) == 2, "nobody asks for another number");
        Crates.act(p, "open|rare|" + pos.asLong() + "|3");
        h.assertTrue(Crates.keys(p, CrateKind.RARE) == 2, "the button needs three keys too");
        Crates.giveKeys(p.server, p.getUUID(), CrateKind.RARE, 1);
        Crates.act(p, "open|rare|" + pos.asLong() + "|3");
        // a prize can itself be a key, but never of this crate
        h.assertTrue(Crates.keys(p, CrateKind.RARE) == 0, "and takes them");
        Crates.act(p, "skip");

        var trunk = crate(h, CrateKind.COSMETIC);
        Crates.giveKeys(p.server, p.getUUID(), CrateKind.COSMETIC, 3);
        int[] looks = Crates.open(p, CrateKind.COSMETIC, trunk, new double[]{0, 0, 0});
        h.assertTrue(looks.length == 3 && looks[0] != looks[1] && looks[1] != looks[2] && looks[0] != looks[2], "the trunk repeats no look among the three");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "crate_2", timeoutTicks = 100)
    public static void onlyAtTheRightCrateAndOnlyWithYourOwnKey(GameTestHelper h) {
        var p = player(h);
        var other = player(h);
        var pos = crate(h, CrateKind.EPIC);
        p.getInventory().add(Crates.key(CrateKind.EPIC, other.getUUID(), 1));
        h.assertTrue(Crates.keys(p, CrateKind.EPIC) == 0 && Crates.open(p, CrateKind.EPIC, pos, 0) == -2, "somebody else's key doesn't fit");
        h.assertTrue(p.getInventory().countItem(key(CrateKind.EPIC)) == 1, "and isn't taken");
        Crates.giveKeys(p.server, p.getUUID(), CrateKind.RARE, 1);
        h.assertTrue(Crates.open(p, CrateKind.RARE, pos, 0) == -2, "nor does another crate's");
        Crates.giveKeys(p.server, p.getUUID(), CrateKind.EPIC, 1);
        h.assertTrue(Crates.open(p, CrateKind.EPIC, pos.above(40), 0) == -2, "there has to be a crate");
        p.moveTo(p.getX() + 30, p.getY(), p.getZ());
        h.assertTrue(Crates.open(p, CrateKind.EPIC, pos, 0) == -2, "and close by");
        p.moveTo(p.getX() - 30, p.getY(), p.getZ());
        p.setGameMode(GameType.SPECTATOR);
        h.assertTrue(Crates.open(p, CrateKind.EPIC, pos, 0) == -2, "ghosts can't open it");
        p.setGameMode(GameType.SURVIVAL);
        for (String bad : new String[]{"", "open", "open|epic", "open|nope|1", "open|epic|x", "|||"}) Crates.act(p, bad);
        h.assertTrue(Crates.keys(p, CrateKind.EPIC) == 1, "none of that cost the key");
        Crates.act(p, "open|epic|" + pos.asLong());
        h.assertTrue(Crates.keys(p, CrateKind.EPIC) == 0, "the page's button opens it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "crate_3", timeoutTicks = 100)
    public static void aFullInventoryWaitsAndSurvivesASave(GameTestHelper h) {
        var p = player(h);
        var pos = crate(h, CrateKind.RARE);
        Crates.giveKeys(p.server, p.getUUID(), CrateKind.RARE, 2);
        for (int i = 0; i < p.getInventory().items.size(); i++)
            if (p.getInventory().items.get(i).isEmpty()) p.getInventory().items.set(i, new ItemStack(Items.DIRT, 64));
        p.getInventory().offhand.set(0, new ItemStack(Items.DIRT, 64));
        int prize = first(CrateKind.RARE, r -> r.item().equals("minecraft:diamond")), n = CrateTables.get(CrateKind.RARE).prizes().get(prize).count();
        Crates.open(p, CrateKind.RARE, pos, roll(CrateKind.RARE, prize));
        var data = CrateData.get(p.server);
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 0 && data.waiting(p.getUUID()).stream().mapToInt(ItemStack::getCount).sum() == n, "the prize waits");
        h.assertTrue(Crates.claim(p) == 0 && data.waiting(p.getUUID()).size() == 1, "claiming with full bags loses nothing");

        var registries = p.server.registryAccess();
        var tag = data.save(new CompoundTag(), registries);
        var odd = new CompoundTag();
        odd.putString("id", "gone_mod:thing");
        odd.putInt("count", 2);
        for (var e : tag.getList("people", 10)) if (((CompoundTag) e).getUUID("id").equals(p.getUUID())) ((CompoundTag) e).getList("waiting", 10).add(odd);
        var again = CrateData.load(tag, registries);
        h.assertTrue(again.waiting(p.getUUID()).size() == 1 && again.waiting(p.getUUID()).getFirst().is(Items.DIAMOND), "it is still there after a restart");
        h.assertTrue(again.log(p.getUUID()).equals(data.log(p.getUUID())), "with the log");
        h.assertTrue(again.save(new CompoundTag(), registries).toString().contains("gone_mod:thing"), "an item of a missing mod is kept as it was");
        h.assertTrue(CrateData.load(new CompoundTag(), registries).waiting(p.getUUID()).isEmpty(), "a world without the file starts empty");

        p.getInventory().items.set(5, ItemStack.EMPTY);
        h.assertTrue(Crates.claim(p) == n && data.waiting(p.getUUID()).isEmpty() && p.getInventory().countItem(Items.DIAMOND) == n, "with room, it arrives once");
        h.assertTrue(Crates.claim(p) == 0, "and only once");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "crate_4", timeoutTicks = 100)
    public static void twelveFragmentsMakeAKey(GameTestHelper h) {
        var p = player(h);
        for (var kind : CrateKind.values()) {
            if (!kind.fragments) {
                Crates.giveFragments(p.server, p.getUUID(), kind, 5, false);
                h.assertTrue(p.getInventory().isEmpty(), kind.title + " has no fragments");
                continue;
            }
            p.getInventory().clearContent();
            Crates.giveFragments(p.server, p.getUUID(), kind, 11, false);
            h.assertFalse(Crates.join(p, kind), "eleven aren't enough");
            h.assertTrue(Crates.fragments(p, kind) == 11, "and stay");
            Crates.giveFragments(p.server, p.getUUID(), kind, 2, false);
            h.assertTrue(p.getInventory().countItem(fragment(kind)) == 13, "fragments stack");
            h.assertTrue(Crates.join(p, kind), "twelve are");
            h.assertTrue(Crates.fragments(p, kind) == 1 && Crates.keys(p, kind) == 1, "one left over, and one key");
            h.assertTrue(p.getUUID().equals(Crates.owner(p.getInventory().items.stream().filter(s -> s.is(key(kind))).findFirst().orElseThrow())), "locked to its maker");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "crate_5", timeoutTicks = 100)
    public static void monstersDropFragmentsAndWeeklyRewardsPayOnce(GameTestHelper h) {
        var p = player(h);
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        h.assertTrue(Crates.hunted(p, zombie, CrateRules.Foe.MONSTER, 1, () -> .5) == 0, "an ordinary roll drops nothing");
        h.assertTrue(Crates.hunted(p, zombie, CrateRules.Foe.MONSTER, 0, () -> 0) == 0, "a farmed mob drops nothing even on the best roll");
        h.assertTrue(Crates.hunted(p, zombie, CrateRules.Foe.MONSTER, 1, () -> 0) == 2, "a monster can drop a rare and a cosmetic fragment");
        h.assertTrue(Crates.hunted(p, zombie, CrateRules.Foe.BOSS, 1, () -> 0) == 3, "a boss an epic, a legendary and a cosmetic one");
        int lying = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(zombie.blockPosition()).inflate(4),
                e -> BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath().startsWith("key_fragment_")).stream().mapToInt(e -> e.getItem().getCount()).sum();
        h.assertTrue(lying == 5, "they lie on the ground: " + lying);

        h.assertTrue(Crates.weekly(p, "test", CrateKind.RARE, 6) && Crates.fragments(p, CrateKind.RARE) == 6, "six for the week");
        h.assertFalse(Crates.weekly(p, "test", CrateKind.RARE, 6), "not twice");
        h.assertTrue(Crates.weekly(p, "other", CrateKind.RARE, 1) && Crates.weeklyKey(p, "third", CrateKind.HARVEST), "other rewards count for themselves");
        h.assertTrue(Crates.fragments(p, CrateKind.RARE) == 7 && Crates.keys(p, CrateKind.HARVEST) == 1, "all arrived");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "crate_6", timeoutTicks = 100)
    public static void theTrunkNeverRepeatsALook(GameTestHelper h) {
        var p = player(h);
        var pos = crate(h, CrateKind.COSMETIC);
        var table = CrateTables.get(CrateKind.COSMETIC);
        int n = table.prizes().size();
        Crates.giveKeys(p.server, p.getUUID(), CrateKind.COSMETIC, n + 1);
        for (int i = 0; i < n; i++) {
            int won = Crates.open(p, CrateKind.COSMETIC, pos, 0);
            Crates.act(p, "skip");
            h.assertTrue(won == i, "the lowest roll gives the first look still missing: " + won + ", not " + i);
            h.assertTrue(Wardrobe.unlockedIds(p).contains(table.prizes().get(i).look()), "and it is in the wardrobe");
        }
        long before = Jewels.balance(p.server, p.getUUID());
        h.assertTrue(Crates.open(p, CrateKind.COSMETIC, pos, .5) == -1, "nothing is left to win");
        h.assertTrue(Jewels.balance(p.server, p.getUUID()) == before + table.complete() && Crates.keys(p, CrateKind.COSMETIC) == 0, "so the last key pays Jewel");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "crate_7", timeoutTicks = 100)
    public static void onlyStaffPlaceAndBreakThem(GameTestHelper h) {
        var p = player(h);
        var item = CrateRegistry.ITEMS.get(CrateKind.VOTE).get();
        h.setBlock(new BlockPos(1, 1, 1), net.minecraft.world.level.block.Blocks.STONE);
        var ground = h.absolutePos(new BlockPos(1, 1, 1));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        var hit = new BlockHitResult(ground.above().getBottomCenter(), net.minecraft.core.Direction.UP, ground, false);
        item.useOn(new BlockPlaceContext(p, InteractionHand.MAIN_HAND, p.getMainHandItem(), hit));
        h.assertBlockNotPresent(CrateRegistry.BLOCKS.get(CrateKind.VOTE).get(), AT);
        h.assertTrue(p.getMainHandItem().getCount() == 1, "a player keeps the item but can't place it");

        var pos = crate(h, CrateKind.VOTE);
        p.gameMode.destroyBlock(pos);
        h.assertTrue(h.getLevel().getBlockState(pos).getBlock() instanceof CrateBlock, "nor break one");
        p.setGameMode(GameType.CREATIVE);
        p.gameMode.destroyBlock(pos);
        h.assertTrue(h.getLevel().getBlockState(pos).getBlock() instanceof CrateBlock, "not in creative either");
        // GameTestServer gives its operators level 0, so write the level that a real server gives
        p.server.getPlayerList().getOps().add(new net.minecraft.server.players.ServerOpListEntry(p.getGameProfile(), 4, false));
        p.gameMode.destroyBlock(pos);
        h.assertTrue(h.getLevel().getBlockState(pos).isAir(), "an operator in creative can");
        p.server.getPlayerList().deop(p.getGameProfile());
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(), "and it drops nothing");
        for (var tag : new String[]{"wither_immune", "dragon_immune"})
            h.assertTrue(CrateRegistry.BLOCKS.get(CrateKind.EPIC).get().defaultBlockState().is(net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.BLOCK, ResourceLocation.withDefaultNamespace(tag))), tag);
        h.succeed();
    }

    /** Every crate has its own podium: a full block that carries the crate, which players can neither place nor break. */
    @GameTest(template = "empty", batch = "crate_7", timeoutTicks = 100)
    public static void everyCrateHasItsPodium(GameTestHelper h) {
        var p = player(h);
        var console = p.server.createCommandSourceStack().withSuppressedOutput();
        for (var kind : CrateKind.values()) {
            p.getInventory().clearContent();
            p.server.getCommands().performPrefixedCommand(console, "/crate podium " + p.getGameProfile().getName() + " " + kind.id());
            var item = CrateRegistry.PODIUM_ITEMS.get(kind).get();
            h.assertTrue(p.getInventory().countItem(item) == 1, "staff can give the podium of " + kind);
            h.setBlock(AT, net.minecraft.world.level.block.Blocks.AIR);
            var ground = h.absolutePos(AT.below());
            h.setBlock(AT.below(), net.minecraft.world.level.block.Blocks.STONE);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            item.useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(ground.above().getBottomCenter(), net.minecraft.core.Direction.UP, ground, false)));
            h.assertBlockNotPresent(CrateRegistry.PODIUMS.get(kind).get(), AT);
            h.setBlock(AT, CrateRegistry.PODIUMS.get(kind).get());
            var state = h.getBlockState(AT);
            h.assertTrue(h.getLevel().getBlockEntity(h.absolutePos(AT)) != null && state.isFaceSturdy(h.getLevel(), h.absolutePos(AT), net.minecraft.core.Direction.UP),
                    "it is drawn, and a crate stands on it");
            p.gameMode.destroyBlock(h.absolutePos(AT));
            h.assertBlockPresent(CrateRegistry.PODIUMS.get(kind).get(), AT);
        }
        p.getInventory().clearContent();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "crate_8", timeoutTicks = 100)
    public static void staffCommandsAndNoSellingKeys(GameTestHelper h) {
        var p = player(h);
        String name = p.getGameProfile().getName();
        run(p, "/crate key " + name + " legendary 3");
        h.assertTrue(p.getInventory().isEmpty(), "a player can't give out keys");
        var console = p.server.createCommandSourceStack().withSuppressedOutput();
        p.server.getCommands().performPrefixedCommand(console, "/crate key " + name + " legendary 3");
        p.server.getCommands().performPrefixedCommand(console, "/crate fragment " + name + " epic 4");
        p.server.getCommands().performPrefixedCommand(console, "/crate fragment " + name + " vote 4");
        p.server.getCommands().performPrefixedCommand(console, "/crate give " + name + " cosmetic");
        p.server.getCommands().performPrefixedCommand(console, "/crate key " + name + " nope");
        h.assertTrue(Crates.keys(p, CrateKind.LEGENDARY) == 3 && Crates.fragments(p, CrateKind.EPIC) == 4
                && p.getInventory().countItem(CrateRegistry.ITEMS.get(CrateKind.COSMETIC).get()) == 1, "staff can");
        h.assertTrue(p.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() == 8, "and mistakes give nothing");
        for (String cmd : new String[]{"/crate", "/crate odds legendary", "/crate claim"}) run(p, cmd);

        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, Crates.key(CrateKind.LEGENDARY, p.getUUID(), 1));
        run(p, "/ah sell 100");
        h.assertTrue(p.getMainHandItem().is(key(CrateKind.LEGENDARY)), "a key can't be sold");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(fragment(CrateKind.LEGENDARY), 2));
        run(p, "/ah sell 100");
        h.assertTrue(p.getMainHandItem().isEmpty(), "loose fragments can");
        var ah = com.arcaneguilds.auction.AuctionData.get(p.server);
        for (var l : ah.of(p.getUUID())) ah.remove(l.id());
        h.succeed();
    }
}
