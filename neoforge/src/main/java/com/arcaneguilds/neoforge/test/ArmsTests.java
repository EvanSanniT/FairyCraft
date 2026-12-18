package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.arms.Arms;
import com.arcaneguilds.world.edolas.arms.ArmRules;
import com.arcaneguilds.world.edolas.arms.ArmRules.Form;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import com.arcaneguilds.world.edolas.arms.ArmsRegistry;
import com.arcaneguilds.world.edolas.arms.EdolasArmItem;
import com.arcaneguilds.world.edolas.arms.Legendaries;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.lacrima.BlackMarket;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E3.3: the legendary and illegal arms. Powers hit mobs only, cost charges, legendaries are soulbound. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class ArmsTests {
    /** A player at (x, 1, z) of the test area, looking along +z, holding {@code kind}. */
    static ServerPlayer armed(GameTestHelper h, Kind kind, double x, double z) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var at = h.absoluteVec(new Vec3(x, 1, z));
        p.teleportTo(at.x, at.y, at.z);
        p.setYRot(0);
        p.setYHeadRot(0);
        p.setXRot(0);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack(kind));
        return p;
    }

    static ItemStack stack(Kind kind) {
        var s = new ItemStack(ArmsRegistry.item(kind).get());
        Charges.set(s, kind.maxCharges, kind.maxCharges);
        return s;
    }

    /** Puts {@code s} in a free inventory slot and runs its inventory tick there; returns the slot's stack. */
    static ItemStack carry(ServerPlayer p, ItemStack s) {
        var inv = p.getInventory();
        int slot = inv.getFreeSlot();
        inv.setItem(slot, s);
        inv.getItem(slot).inventoryTick(p.level(), p, slot, false);
        return inv.getItem(slot);
    }

    static Husk husk(GameTestHelper h, double x, double z) {
        var m = EntityType.HUSK.create(h.getLevel());
        var at = h.absoluteVec(new Vec3(x, 1, z));
        m.moveTo(at.x, at.y, at.z, 180, 0);
        m.setNoAi(true);
        h.getLevel().addFreshEntity(m);
        return m;
    }

    /** Releases a full charge, as if the player had held use for 25 ticks. */
    static void release(ServerPlayer p) {
        var s = p.getMainHandItem();
        var item = (EdolasArmItem) s.getItem();
        item.releaseUsing(s, p.level(), p, item.getUseDuration(s, p) - 25);
    }

    static void cleanup(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).inflate(12)).forEach(e -> e.discard());
    }

    @GameTest(template = "empty", batch = "arms", timeoutTicks = 40)
    public static void flameBladeBurnsMobsButNotPlayersOrBlocks(GameTestHelper h) {
        var p = armed(h, Kind.SEALED_FLAME_BLADE, 2.5, 0.5);
        var bystander = MagicTrainingTests.survivalPlayer(h);
        var b = h.absoluteVec(new Vec3(1.5, 1, 2.5));
        bystander.teleportTo(b.x, b.y, b.z);
        var mob = husk(h, 2.5, 2.5);
        float before = mob.getHealth();
        release(p);
        h.assertTrue(mob.getHealth() < before, "the husk was hurt: " + mob.getHealth());
        h.assertTrue(mob.getRemainingFireTicks() > 0, "and set burning");
        h.assertTrue(bystander.getHealth() == bystander.getMaxHealth() && bystander.getRemainingFireTicks() <= 0, "a player in the sweep is untouched");
        h.assertTrue(Charges.get(p.getMainHandItem()) == Kind.SEALED_FLAME_BLADE.maxCharges - 2, "2 charges spent");
        for (var pos : BlockPos.betweenClosed(h.absolutePos(new BlockPos(0, 1, 0)), h.absolutePos(new BlockPos(4, 3, 4))))
            h.assertTrue(!h.getLevel().getBlockState(pos).is(Blocks.FIRE), "no fire placed at " + pos);
        // A short hold does nothing.
        var s = p.getMainHandItem();
        ((EdolasArmItem) s.getItem()).releaseUsing(s, p.level(), p, ((EdolasArmItem) s.getItem()).getUseDuration(s, p) - 10);
        h.assertTrue(Charges.get(s) == Kind.SEALED_FLAME_BLADE.maxCharges - 2, "an uncharged release costs nothing");
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arms", timeoutTicks = 40)
    public static void cannonThrowsMobsBackAndNeedsCharge(GameTestHelper h) {
        var p = armed(h, Kind.AIR_SHATTER_CANNON, 2.5, 0.5);
        var mob = husk(h, 2.5, 3.5);
        release(p);
        h.assertTrue(mob.getDeltaMovement().z > 0.3, "pushed away along +z: " + mob.getDeltaMovement());
        h.assertTrue(Charges.get(p.getMainHandItem()) == Kind.AIR_SHATTER_CANNON.maxCharges - 3, "3 charges spent");
        // Nearly empty: nothing happens and nothing is spent.
        Charges.set(p.getMainHandItem(), 2, Kind.AIR_SHATTER_CANNON.maxCharges);
        mob.setDeltaMovement(Vec3.ZERO);
        float hp = mob.getHealth();
        p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
        release(p);
        h.assertTrue(mob.getDeltaMovement().lengthSqr() < 1e-6 && mob.getHealth() == hp, "out of charge: no blast");
        h.assertTrue(Charges.get(p.getMainHandItem()) == 2, "and no charge taken");
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arms", timeoutTicks = 40)
    public static void spearChangesFormAndPaysTripleCost(GameTestHelper h) {
        var p = armed(h, Kind.TEN_FORM_SPEAR, 2.5, 0.5);
        var mob = husk(h, 2.5, 4.0);
        p.setShiftKeyDown(true);
        p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
        p.setShiftKeyDown(false);
        h.assertTrue(Arms.form(p.getMainHandItem()) == Form.ICE, "sneak-use: fire to ice form");
        release(p);
        h.assertTrue(mob.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "ice form slows");
        h.assertTrue(Charges.get(p.getMainHandItem()) == 48 - 6, "3x cost: 6 charges, had " + Charges.get(p.getMainHandItem()));
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arms", timeoutTicks = 40)
    public static void roseSwordSoftensArmourInStacks(GameTestHelper h) {
        var p = armed(h, Kind.ROSE_SWORD, 2.5, 0.5);
        var mob = husk(h, 2.5, 1.5);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(10);
        double armour = mob.getAttributeValue(Attributes.ARMOR);
        var s = p.getMainHandItem();
        s.getItem().hurtEnemy(s, mob, p);
        h.assertTrue(mob.getAttributeValue(Attributes.ARMOR) == armour - 4, "one stack: -4 armour, " + armour + " -> " + mob.getAttributeValue(Attributes.ARMOR));
        for (int i = 0; i < 4; i++) s.getItem().hurtEnemy(s, mob, p);
        h.assertTrue(mob.getEffect(ArmsRegistry.softened()).getAmplifier() == ArmRules.MAX_STACKS - 1, "capped at three stacks");
        h.assertTrue(Charges.get(s) == 48 - 5 * 2, "2 charges a hit");
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arms", timeoutTicks = 120)
    public static void greatswordReachGrowsThenResets(GameTestHelper h) {
        var p = armed(h, Kind.SHIFTING_GREATSWORD, 2.5, 0.5);
        var mob = husk(h, 2.5, 1.5);
        double base = p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        var s = p.getMainHandItem();
        for (int i = 0; i < 3; i++) s.getItem().hurtEnemy(s, mob, p);
        h.assertTrue(Arms.combo(p) == 3, "a three-hit combo");
        h.assertTrue(p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) == base + 1.0, "reach +1 after three hits");
        h.assertTrue(Charges.get(s) == 48 - 2 * 2, "the two growing hits cost 2 each");
        h.runAfterDelay(ArmRules.COMBO_WINDOW + 15, () -> {
            h.assertTrue(p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) == base, "the combo ran out: normal reach");
            cleanup(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "arms", timeoutTicks = 40)
    public static void batonPullsAndPushes(GameTestHelper h) {
        var p = armed(h, Kind.CONDUCTORS_BATON, 2.5, 0.5);
        var mob = husk(h, 2.5, 4.5);
        p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(mob.getDeltaMovement().z < -0.2, "pulled toward the player: " + mob.getDeltaMovement());
        p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
        p.setShiftKeyDown(true);
        p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(mob.getDeltaMovement().z > 0.2, "pushed away when sneaking: " + mob.getDeltaMovement());
        h.assertTrue(Charges.get(p.getMainHandItem()) == 48 - 4, "2 charges each use");
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arms", timeoutTicks = 40)
    public static void legendariesAreSoulboundOneEach(GameTestHelper h) {
        var p = armed(h, Kind.ROSE_SWORD, 2.5, 0.5);
        var other = MagicTrainingTests.survivalPlayer(h);
        var sword = p.getMainHandItem();
        sword.inventoryTick(p.level(), p, 0, true);
        h.assertTrue(p.getUUID().equals(Legendaries.owner(sword)), "binds to the first carrier");
        h.assertTrue(Legendaries.claim(p, Kind.ROSE_SWORD) != null, "and is on record");
        // A second, unbound copy fades.
        var copy = carry(p, stack(Kind.ROSE_SWORD));
        h.assertTrue(copy.isEmpty(), "a second one fades");
        h.assertTrue(!Legendaries.grant(p, Kind.ROSE_SWORD), "no grant while they carry it");
        // Someone else can't use it.
        other.setItemInHand(InteractionHand.MAIN_HAND, sword.copy());
        var mob = husk(h, 1.5, 1.5);
        var stolen = other.getMainHandItem();
        stolen.getItem().hurtEnemy(stolen, mob, other);
        h.assertTrue(!mob.hasEffect(ArmsRegistry.softened()), "it won't answer another player");
        other.getInventory().clearContent();
        // Death keeps it: set aside, then handed back on respawn.
        var keep = h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY);
        boolean kept = keep.get();
        keep.set(false, h.getLevel().getServer());
        Legendaries.died(p);
        keep.set(kept, h.getLevel().getServer());
        h.assertTrue(p.getInventory().countItem(sword.getItem()) == 0, "not dropped on death");
        Legendaries.respawned(p);
        h.assertTrue(p.getInventory().countItem(sword.getItem()) == 1, "back after respawning");
        // Lost (say, in lava): a fresh grant works, and the old one fades if it turns up again.
        ItemStack old = ItemStack.EMPTY;
        for (var it : p.getInventory().items) if (it.is(sword.getItem())) old = it.copy();
        p.getInventory().clearContent();
        h.assertTrue(Legendaries.grant(p, Kind.ROSE_SWORD), "granted again once lost");
        h.assertTrue(carry(p, old).isEmpty(), "the old copy is a stale echo");
        h.assertTrue(p.getInventory().countItem(sword.getItem()) == 1, "one left");
        cleanup(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arms", timeoutTicks = 20)
    public static void forbiddenWeaponsAreContrabandAtTheDealer(GameTestHelper h) {
        h.assertTrue(Factions.contraband(stack(Kind.SEALED_FLAME_BLADE)) && Factions.contraband(stack(Kind.AIR_SHATTER_CANNON)),
                "the illegal arms are contraband (Wanted if seen, confiscated on arrest)");
        h.assertTrue(!Factions.contraband(stack(Kind.ROSE_SWORD)), "legendaries aren't");
        var t = EntityType.WANDERING_TRADER.create(h.getLevel());
        BlackMarket.stock(t);
        int found = 0;
        for (var o : t.getOffers()) {
            var r = o.getResult();
            if (r.getItem() instanceof EdolasArmItem a && a.kind.illegal()) {
                found++;
                h.assertTrue(Charges.get(r) == a.kind.maxCharges, "sold fully charged");
            }
        }
        h.assertTrue(found == 2, "the dealer sells both, found " + found);
        h.succeed();
    }
}
