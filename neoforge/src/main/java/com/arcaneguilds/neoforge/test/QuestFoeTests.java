package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestFoes;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.StoryBattles;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Whose fight a quest foe is (Evan, Dec 23 2026), and the warps of the private story battles. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class QuestFoeTests {
    @GameTest(template = "empty", batch = "quest-foes")
    public static void onlyTheQuestsPlayerAndTheirPartyCanHurtItsFoe(GameTestHelper h) {
        var owner = Step43Tests.mage(h);
        var mate = Step43Tests.mage(h);
        var stranger = Step43Tests.mage(h);
        var commands = h.getLevel().getServer().getCommands();
        var q = QuestCatalog.active().quest("side_lighthouse/the_keeper");
        var foe = Quests.spawnFoe(h.getLevel(), q.tasks().get(q.tasks().size() - 1), q, owner.getUUID(),
                h.absolutePos(new BlockPos(3, 2, 3)));
        h.assertTrue(foe != null, "The quest's boss rises");
        var by = h.getLevel().damageSources();
        float full = foe.getHealth();
        h.assertTrue(full >= 100, "A boss lasts longer than one hit, whatever mob it is made from, not " + full);

        h.assertFalse(foe.hurt(by.playerAttack(stranger), 5), "A stranger's hit does nothing");
        h.assertFalse(foe.hurt(by.indirectMagic(stranger, stranger), 5), "nor their spells");
        h.assertFalse(foe.hurt(by.playerAttack(mate), 5), "nor a player who isn't in the party yet");
        h.assertTrue(foe.getHealth() == full, "The boss kept its health");
        h.assertFalse(Casting.enemy(stranger, foe), "A stranger's spells don't aim at it either");

        commands.performPrefixedCommand(owner.createCommandSourceStack(), "party invite " + mate.getGameProfile().getName());
        commands.performPrefixedCommand(mate.createCommandSourceStack(), "party join " + owner.getGameProfile().getName());
        h.assertTrue(Casting.enemy(mate, foe) && foe.hurt(by.playerAttack(mate), 5), "A party mate can fight it");
        foe.invulnerableTime = 0;
        h.assertTrue(foe.hurt(by.playerAttack(owner), 5), "and so can its own player");
        h.assertTrue(foe.getHealth() < full, "The boss lost health");

        stranger.setHealth(stranger.getMaxHealth());
        stranger.invulnerableTime = 0;
        h.assertFalse(stranger.hurt(by.mobAttack(foe), 5), "The foe can't hurt a bystander");
        foe.discard();

        var wild = h.spawn(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(3, 2, 3));
        h.assertTrue(QuestFoes.owner(wild) == null && wild.hurt(by.playerAttack(stranger), 1), "Other mobs are anybody's");
        wild.discard();
        h.succeed();
    }

    /** Checked every second for every place: a place nobody is near must not gather one warp after the other. */
    @GameTest(template = "empty", batch = "quest-foes", timeoutTicks = 300)
    public static void aPlaceNobodyIsNearGetsOneWarpNotMany(GameTestHelper h) {
        var level = h.getLevel();
        var places = QuestPlaces.of(level.getServer());
        String id = "sun_village_hall";
        for (String a : com.arcaneguilds.quest.StoryArenas.active().arenas().keySet()) if (places.get(a) == null) id = a;
        String place = id;
        BlockPos far = h.absolutePos(BlockPos.ZERO).offset(3_000, 4, 3_000);
        var there = Step43Tests.mage(h);
        there.moveTo(far.getX() + .5, far.getY(), far.getZ() + .5);   // only to say where; nobody stays there
        places.set(place, there, 3);
        h.getLevel().getServer().getPlayerList().remove(there);
        for (int i = 0; i < 5; i++) StoryBattles.ensureWarps(level.getServer());
        ChunkPos chunk = new ChunkPos(far);
        level.setChunkForced(chunk.x, chunk.z, true);
        h.succeedWhen(() -> {
            h.assertTrue(level.isPositionEntityTicking(far), "The land is loaded now");
            for (int i = 0; i < 3; i++) StoryBattles.ensureWarps(level.getServer());
            int warps = level.getEntities(ModRegistry.STORY_WARP.get(), new AABB(far).inflate(5), w -> true).size();
            h.assertTrue(warps == 1, "One warp stands there, not " + warps);
            places.remove(place);
            level.setChunkForced(chunk.x, chunk.z, false);
        });
    }

    /** Without /fc quest setup a story's fight has no place: the warp opens beside the player instead of never. */
    @GameTest(template = "empty", batch = "quest-foes", timeoutTicks = 100)
    public static void aStoryFightWithoutAPlaceOpensItsWarpBesideThePlayer(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        h.assertTrue(QuestPlaces.of(h.getLevel().getServer()).get("hakobe_ridge") == null, "Nobody placed the ridge");
        var q = QuestCatalog.active().quest("hakobe/tracks_in_the_snow");
        Quests.start(p, q);
        for (int i = 0; i < 4; i++) Quests.check(p, q);
        var warps = h.getLevel().getEntities(ModRegistry.STORY_WARP.get(), new AABB(at).inflate(6), w -> true);
        h.assertTrue(warps.size() == 1 && warps.getFirst().placeId().equals(q.tasks().get(1).at()),
                "One warp to the fight, got " + warps.size());
        warps.getFirst().discard();
        h.succeed();
    }
}
