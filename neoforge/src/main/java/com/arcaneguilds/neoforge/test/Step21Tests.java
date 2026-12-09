package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Step 2.1 GameTests: covers all 8 moves of the 4 Misc magics (High Speed, Teleport, Titan,
 * Sensory Link) and Part C combat mechanics (element clashes, recast struggles, jump break-free).
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step21Tests {
    private static void floor(GameTestHelper h) {
        for (int x = 0; x <= 4; x++)
            for (int z = 0; z <= 7; z++)
                h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(x, 1, z)), Blocks.STONE.defaultBlockState());
    }

    private static ServerPlayer mage(GameTestHelper h, School school, int x, int z) {
        floor(h);
        h.getLevel().getServer().setPvpAllowed(true);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, z))));
        p.setNoGravity(true);
        PlayerStore.INSTANCE.magic(p).bind(school, 0);
        ModNetwork.claim(p);
        return p;
    }

    private static Creeper creeper(GameTestHelper h, int x, int z) {
        floor(h);
        var mob = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(x, 2, z));
        mob.setNoGravity(true);
        return mob;
    }

    private static void equip(ServerPlayer p, MoveDef m) {
        if (m.focusPaths().isEmpty() || m.inventoryFocus()) return;
        String focus = m.focusPaths().getFirst();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var stack = p.getInventory().getItem(i);
            if (stack.is(ModRegistry.FOCI.get(focus).get())) {
                int slot = p.getInventory().selected;
                var old = p.getInventory().getItem(slot);
                p.getInventory().setItem(slot, stack);
                p.getInventory().setItem(i, old);
                return;
            }
        }
    }

    /** Vanilla gives a newly placed player 60 ticks of spawn invulnerability; damage tests wait it out. */
    private static final int SPAWN_SAFE = 62;

    private static void clear(ServerPlayer... players) {
        for (var p : players) if (p != null) Casting.clear(p);
    }

    @GameTest(template = "empty", batch = "step21")
    public static void falconHeavenwardLaunchesAndHitsFoe(GameTestHelper h) {
        var p = mage(h, School.HIGH_SPEED, 2, 1);
        var mob = creeper(h, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        float hp = mob.getHealth();
        double startY = mob.getY();
        MoveDef m = MagicKits.def("arcaneguilds:falcon_heavenward");
        long cast = p.server.overworld().getGameTime();
        Casting.input(p, "start1");
        h.runAfterDelay(m.windupTicks() + 6, () -> {
            clear(p);
            var d = PlayerStore.INSTANCE.magic(p);
            h.assertTrue(mob.getHealth() < hp, "Falcon Heavenward damaged target");
            h.assertTrue(mob.getY() > startY + 0.1 || mob.getDeltaMovement().y > 0.1,
                    "Falcon Heavenward launched foe upward");
            h.assertTrue(p.getZ() > h.absolutePos(new BlockPos(2, 2, 2)).getZ(), "Caster dashed forward");
            h.assertTrue(d.mana() == 100 - m.cost() && d.readyAt(m) >= cast + m.windupTicks() + m.scaledCooldown(),
                    "Falcon Heavenward paid cost and started cooldown");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step21")
    public static void highSpeedRushPiercesMultipleFoes(GameTestHelper h) {
        var p = mage(h, School.HIGH_SPEED, 2, 1);
        var a = creeper(h, 2, 3);
        var b = creeper(h, 2, 6);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, b.getBoundingBox().getCenter());
        float hpA = a.getHealth(), hpB = b.getHealth();
        MoveDef m = MagicKits.def("arcaneguilds:high_speed_rush");
        Casting.input(p, "start2");
        h.runAfterDelay(m.windupTicks() + 5, () -> {
            clear(p);
            h.assertTrue(a.getHealth() < hpA && b.getHealth() < hpB,
                    "High Speed: Rush pierced both targets along the lane");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).mana() == 100 - m.cost(), "Rush cost paid");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step21")
    public static void directLineBlinksBehindFoeAndStrikes(GameTestHelper h) {
        var p = mage(h, School.TELEPORT, 2, 1);
        var mob = creeper(h, 2, 4);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        float hp = mob.getHealth();
        MoveDef m = MagicKits.def("arcaneguilds:direct_line");
        Casting.input(p, "start1");
        h.runAfterDelay(m.windupTicks() + 4, () -> {
            clear(p);
            h.assertTrue(mob.getHealth() < hp, "Direct Line damaged locked foe");
            h.assertTrue(p.getZ() > mob.getZ(), "Direct Line teleported caster behind target");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).mana() == 100 - m.cost(), "Direct Line cost paid");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step21")
    public static void directLineRescueSwapsPinnedAllyAndClearsTrap(GameTestHelper h) {
        var trapper = mage(h, School.WATER, 0, 4);
        var ally = mage(h, School.WIND, 2, 4);
        var rescuer = mage(h, School.TELEPORT, 2, 1);
        var guilds = GuildData.get(h.getLevel().getServer());
        var g = guilds.create("Rescue" + rescuer.getStringUUID().substring(0, 6), rescuer.getUUID());
        guilds.addMember(g, ally.getUUID());
        trapper.lookAt(EntityAnchorArgument.Anchor.EYES, ally.getBoundingBox().getCenter());
        Casting.input(trapper, "start1"); // Water Lock on ally
        h.runAfterDelay(10, () -> {
            h.assertTrue(Casting.isPinned(ally), "Ally pinned before rescue");
            Vec3 rescuePos = rescuer.position();
            Vec3 allyPos = ally.position();
            rescuer.lookAt(EntityAnchorArgument.Anchor.EYES, ally.getBoundingBox().getCenter());
            Casting.input(rescuer, "start2"); // Direct Line: Rescue
            MoveDef m = MagicKits.def("arcaneguilds:direct_line_rescue");
            h.runAfterDelay(m.windupTicks() + 3, () -> {
                h.assertFalse(Casting.isPinned(ally), "Direct Line: Rescue freed ally from pin");
                h.assertTrue(ally.position().distanceTo(rescuePos) < 0.8, "Ally warped to rescuer's safe spot");
                h.assertTrue(rescuer.position().distanceTo(allyPos) < 0.8, "Rescuer swapped into ally's spot");
                clear(trapper, ally, rescuer);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step21")
    public static void giantFistPunchesAndKnocksBackWithoutBreakingBlocks(GameTestHelper h) {
        var p = mage(h, School.TITAN, 2, 1);
        var mob = creeper(h, 2, 4);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        float hp = mob.getHealth();
        double startZ = mob.getZ();
        MoveDef m = MagicKits.def("arcaneguilds:giant_fist");
        Casting.input(p, "start1");
        h.runAfterDelay(m.windupTicks() + 6, () -> {
            clear(p);
            h.assertTrue(mob.getHealth() < hp, "Giant: Fist damaged target");
            h.assertTrue(mob.getZ() > startZ + 0.25 || mob.getDeltaMovement().z > 0.15,
                    "Giant: Fist knocked target back");
            h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 1, 4))).is(Blocks.STONE),
                    "Giant: Fist never broke floor blocks");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step21")
    public static void giantStompHitsAoeInsideRadiusAndPreservesTerrain(GameTestHelper h) {
        var p = mage(h, School.TITAN, 2, 1);
        var inside = creeper(h, 2, 4);   // dist = 3.0 <= 4.5
        var outside = creeper(h, 2, 7);  // dist = 6.0 > 4.5
        float inHp = inside.getHealth(), outHp = outside.getHealth();
        MoveDef m = MagicKits.def("arcaneguilds:giant_stomp");
        Casting.input(p, "start2");
        h.runAfterDelay(m.windupTicks() + 5, () -> {
            clear(p);
            h.assertTrue(inside.getHealth() < inHp, "Giant: Stomp damaged inside AoE");
            h.assertTrue(outside.getHealth() == outHp, "Giant: Stomp left out-of-radius mob unharmed");
            h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 1, 1))).is(Blocks.STONE),
                    "Giant: Stomp left stone blocks untouched");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step21")
    public static void maguiltySodomHitsAcrossRange(GameTestHelper h) {
        var p = mage(h, School.SENSORY_LINK, 2, 1);
        var mob = creeper(h, 2, 6);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        float hp = mob.getHealth();
        MoveDef m = MagicKits.def("arcaneguilds:maguilty_sodom");
        Casting.input(p, "start1");
        h.runAfterDelay(m.windupTicks() + 10, () -> {
            clear(p);
            h.assertTrue(mob.getHealth() <= hp - 5.5f, "Maguilty Sodom dealt full blade damage");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).mana() == 100 - m.cost(), "Maguilty Sodom cost paid");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step21")
    public static void maguiltyRaysRainsMultipleWavesInsideArea(GameTestHelper h) {
        var p = mage(h, School.SENSORY_LINK, 1, 1);
        var inside = creeper(h, 1, 2);
        var outside = creeper(h, 4, 7); // distance from (1,2) is sqrt(9+25)=5.83 > 4.0
        p.lookAt(EntityAnchorArgument.Anchor.EYES, inside.getBoundingBox().getCenter());
        float inHp = inside.getHealth(), outHp = outside.getHealth();
        MoveDef m = MagicKits.def("arcaneguilds:maguilty_rays");
        Casting.input(p, "start2");
        h.runAfterDelay(m.windupTicks() + 16, () -> {
            clear(p);
            h.assertTrue(inside.getHealth() <= inHp - 5.5f,
                    "Maguilty Rays landed all 3 blade waves; hp=" + inside.getHealth());
            h.assertTrue(outside.getHealth() == outHp, "Maguilty Rays spared target outside radius 4");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step21", timeoutTicks = 200)
    public static void elementAdvantageFireBeatsIceInEqualClash(GameTestHelper h) {
        var fireMage = mage(h, School.CARD_MAGIC, 2, 1);
        var iceMage = mage(h, School.ICE_MAKE, 2, 7);
        // New players ignore damage for their first 60 ticks (vanilla spawn protection).
        h.runAfterDelay(SPAWN_SAFE, () -> elementClash(h, fireMage, iceMage));
    }

    private static void elementClash(GameTestHelper h, ServerPlayer fireMage, ServerPlayer iceMage) {
        MoveDef fireBolt = MagicKits.def("arcaneguilds:explosion_cards"); // dmg 6, fire
        MoveDef iceBolt = MagicKits.def("arcaneguilds:ice_make_eagle");   // dmg 6, ice
        equip(fireMage, fireBolt);
        fireMage.lookAt(EntityAnchorArgument.Anchor.EYES, iceMage.getEyePosition());
        iceMage.lookAt(EntityAnchorArgument.Anchor.EYES, fireMage.getEyePosition());
        float fireHp = fireMage.getHealth(), iceHp = iceMage.getHealth();
        // Fire has windup 6, Ice has windup 8 -> stagger by 2t so both release on the same tick.
        Casting.input(iceMage, "start1");
        h.runAfterDelay(2, () -> Casting.input(fireMage, "start1"));
        h.runAfterDelay(30, () -> {
            clear(fireMage, iceMage);
            h.assertTrue(iceMage.getHealth() < iceHp, "Fire advantage over Ice carried Fire shot onto Ice mage");
            h.assertTrue(fireMage.getHealth() == fireHp, "Ice shot burst on clash with zero damage to Fire mage");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step21", timeoutTicks = 200)
    public static void headOnClashStruggleWonByRecast(GameTestHelper h) {
        var mageA = mage(h, School.CARD_MAGIC, 2, 1);
        var mageB = mage(h, School.CARD_MAGIC, 2, 7);
        h.runAfterDelay(SPAWN_SAFE, () -> struggle(h, mageA, mageB));
    }

    private static void struggle(GameTestHelper h, ServerPlayer mageA, ServerPlayer mageB) {
        MoveDef bolt = MagicKits.def("arcaneguilds:explosion_cards");
        equip(mageA, bolt);
        equip(mageB, bolt);
        mageA.lookAt(EntityAnchorArgument.Anchor.EYES, mageB.getEyePosition());
        mageB.lookAt(EntityAnchorArgument.Anchor.EYES, mageA.getEyePosition());
        float hpA = mageA.getHealth(), hpB = mageB.getHealth();
        Casting.input(mageA, "start1");
        Casting.input(mageB, "start1");
        // Releases at t=6 -> meets mid-air around t=7..8. Check at t=9 that both locked in struggle.
        h.runAfterDelay(9, () -> {
            h.assertTrue(Casting.inStruggle(mageA) && Casting.inStruggle(mageB),
                    "Head-on equal shots opened 10-tick struggle window");
            float manaBeforeRecast = PlayerStore.INSTANCE.magic(mageA).mana();
            Casting.input(mageA, "start1"); // Recast adds power & spends Ethernano
            float manaAfterRecast = PlayerStore.INSTANCE.magic(mageA).mana();
            h.assertTrue(Math.abs(manaAfterRecast - (manaBeforeRecast - bolt.cost())) < 0.1f,
                    "Recast during struggle spent normal move cost: " + manaBeforeRecast + " -> " + manaAfterRecast);
            h.runAfterDelay(16, () -> {
                clear(mageA, mageB);
                h.assertTrue(mageB.getHealth() < hpB, "Recasting side won struggle and hit Mage B");
                h.assertTrue(mageA.getHealth() == hpA, "Losing shot vanished with no damage to Mage A");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step21")
    public static void directLineRescueSelfBlinksAndClearsOwnPin(GameTestHelper h) {
        var trapper = mage(h, School.WATER, 0, 1);
        var escaping = mage(h, School.TELEPORT, 2, 1);
        trapper.lookAt(EntityAnchorArgument.Anchor.EYES, escaping.getBoundingBox().getCenter());
        Casting.input(trapper, "start1");
        h.runAfterDelay(10, () -> {
            h.assertTrue(Casting.isPinned(escaping), "Mage pinned before self-rescue");
            escaping.setYRot(0);
            escaping.setXRot(0); // looking +Z down the test arena
            double startZ = escaping.getZ();
            Casting.input(escaping, "start2");
            MoveDef m = MagicKits.def("arcaneguilds:direct_line_rescue");
            h.runAfterDelay(m.windupTicks() + 3, () -> {
                h.assertFalse(Casting.isPinned(escaping), "Direct Line: Rescue cleared caster's own pin");
                h.assertTrue(escaping.getZ() > startZ + 3.0, "Direct Line: Rescue blinked caster clear");
                clear(trapper, escaping);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step21", timeoutTicks = 200)
    public static void pinnedPlayerBreaksFreeOnJumpAndMobCannot(GameTestHelper h) {
        var waterMageA = mage(h, School.WATER, 1, 1);
        var waterMageB = mage(h, School.WATER, 3, 1);
        var trappedPlayer = mage(h, School.WIND, 1, 5);
        var trappedMob = creeper(h, 3, 5);
        var attr = trappedMob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (attr != null) attr.setBaseValue(200.0);
        trappedMob.setHealth(200f);
        h.runAfterDelay(SPAWN_SAFE, () -> breakFree(h, waterMageA, waterMageB, trappedPlayer, trappedMob));
    }

    private static void breakFree(GameTestHelper h, ServerPlayer waterMageA, ServerPlayer waterMageB,
                                  ServerPlayer trappedPlayer, Creeper trappedMob) {

        waterMageA.lookAt(EntityAnchorArgument.Anchor.EYES, trappedPlayer.getBoundingBox().getCenter());
        waterMageB.lookAt(EntityAnchorArgument.Anchor.EYES, trappedMob.getBoundingBox().getCenter());
        Casting.input(waterMageA, "start1"); // Water Lock pins & DoTs player
        Casting.input(waterMageB, "start1"); // Water Lock pins mob

        h.runAfterDelay(11, () -> {
            h.assertTrue(Casting.isPinned(trappedPlayer), "Player is pinned by Water Lock");
            h.assertTrue(Casting.isPinned(trappedMob), "Mob is pinned by Water Lock");

            // The pin snaps a moved mob back on the next tick, so check after it has run.
            Vec3 mobStart = trappedMob.position();
            trappedMob.move(MoverType.SELF, new Vec3(0, 0, 2));
            h.runAfterDelay(2, () -> h.assertTrue(trappedMob.position().distanceTo(mobStart) < 0.25,
                    "Pinned mob cannot break free or walk away"));

            Vec3 playerStart = trappedPlayer.position();
            float manaBeforeBreak = PlayerStore.INSTANCE.magic(trappedPlayer).mana();
            // The jump key sends the "break_free" intent -> Casting.breakFreePress (3 mashes in 20 ticks).
            h.assertFalse(Casting.breakFreePress(trappedPlayer), "1st jump press shows crack without freeing");
            h.assertTrue(Casting.isPinned(trappedPlayer), "Still pinned after 1st jump press");
            h.assertFalse(Casting.breakFreePress(trappedPlayer), "2nd jump press shows crack without freeing");
            h.assertTrue(Casting.isPinned(trappedPlayer), "Still pinned after 2nd jump press");
            h.assertTrue(Casting.breakFreePress(trappedPlayer), "3rd jump press frees pinned player");
            h.assertFalse(Casting.isPinned(trappedPlayer), "3rd break-free press freed pinned player");
            h.assertTrue(Math.abs(PlayerStore.INSTANCE.magic(trappedPlayer).mana() - (manaBeforeBreak - Casting.BREAK_FREE_COST)) < 0.1f,
                    "Break-free spent 15 Ethernano");
            h.assertTrue(Casting.breakFreeCooldown(trappedPlayer) > 0, "Break-free started 2s cooldown");
            trappedPlayer.move(MoverType.SELF, new Vec3(0, 0, 2));
            h.assertTrue(trappedPlayer.position().distanceTo(playerStart) > 1.2,
                    "Unpinned player moves freely immediately after break-free");

            float hpAfterBreak = trappedPlayer.getHealth();
            h.runAfterDelay(25, () -> {
                h.assertTrue(trappedPlayer.getHealth() >= hpAfterBreak, "Water Lock DoT stopped after break-free");
                clear(waterMageA, waterMageB, trappedPlayer);
                h.succeed();
            });
        });
    }
}
