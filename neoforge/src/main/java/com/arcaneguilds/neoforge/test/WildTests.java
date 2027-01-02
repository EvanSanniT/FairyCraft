package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.quest.Mainland;
import com.arcaneguilds.quest.QuestNpc;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.VanillaMobs;
import com.arcaneguilds.quest.WildBandit;
import com.arcaneguilds.quest.WildBeast;
import com.arcaneguilds.quest.WildLands;
import com.arcaneguilds.quest.WildMobs;
import com.arcaneguilds.quest.WildSize;
import com.arcaneguilds.quest.WildSpawns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Consumer;

/** The people and beasts of the wilds fight, and the mainland only ever fills open water. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class WildTests {
    /** Puts a player and a mob on a stone floor this far apart and waits until the player is hurt by it. */
    private static <T extends Monster> void fights(GameTestHelper h, EntityType<T> type, int x0, int apart, Consumer<T> ready) {
        var level = h.getLevel();
        Difficulty.normal(level.getServer());
        var floor = new BlockPos(x0, 200, 24008);
        for (int x = -12; x <= apart + 12; x++) for (int z = -14; z <= 14; z++) {
            level.getChunk(floor.offset(x, 0, z));
            level.setBlockAndUpdate(floor.offset(x, 0, z), Blocks.STONE.defaultBlockState());
        }
        for (int x = -16; x <= apart + 16; x += 4) for (int z = 1499; z <= 1501; z++) level.setChunkForced(x0 + x >> 4, z, true);
        ServerPlayer p = MagicTrainingTests.survivalPlayer(h);
        p.teleportTo(level, x0 + .5, 201, 24008.5, -90, 0);
        var mob = type.create(level);
        mob.moveTo(x0 + apart + .5, 201, 24008.5, 90, 0);
        ready.accept(mob);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        h.succeedWhen(() -> {
            h.assertTrue(mob.isAlive() && mob.getTarget() == p, "it goes for the player: " + mob.getHealth() + " HP at " + mob.position() + " age " + mob.tickCount + ", player at " + p.position() + " " + p.gameMode.getGameModeForPlayer());
            h.assertTrue(p.getLastHurtByMob() == mob, "and hurts them, from " + mob.position());
            mob.discard();
            p.discard();
            Difficulty.release(level.getServer());
            for (int x = -16; x <= apart + 16; x += 4) for (int z = 1499; z <= 1501; z++) level.setChunkForced(x0 + x >> 4, z, false);
        });
    }

    @GameTest(template = "empty", batch = "wild_mobs", timeoutTicks = 500)
    public static void aBanditRaiderFights(GameTestHelper h) {
        fights(h, WildMobs.BANDIT.get(), 24000, 8, b -> b.become(WildBandit.Role.RAIDER));
    }

    @GameTest(template = "empty", batch = "wild_mobs", timeoutTicks = 500)
    public static void aBanditArcherShoots(GameTestHelper h) {
        fights(h, WildMobs.BANDIT.get(), 24100, 12, b -> b.become(WildBandit.Role.ARCHER));
    }

    @GameTest(template = "empty", batch = "wild_mobs", timeoutTicks = 500)
    public static void aDarkMagesBoltHits(GameTestHelper h) {
        fights(h, WildMobs.DARK_MAGE.get(), 24200, 12, b -> {});
    }

    @GameTest(template = "empty", batch = "wild_mobs", timeoutTicks = 500)
    public static void aVulcanSwats(GameTestHelper h) {
        fights(h, WildMobs.VULCAN.get(), 24300, 8, b -> {});
    }

    private static void beast(GameTestHelper h, WildBeast.Kind kind, int apart) {
        fights(h, WildMobs.beast(kind), 24400 + kind.ordinal() * 100, apart, b -> {});
    }

    @GameTest(template = "empty", batch = "wild_beasts", timeoutTicks = 600)
    public static void aGoblinClubs(GameTestHelper h) {
        beast(h, WildBeast.Kind.GOBLIN, 8);
    }

    @GameTest(template = "empty", batch = "wild_beasts", timeoutTicks = 600)
    public static void aLizardmanStrikes(GameTestHelper h) {
        beast(h, WildBeast.Kind.LIZARDMAN, 8);
    }

    @GameTest(template = "empty", batch = "wild_beasts", timeoutTicks = 600)
    public static void aWeretigerPounces(GameTestHelper h) {
        beast(h, WildBeast.Kind.WERETIGER, 8);
    }

    @GameTest(template = "empty", batch = "wild_beasts", timeoutTicks = 600)
    public static void aSandBeastCharges(GameTestHelper h) {
        beast(h, WildBeast.Kind.SAND_BEAST, 11);
    }

    @GameTest(template = "empty", batch = "wild_beasts", timeoutTicks = 600)
    public static void aRollidilloRollsOverYou(GameTestHelper h) {
        beast(h, WildBeast.Kind.ROLLIDILLO, 11);
    }

    @GameTest(template = "empty", batch = "wild_beasts_more", timeoutTicks = 600)
    public static void aDireWolfPounces(GameTestHelper h) {
        beast(h, WildBeast.Kind.DIRE_WOLF, 8);
    }

    @GameTest(template = "empty", batch = "wild_beasts_more", timeoutTicks = 600)
    public static void aGiantScorpionStings(GameTestHelper h) {
        beast(h, WildBeast.Kind.GIANT_SCORPION, 8);
    }

    @GameTest(template = "empty", batch = "wild_beasts_more", timeoutTicks = 600)
    public static void aHornedToadLeaps(GameTestHelper h) {
        beast(h, WildBeast.Kind.HORNED_TOAD, 8);
    }

    @GameTest(template = "empty", batch = "wild_beasts_more", timeoutTicks = 600)
    public static void aReefCrabSlams(GameTestHelper h) {
        beast(h, WildBeast.Kind.REEF_CRAB, 8);
    }

    @GameTest(template = "empty", batch = "wild_beasts_last", timeoutTicks = 600)
    public static void aMandragoraCallsUpRoots(GameTestHelper h) {
        beast(h, WildBeast.Kind.MANDRAGORA, 9);
    }

    @GameTest(template = "empty", batch = "wild_beasts_last", timeoutTicks = 600)
    public static void anIronBoarCharges(GameTestHelper h) {
        beast(h, WildBeast.Kind.IRON_BOAR, 11);
    }

    @GameTest(template = "empty", batch = "wild_beasts_last", timeoutTicks = 600)
    public static void aCrystalBeetleCharges(GameTestHelper h) {
        beast(h, WildBeast.Kind.CRYSTAL_BEETLE, 11);
    }

    @GameTest(template = "empty", batch = "wild_beasts_last", timeoutTicks = 600)
    public static void anOgreSwingsItsClub(GameTestHelper h) {
        beast(h, WildBeast.Kind.OGRE, 8);
    }

    @GameTest(template = "empty", batch = "wild_beasts_big", timeoutTicks = 600)
    public static void aDoscadonRams(GameTestHelper h) {
        beast(h, WildBeast.Kind.DOSCADON, 11);
    }

    @GameTest(template = "empty", batch = "wild_beasts_big", timeoutTicks = 600)
    public static void aGolemSlams(GameTestHelper h) {
        beast(h, WildBeast.Kind.GOLEM, 7);
    }

    @GameTest(template = "empty", batch = "wild_beasts_big", timeoutTicks = 800)
    public static void aHarpyThrowsWind(GameTestHelper h) {
        beast(h, WildBeast.Kind.HARPY, 9);
    }

    @GameTest(template = "empty", batch = "wild_beasts_big", timeoutTicks = 800)
    public static void aWyvernSwoops(GameTestHelper h) {
        beast(h, WildBeast.Kind.WYVERN, 9);
    }

    @GameTest(template = "empty", batch = "wild_beasts_big", timeoutTicks = 800)
    public static void aSeaSerpentBites(GameTestHelper h) {
        var level = h.getLevel();
        int x0 = 24400 + WildBeast.Kind.SEA_SERPENT.ordinal() * 100;
        for (int x = -7; x <= 15; x++) for (int z = -7; z <= 7; z++) for (int y = 201; y < 206; y++) {
            var p = new BlockPos(x0 + x, y, 24008 + z);
            level.setBlock(p, (x == -7 || x == 15 || Math.abs(z) == 7 ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), 2);
        }
        beast(h, WildBeast.Kind.SEA_SERPENT, 8);
    }

    @GameTest(template = "empty", batch = "wild_size")
    public static void biggerOnesAreHarderToBeatAndPayMore(GameTestHelper h) {
        double before = 0;
        for (double size : new double[]{.7, 1, 1.4, 2}) {
            var b = WildMobs.beast(WildBeast.Kind.GOBLIN).create(h.getLevel());
            WildSize.set(b, size);
            h.assertTrue(b.getMaxHealth() > before && b.getHealth() == b.getMaxHealth(), "tougher at " + size + ": " + b.getMaxHealth());
            h.assertTrue(Math.abs(b.getBbHeight() - 1.15 * size) < .01, "and as big as it looks: " + b.getBbHeight());
            before = b.getMaxHealth();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "vanilla_mobs")
    public static void minecraftsMonstersStayOutUnlessSomebodyCallsThem(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        var worlds = new java.util.ArrayList<>(java.util.List.of(server.overworld(), server.getLevel(Level.NETHER), server.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL)));
        for (var level : worlds) {
            boolean keeps = level.dimension() == Level.NETHER;
            for (var why : MobSpawnType.values()) {
                boolean called = switch (why) {
                    case NATURAL, CHUNK_GENERATION, SPAWNER, STRUCTURE, PATROL, JOCKEY, REINFORCEMENT, TRIGGERED -> false;
                    default -> true;
                };
                var zombie = EntityType.ZOMBIE.create(level);
                zombie.moveTo(at.getX(), at.getY(), at.getZ(), 0, 0);
                net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(zombie, level, level.getCurrentDifficultyAt(at), why, null);
                h.assertTrue(zombie.isSpawnCancelled() == !(keeps || called), "a zombie by " + why + " in " + level.dimension().location() + ": " + (zombie.isSpawnCancelled() ? "refused" : "let through"));
            }
        }
        h.assertFalse(VanillaMobs.banned(server.overworld(), EntityType.COW) || VanillaMobs.banned(server.overworld(), WildMobs.BANDIT.get()), "animals and our own monsters may come");
        var rules = server.getGameRules();
        h.assertFalse(rules.getBoolean(GameRules.RULE_DOINSOMNIA) || rules.getBoolean(GameRules.RULE_DO_PATROL_SPAWNING)
                || rules.getBoolean(GameRules.RULE_DO_WARDEN_SPAWNING) || !rules.getBoolean(GameRules.RULE_DISABLE_RAIDS), "no phantoms, patrols, wardens or raids");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wild_size")
    public static void everyOverworldBiomeHasFourHostileKinds(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var bare = new java.util.ArrayList<String>();
        for (var b : biomes.getTagOrEmpty(BiomeTags.IS_OVERWORLD)) {
            String id = b.unwrapKey().orElseThrow().location().getPath();
            var monsters = b.value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap();
            h.assertFalse(monsters.stream().anyMatch(m -> VanillaMobs.hostile(m.type)), id + " has vanilla monsters");
            if (id.equals("deep_dark") || id.equals("mushroom_fields")) continue;      // Minecraft's own quiet places
            long n = b.value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream().map(s -> s.type)
                    .filter(t -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace().equals("arcaneguilds")).distinct().count();
            if (n < 4) bare.add(id + " " + n);
        }
        h.assertTrue(bare.isEmpty(), "at least four in each: " + bare);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wild_size")
    public static void theyComeInGroupsWithRoomBetween(GameTestHelper h) {
        var level = h.getLevel();
        var at = new BlockPos(29000, 100, 29000);
        level.getChunk(at);
        var goblin = WildMobs.beast(WildBeast.Kind.GOBLIN);
        h.assertTrue(WildMobs.room(level, goblin, at), "an empty place has room");
        var one = goblin.create(level);
        one.moveTo(at, 0, 0);
        WildMobs.arrived(one, MobSpawnType.NATURAL);
        h.assertTrue(WildMobs.room(level, goblin, at.east(3)), "for its companions, who come in the same moment");
        h.assertFalse(WildMobs.room(level, WildMobs.BANDIT.get(), at.east(20)), "but not for others straight after");
        h.assertTrue(WildMobs.room(level, WildMobs.BANDIT.get(), at.east(80)), "further off there is room");
        h.succeed();
    }

    /** The wild's monsters come for a quest about them, and the dark alone brings none. */
    @GameTest(template = "empty", batch = "wild_spawns")
    public static void theyComeForQuestsAndNotForTheDark(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        h.assertTrue(WildSpawns.wanted(p) == null, "a mage without quests is after nobody");
        var magic = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p);
        String trial = "arcaneguilds:poison_dragon|";
        var steps = new java.util.HashMap<String, Integer>(java.util.Map.of(trial + "path", 2, trial + "steps", 2));
        magic.setLost(magic.lost().withTrial(steps));
        h.assertTrue(java.util.Set.of(WildMobs.beast(WildBeast.Kind.GIANT_SCORPION), WildMobs.beast(WildBeast.Kind.CRYSTAL_BEETLE), WildMobs.beast(WildBeast.Kind.HORNED_TOAD),
                        WildMobs.beast(WildBeast.Kind.PRISM_SPINNER), WildMobs.beast(WildBeast.Kind.MANA_LEECH))
                .equals(WildSpawns.wanted(p)), "a dragon's trial to hunt crawlers calls them: " + WildSpawns.wanted(p));
        steps.put(trial + "step", 1);
        magic.setLost(magic.lost().withTrial(steps));
        var eyes = WildSpawns.wanted(p);
        h.assertTrue(eyes != null && eyes.contains(WildMobs.beast(WildBeast.Kind.MANDRAGORA)), "and its gift of spider eyes calls those who drop them: " + eyes);
        magic.setLost(magic.lost().withTrial(java.util.Map.of()));
        var sweep = com.arcaneguilds.quest.QuestCatalog.active().quest("dailies/daily_monster_sweep");
        com.arcaneguilds.quest.Quests.start(p, sweep);
        var any = WildSpawns.wanted(p);
        h.assertTrue(any != null && any.isEmpty(), "\"Defeat 10 monsters\" calls whoever lives there: " + any);
        var level = h.getLevel();
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        for (var type : java.util.List.of(WildMobs.BANDIT.get(), WildMobs.beast(WildBeast.Kind.GOBLIN), WildMobs.DARK_MAGE.get()))
            h.assertFalse(net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, at, level.getRandom()), type + " doesn't come by itself");
        h.assertTrue(net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(WildMobs.BANDIT.get(), level, MobSpawnType.SPAWN_EGG, at, level.getRandom()), "but an egg works");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wild_mainland")
    public static void theMainlandFillsOpenWaterAndNothingElse(GameTestHelper h) {
        var level = h.getLevel().getServer().overworld();
        int half = 1264, wide = half * 2, top = 66;
        var heights = new byte[wide * wide];
        Arrays.fill(heights, (byte) top);
        var shape = new Mainland.Shape(half, new String[]{"magnolia"}, 100, 101, 102, 128, heights, new byte[wide * wide], Map.of(), Map.of());
        var chunk = level.getChunk(76, 76);
        int x0 = 76 * 16, z0 = 76 * 16;
        var p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 45; y < 75; y++)
            level.setBlock(p.set(x0 + x, y, z0 + z), (y < 50 ? Blocks.STONE : y <= 62 ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2);
        // a pier over the water, a chest on the sea bed, a sunken plank floor, and a bit of dry land
        level.setBlock(p.set(x0 + 2, 64, z0 + 2), Blocks.OAK_PLANKS.defaultBlockState(), 2);
        level.setBlock(p.set(x0 + 5, 50, z0 + 5), Blocks.CHEST.defaultBlockState(), 2);
        level.setBlock(p.set(x0 + 8, 55, z0 + 8), Blocks.OAK_PLANKS.defaultBlockState(), 2);
        level.setBlock(p.set(x0 + 11, 62, z0 + 11), Blocks.SAND.defaultBlockState(), 2);
        Mainland.fill(level, chunk, shape);
        h.assertTrue(level.getBlockState(p.set(x0 + 14, top, z0 + 3)).is(Blocks.GRASS_BLOCK), "open water becomes land");
        h.assertTrue(level.getBlockState(p.set(x0 + 14, 50, z0 + 3)).is(Blocks.STONE), "right down to the sea bed");
        h.assertTrue(level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + 14, z0 + 3) == top + 1, "and the world knows how high it is");
        for (int[] at : new int[][]{{2, 2}, {5, 5}, {8, 8}}) h.assertTrue(level.getBlockState(p.set(x0 + at[0], 62, z0 + at[1])).is(Blocks.WATER), "water at something built stays: " + at[0]);
        h.assertTrue(level.getBlockState(p.set(x0 + 2, 64, z0 + 2)).is(Blocks.OAK_PLANKS) && level.getBlockState(p.set(x0 + 5, 50, z0 + 5)).is(Blocks.CHEST) && level.getBlockState(p.set(x0 + 8, 55, z0 + 8)).is(Blocks.OAK_PLANKS), "and so does what was built");
        h.assertTrue(level.getBlockState(p.set(x0 + 11, 63, z0 + 11)).isAir(), "dry land stays as it is");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wild_landmark", timeoutTicks = 400)
    public static void aWildLandmarkHasItsPeopleAndCountsForQuests(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var level = p.server.overworld();
        var at = new BlockPos(-26000, 0, 28000);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) level.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
        p.teleportTo(level, at.getX() + .5, level.getMaxBuildHeight() - 20, at.getZ() + .5, 0, 0);
        p.setNoGravity(true);
        p.setInvulnerable(true);
        // as the world does it: the landmark starts in one chunk, and every chunk it reaches knows of it
        var source = level.getChunkSource();
        var mark = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, ArcaneGuilds.id("councillor_house")));
        var c = new ChunkPos(at);
        var start = mark.generate(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), source.randomState(), level.getStructureManager(), level.getSeed(), c, 0, level, b -> true);
        h.assertTrue(start.isValid(), "it finds its ground");
        level.getChunk(c.x, c.z).setStartForStructure(mark, start);
        var box = start.getBoundingBox();
        ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).forEach(q -> {
            level.getChunk(q.x, q.z).addReferenceForStructure(mark, c.toLong());
            start.placeInChunk(level, level.structureManager(), source.getGenerator(), level.getRandom(), new BoundingBox(q.getMinBlockX(), level.getMinBuildHeight(), q.getMinBlockZ(), q.getMaxBlockX(), level.getMaxBuildHeight(), q.getMaxBlockZ()), q);
        });
        h.succeedWhen(() -> {
            var place = QuestPlaces.near(p, "councillor_house");
            h.assertTrue(place != null && place.pos().distManhattan(at.atY(place.pos().getY())) < 90, "the quest place is the wild one here: " + place);
            h.assertTrue(level.getBlockState(place.pos()).isAir() && !level.getBlockState(place.pos().below()).isAir(), "you can stand there");
            var who = level.getEntitiesOfClass(QuestNpc.class, new AABB(place.pos()).inflate(60), n -> n.person().equals("last_council_survivor"));
            h.assertTrue(who.size() == 1, "one Last Council Survivor (" + who.size() + ")");
            who.forEach(QuestNpc::discard);
            p.teleportTo(level, at.getX() + 3000.5, 200, at.getZ() + .5, 0, 0);
            var far = QuestPlaces.near(p, "councillor_house");
            h.assertTrue(far == null || !far.equals(place), "and far away it is not");
            p.discard();
        });
    }

    @GameTest(template = "empty", batch = "fiore_lock", timeoutTicks = 200)
    public static void playersChangeNothingInFioreButBuildOutside(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var level = server.overworld();
        var p = MagicTrainingTests.survivalPlayer(h);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "fc quest setup lock on");
        BlockPos in = new BlockPos(800, 100, 800), out = new BlockPos(1100, 100, 1100);
        for (var at : new BlockPos[]{in, out}) {
            level.getChunk(at);
            level.setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
            for (var q : BlockPos.betweenClosed(at.offset(0, 0, 0), at.offset(9, 0, 9))) level.setBlockAndUpdate(q, Blocks.OAK_PLANKS.defaultBlockState());
            for (int x = 0; x < 9; x += 2) level.setBlockAndUpdate(at.offset(x, 1, 1), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(at.offset(0, 1, 4), Blocks.POTTED_POPPY.defaultBlockState());
            level.setBlockAndUpdate(at.offset(1, 1, 4), Blocks.OAK_SIGN.defaultBlockState());
            level.setBlockAndUpdate(at.offset(2, 1, 4), Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        }
        boolean[] broke = new boolean[2], placed = new boolean[2], pot = new boolean[2], lever = new boolean[2], frame = new boolean[2], stand = new boolean[2];
        for (int i = 0; i < 2; i++) {
            var at = i == 0 ? in : out;
            p.teleportTo(level, at.getX() + 3.5, 101, at.getZ() + 3.5, 0, 0);
            p.gameMode.destroyBlock(at.offset(4, 1, 1));
            broke[i] = level.isEmptyBlock(at.offset(4, 1, 1));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
            use(p, at.offset(3, 0, 6));
            placed[i] = level.getBlockState(at.offset(3, 1, 6)).is(Blocks.COBBLESTONE);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(p, at.offset(0, 1, 4));
            pot[i] = !level.getBlockState(at.offset(0, 1, 4)).is(Blocks.POTTED_POPPY);
            use(p, at.offset(2, 1, 4));
            lever[i] = level.getBlockState(at.offset(2, 1, 4)).getValue(BlockStateProperties.POWERED);
            var f = new ItemFrame(level, at.offset(0, 1, 2), Direction.SOUTH);
            level.addFreshEntity(f);
            f.hurt(level.damageSources().playerAttack(p), 1);
            frame[i] = f.isRemoved();
            var s = new ArmorStand(level, at.getX() + 6.5, 101, at.getZ() + 6.5);
            level.addFreshEntity(s);
            s.hurt(level.damageSources().playerAttack(p), 1);
            s.hurt(level.damageSources().explosion(null, p), 5);
            stand[i] = s.isRemoved();
            f.discard();
            s.discard();
            level.explode(null, at.getX() + 8.5, 101.5, at.getZ() + 8.5, 3, Level.ExplosionInteraction.TNT);
            level.setBlockAndUpdate(at.offset(7, 1, 7), Blocks.FIRE.defaultBlockState());
        }
        h.assertTrue(!broke[0] && !placed[0], "no breaking and no placing in Fiore: " + broke[0] + " " + placed[0]);
        h.assertTrue(broke[1] && placed[1], "both work outside: " + broke[1] + " " + placed[1]);
        h.assertTrue(!pot[0] && pot[1], "flowers stay in their pots in Fiore only: " + pot[0] + " " + pot[1]);
        h.assertTrue(lever[0] && lever[1], "levers work in both");
        h.assertTrue(!frame[0] && !stand[0] && frame[1] && stand[1], "so do item frames and armour stands: " + frame[0] + stand[0] + frame[1] + stand[1]);
        h.assertTrue(level.getBlockState(in.offset(8, 0, 8)).is(Blocks.OAK_PLANKS) && !level.getBlockState(out.offset(8, 0, 8)).is(Blocks.OAK_PLANKS), "TNT leaves Fiore whole");
        var enderman = EntityType.ENDERMAN.create(level);
        enderman.moveTo(in.getX(), 101, in.getZ());
        h.assertTrue(com.arcaneguilds.land.Land.blocksGriefing(enderman), "endermen take nothing");
        h.succeedWhen(() -> {
            h.assertTrue(!level.getBlockState(in.offset(7, 1, 7)).is(Blocks.FIRE), "fire goes out in Fiore");
            for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) h.assertTrue(level.getBlockState(in.offset(x, 0, z)).is(Blocks.OAK_PLANKS), "and burns nothing");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "fc quest setup lock auto");
            h.assertTrue(!QuestWorld.inFiore(level, in), "this is not the hub map, so without the command nothing is locked");
            for (var at : new BlockPos[]{in, out}) level.setChunkForced(at.getX() >> 4, at.getZ() >> 4, false);
            p.discard();
        });
    }

    private static void use(ServerPlayer p, BlockPos at) {
        p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter().add(0, .5, 0), Direction.UP, at, false));
    }

    @GameTest(template = "empty", batch = "wild_mainland")
    public static void aWorldThatIsNotTheHubHasNoMainland(GameTestHelper h) {
        h.assertTrue(Mainland.height(h.getLevel().getServer(), -330, -28) == 0, "no mainland here");
        h.succeed();
    }

    /** Fiore's outer provinces are Fiore too: nothing breaks there, but unlike round the city there are things to fight. */
    @GameTest(template = "empty", batch = "wild_provinces")
    public static void theOuterProvincesAreLockedButWild(GameTestHelper h) {
        var level = h.getLevel().getServer().overworld();
        var out = new BlockPos(2350, 100, -300);
        h.assertTrue(!QuestWorld.inFiore(level, out) && !WildLands.province(level, out, 0), "no provinces in a world that isn't the hub map");
        QuestWorld.hub(true);
        try {
            h.assertTrue(QuestWorld.inFiore(level, out), "a province lies in Fiore");
            h.assertTrue(WildLands.province(level, out, 0), "and counts as new land");
            h.assertTrue(QuestWorld.inFiore(level, new BlockPos(0, 100, 600)), "so does the country round the city");
            h.assertTrue(!QuestWorld.inFiore(level, new BlockPos(4700, 100, 0)), "the wilds begin beyond the provinces");
        } finally {
            QuestWorld.hub(false);
        }
        h.succeed();
    }
}
