package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import com.arcaneguilds.world.edolas.faction.Standing;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.mobs.ExceedCitizen;
import com.arcaneguilds.world.edolas.mobs.LacrimaMite;
import com.arcaneguilds.world.edolas.mobs.MinedLand;
import com.arcaneguilds.world.edolas.mobs.MobsRegistry;
import com.arcaneguilds.world.edolas.mobs.SkyfinRay;
import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import com.arcaneguilds.world.edolas.wanted.Wanted;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E3.4: Legions, Exceeds, mites, rays, husks' mined-out land, and the army's lancers and riflemen. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class EdolasMobTests {
    static <T extends Mob> T spawn(GameTestHelper h, net.minecraft.world.entity.EntityType<T> type, double x, double y, double z) {
        var m = type.create(h.getLevel());
        var at = h.absoluteVec(new Vec3(x, y, z));
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null);
        h.getLevel().addFreshEntity(m);
        return m;
    }

    static void cleanup(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(16),
                e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(e -> e.discard());
    }

    @GameTest(template = "empty", batch = "edolas-mobs", timeoutTicks = 40)
    public static void legionTamesWithCoresAndCarriesOnlyItsRider(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var other = MagicTrainingTests.survivalPlayer(h);
        var legion = spawn(h, MobsRegistry.LEGION.get(), 2.5, 1, 2.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EdolasRegistry.REFINED_CORE.get(), 64));
        int fed = 0;
        while (!legion.tamed() && fed < 60) {
            legion.mobInteract(p, InteractionHand.MAIN_HAND);
            fed++;
        }
        h.assertTrue(legion.tamed() && p.getUUID().equals(legion.owner()), "tamed with Refined Cores after " + fed);
        h.assertTrue(p.getMainHandItem().getCount() == 64 - fed, "one core per try");
        other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        legion.mobInteract(other, InteractionHand.MAIN_HAND);
        h.assertTrue(!other.isPassenger(), "someone else can't ride it");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        legion.mobInteract(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == legion && legion.getControllingPassenger() == p, "its rider can");
        h.assertTrue(!legion.causeFallDamage(40, 1, h.getLevel().damageSources().fall()), "never takes fall damage");
        var saved = legion.saveWithoutId(new CompoundTag());
        var copy = MobsRegistry.LEGION.get().create(h.getLevel());
        copy.load(saved);
        h.assertTrue(copy.tamed() && p.getUUID().equals(copy.owner()), "tamed and owner survive a save");
        p.stopRiding();
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-mobs", timeoutTicks = 20)
    public static void miteDrainsOneChargeFromHeldItemFirst(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var held = new ItemStack(com.arcaneguilds.world.edolas.arms.ArmsRegistry.item(Kind.ROSE_SWORD).get());
        Charges.set(held, 10, 48);
        var batonItem = com.arcaneguilds.world.edolas.arms.ArmsRegistry.item(Kind.CONDUCTORS_BATON).get();
        var pocket = new ItemStack(batonItem);
        Charges.set(pocket, 5, 48);
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.getInventory().add(pocket);
        LacrimaMite.drain(p);
        h.assertTrue(Charges.get(p.getMainHandItem()) == 9, "held item first: " + Charges.get(p.getMainHandItem()));
        Charges.set(p.getMainHandItem(), 0, 48);
        LacrimaMite.drain(p);
        int baton = 0;
        for (var s : p.getInventory().items) if (s.is(batonItem)) baton = Charges.get(s);
        h.assertTrue(baton == 4, "then anything charged it carries: " + baton);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-mobs", timeoutTicks = 40)
    public static void rayUpdraftLiftsPlayersAboveIt(GameTestHelper h) {
        var above = MagicTrainingTests.survivalPlayer(h);
        var aside = MagicTrainingTests.survivalPlayer(h);
        SkyfinRay ray = spawn(h, MobsRegistry.SKYFIN_RAY.get(), 2.5, 2, 2.5);
        var a = h.absoluteVec(new Vec3(2.5, 6, 2.5));
        above.teleportTo(a.x, a.y, a.z);
        var b = h.absoluteVec(new Vec3(-6.5, 2, 2.5));
        aside.teleportTo(b.x, b.y, b.z);
        ray.updraft(h.getLevel());
        h.assertTrue(above.hasEffect(MobEffects.LEVITATION) && above.hasEffect(MobEffects.SLOW_FALLING), "lifted, then a soft fall");
        h.assertTrue(!aside.hasEffect(MobEffects.LEVITATION), "not outside the column");
        h.assertTrue(ray.isNoGravity(), "a ray swims in the air");
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-mobs", timeoutTicks = 20)
    public static void exceedsSpeakByStanding(GameTestHelper h) {
        h.assertTrue(ExceedCitizen.lines(Standing.HOSTILE).get(0).contains("human"), "wary when unfriendly or worse");
        h.assertTrue(ExceedCitizen.lines(Standing.NEUTRAL) != ExceedCitizen.lines(Standing.FRIENDLY), "warmer when friendly");
        h.assertTrue(ExceedCitizen.lines(Standing.EXALTED) == ExceedCitizen.lines(Standing.FRIENDLY), "friendly and up share lines");
        var p = MagicTrainingTests.survivalPlayer(h);
        var cat = spawn(h, MobsRegistry.EXCEED_CITIZEN.get(), 2.5, 1, 2.5);
        h.assertTrue(cat.coat() >= 0 && cat.coat() < ExceedCitizen.COATS, "one of three coats");
        h.assertTrue(cat.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "talks when clicked");
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-mobs", timeoutTicks = 20)
    public static void minedLandCountsAround(GameTestHelper h) {
        var data = MinedLand.get(h.getLevel().getServer());
        var at = new BlockPos(900_000, 40, 900_000);
        for (int i = 0; i < 12; i++) data.oreMined(at.offset(i * 2 - 12, 0, 0));  // spread over neighbouring chunks
        h.assertTrue(data.around(at) == 12, "12 mined in the 3x3 chunks: " + data.around(at));
        h.assertTrue(data.around(at.offset(200, 0, 0)) == 0, "nothing far away");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-mobs-calm", timeoutTicks = 200)
    public static void creaturesLeaveTheInnocentAlone(GameTestHelper h) {
        var server = h.getLevel().getServer();
        Difficulty.normal(server);  // on Peaceful they would vanish
        var p = MagicTrainingTests.survivalPlayer(h);
        var at = h.absoluteVec(new Vec3(3.5, 1, 3.5));
        p.teleportTo(at.x, at.y, at.z);
        var mite = spawn(h, MobsRegistry.LACRIMA_MITE.get(), 0.5, 1, 0.5);
        var husk = spawn(h, MobsRegistry.DRAINED_HUSK.get(), 0.5, 1, 4.5);
        // They stay where they are: a mite that strolled off can't see the player any more, and a husk beside them soon kills them.
        for (Mob m : new Mob[]{mite, husk}) m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        h.runAfterDelay(40, () -> {
            h.assertTrue(mite.getTarget() == null && husk.getTarget() == null, "nobody provoked them: " + mite.getTarget() + ", " + husk.getTarget());
            Wanted.setStars(p, 1);
            // Look from the first tick: together they can kill the player within 40 ticks, and a dead player is no target.
            TestWait.until(h, 1, 99, () -> mite.getTarget() == p && husk.getTarget() == p, () -> {
                try {
                    h.assertTrue(mite.getTarget() == p && husk.getTarget() == p, "Wanted: both go for them, " + mite.getTarget() + ", " + husk.getTarget());
                } finally {
                    Wanted.setStars(p, 0);
                    mite.discard();
                    husk.discard();
                    Difficulty.release(server);
                }
                h.succeed();
            });
        });
    }

    // On its own: the other tests here clear every mob within 16 blocks when they end, this one's rifleman included.
    @GameTest(template = "empty", batch = "edolas-mobs-army", timeoutTicks = 200)
    public static void lancersAndRiflemenJoinTheArmy(GameTestHelper h) {
        h.assertTrue(WantedRegistry.patrolType(0) == WantedRegistry.ROYAL_SOLDIER.get()
                && WantedRegistry.patrolType(1) == WantedRegistry.ROYAL_LANCER.get()
                && WantedRegistry.patrolType(2) == WantedRegistry.ROYAL_RIFLEMAN.get(), "patrols mix the ranks");
        var lancer = spawn(h, WantedRegistry.ROYAL_LANCER.get(), 0.5, 1, 0.5);
        h.assertTrue(lancer.rank() == RoyalSoldier.Rank.LANCER && lancer.getMainHandItem().is(WantedRegistry.ROYAL_LANCE.get()), "a lancer carries a lance");
        lancer.discard();
        var rifleman = spawn(h, WantedRegistry.ROYAL_RIFLEMAN.get(), 0.5, 1, 0.5);
        rifleman.garrison(true);
        var copy = WantedRegistry.ROYAL_RIFLEMAN.get().create(h.getLevel());
        copy.load(rifleman.saveWithoutId(new CompoundTag()));
        h.assertTrue(copy.garrison(), "garrison duty survives a save");
        h.assertTrue(rifleman.rank() == RoyalSoldier.Rank.RIFLEMAN && rifleman.getMainHandItem().is(WantedRegistry.ROYAL_RIFLE.get()), "a rifleman carries a rifle");
        var p = MagicTrainingTests.survivalPlayer(h);
        var at = h.absoluteVec(new Vec3(4.5, 1, 4.5));
        p.teleportTo(at.x, at.y, at.z);
        Wanted.setStars(p, 2);
        h.succeedWhen(() -> {
            boolean shot = !h.getLevel().getEntitiesOfClass(Arrow.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(12),
                    a -> a.getOwner() == rifleman).isEmpty();
            h.assertTrue(shot, "the rifleman shoots at a Wanted player");
            Wanted.setStars(p, 0);
            cleanup(h);
        });
    }
}
