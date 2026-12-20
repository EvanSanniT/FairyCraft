package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Evan (Dec 20): FairyCraft armour and cosmetic columns in the inventory, next to the vanilla armour slots. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GearSlotTests {
    private static final String RUNE_KNIGHT = "arcaneguilds:rune_knight_armour";

    @GameTest(template = "empty", batch = "hidden_armour")
    public static void inventoryHasArmourAndCosmeticColumns(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        long gear = p.inventoryMenu.slots.stream().filter(s -> s instanceof GearSlots.GearSlot).count();
        h.assertTrue(gear == GearSlots.SIZE, "The inventory has 8 gear slots, got " + gear);
        var armourSlot = p.inventoryMenu.slots.stream().filter(s -> s instanceof GearSlots.GearSlot g && !g.cosmetic())
                .findFirst().orElseThrow();
        var cosmeticSlot = p.inventoryMenu.slots.stream().filter(s -> s instanceof GearSlots.GearSlot g && g.cosmetic())
                .findFirst().orElseThrow();
        h.assertTrue(armourSlot.mayPlace(FairyArmourItem.stack(Slot.HEAD, RUNE_KNIGHT)), "FairyCraft helmet fits");
        h.assertFalse(armourSlot.mayPlace(new ItemStack(Items.DIAMOND_HELMET)), "Vanilla armour is not FairyCraft armour");
        h.assertFalse(armourSlot.mayPlace(FairyArmourItem.stack(Slot.CHEST, RUNE_KNIGHT)), "A chest piece is not a helmet");
        h.assertTrue(cosmeticSlot.mayPlace(new ItemStack(Items.DIAMOND_HELMET)), "Any helmet works as a cosmetic");
        h.assertFalse(cosmeticSlot.mayPlace(new ItemStack(Items.DIAMOND_BOOTS)), "Boots don't go on the head");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "hidden_armour")
    public static void wornFairyArmourProtectsAndSurvivesRespawn(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = PlayerStore.INSTANCE.magic(p);
        data.setProgress(30, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, data);
        h.assertTrue(Armour.totals(p).defense() == 0, "Nothing worn yet");
        p.getInventory().add(FairyArmourItem.stack(Slot.CHEST, RUNE_KNIGHT));
        h.assertTrue(Armour.equip(p, Slot.CHEST, RUNE_KNIGHT), "Equip moves the held piece into the column");
        h.assertTrue(Armour.equippedId(p, Slot.CHEST).equals(RUNE_KNIGHT), "It sits in the chest slot");
        h.assertFalse(Armour.holds(p, Slot.HEAD, RUNE_KNIGHT), "Only the chest piece is held");
        int worn = Armour.totals(p).defense();
        h.assertTrue(worn > 0, "Worn FairyCraft armour gives Defense");
        h.assertTrue(p.getArmorValue() == 0, "It never shows up as vanilla armour");
        var respawn = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        GearSlots.load(respawn);
        h.assertTrue(Armour.equippedId(respawn, Slot.CHEST).equals(RUNE_KNIGHT), "The gear column stays on death");
        h.assertTrue(Armour.totals(respawn).defense() == worn, "Same Defense after respawning");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "hidden_armour")
    public static void oldDataArmourBecomesItems(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var saved = new CompoundTag();
        var owned = new CompoundTag();
        var chest = new CompoundTag();
        chest.putBoolean(RUNE_KNIGHT, true);
        owned.put("chest", chest);
        var head = new CompoundTag();
        head.putBoolean(RUNE_KNIGHT, true);
        owned.put("head", head);
        saved.put("owned", owned);
        var equipped = new CompoundTag();
        equipped.putString("chest", RUNE_KNIGHT);
        saved.put("equipped", equipped);
        PlayerStore.INSTANCE.extra(p).put("arcaneguilds.armour", saved);
        Armour.migrate(p);
        h.assertTrue(Armour.equippedId(p, Slot.CHEST).equals(RUNE_KNIGHT), "The equipped piece moves into the column");
        h.assertTrue(Armour.holds(p, Slot.HEAD, RUNE_KNIGHT), "Owned pieces arrive as items");
        Armour.migrate(p);
        long helmets = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (FairyArmourItem.is(p.getInventory().getItem(i), Slot.HEAD, RUNE_KNIGHT)) helmets++;
        h.assertTrue(helmets == 1, "Migration runs once, got " + helmets + " helmets");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "hidden_armour")
    public static void cosmeticsTravelInTheRankSync(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var seen = new CompoundTag[1];
        ModNetwork.setRankSinkForTest((viewer, tag) -> seen[0] = tag);
        try {
            GearSlots.ready(p).setItem(GearSlots.COSMETIC + Slot.HEAD.ordinal(), new ItemStack(Items.GOLDEN_HELMET));
            ModNetwork.broadcastRank(p, false);
            h.assertTrue(seen[0] != null, "A rank sync went out");
            var looks = seen[0].getList("cosmetics", 10);
            h.assertTrue(looks.size() == 4, "Four cosmetic entries");
            h.assertTrue(looks.getCompound(0).getString("id").equals("minecraft:golden_helmet"), "The head cosmetic is sent");
            h.assertTrue(looks.getCompound(1).isEmpty(), "Empty cosmetic slots send nothing");
        } finally {
            ModNetwork.setRankSinkForTest(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "hidden_armour")
    public static void armourCanShowOnTheBodyAndMakesCosmeticCopies(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var piece = FairyArmourItem.stack(Slot.CHEST, RUNE_KNIGHT);
        GearSlots.ready(p).setItem(Slot.CHEST.ordinal(), piece.copy());
        h.assertTrue(GearSlots.look(p, Slot.CHEST).isEmpty(), "Hidden by default");
        GearSlots.toggleShown(p, Slot.CHEST);
        h.assertTrue(FairyArmourItem.setOf(GearSlots.look(p, Slot.CHEST)).equals(RUNE_KNIGHT), "Shown once chosen");

        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, piece);
        p.setShiftKeyDown(true);
        piece.getItem().use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        p.setShiftKeyDown(false);
        ItemStack copy = ItemStack.EMPTY;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (com.arcaneguilds.magic.gear.FairyCosmeticItem.setOf(p.getInventory().getItem(i)).equals(RUNE_KNIGHT))
                copy = p.getInventory().getItem(i);
        h.assertFalse(copy.isEmpty(), "Crouch + use makes a cosmetic copy");
        h.assertFalse(p.getMainHandItem().isEmpty(), "and keeps the real piece");
        h.assertTrue(GearSlots.fits(GearSlots.COSMETIC + Slot.CHEST.ordinal(), copy), "The copy fits the cosmetic column");
        h.assertFalse(GearSlots.fits(Slot.CHEST.ordinal(), copy), "but never the armour column (no stats)");
        var cosmetic = copy.copy();
        GearSlots.ready(p).setItem(GearSlots.COSMETIC + Slot.CHEST.ordinal(), cosmetic);
        h.assertTrue(com.arcaneguilds.magic.gear.FairyCosmeticItem.setOf(GearSlots.look(p, Slot.CHEST)).equals(RUNE_KNIGHT),
                "A cosmetic shows instead of the armour");
        GearSlots.toggleShown(p, Slot.CHEST);
        h.succeed();
    }

}
