package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.FormSlots;
import com.arcaneguilds.magic.ItemKits;
import com.arcaneguilds.magic.LoadTestMeter;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Stream;

@GameTestHolder("arcaneguilds_load")
@PrefixGameTestTemplate(false)
public final class LoadTest {
    private static final int TICKS = 1200;
    private static final int WARMUP = 100;
    static final List<School> SCHOOLS = List.of(
            School.ICE_MAKE, School.WATER, School.FIRE, School.WIND, School.LIGHTNING, School.EARTH,
            School.SWORD_MAGIC, School.CARD_MAGIC, School.GUNS_MAGIC, School.BEAST, School.DEMON,
            School.CELESTIAL_SPIRIT, School.ANIMAL_SOUL, School.HEAVENLY_BODY, School.HIGH_SPEED,
            School.TITAN, School.FIRE_DRAGON_SLAYER, School.IRON_DRAGON_SLAYER,
            School.SKY_GOD_SLAYER, School.ICE_DEVIL_SLAYER);

    static final class Mage {
        final ServerPlayer player;
        final MagicData magic;
        final Vec3 home;
        final Random random;
        final boolean powerUp;
        long nextCast;
        long nextForm;

        Mage(ServerPlayer player, MagicData magic, Vec3 home, int warmup, int index, boolean powerUp) {
            this.player = player;
            this.magic = magic;
            this.home = home;
            this.powerUp = powerUp;
            random = new Random(314_000L + index);
            nextCast = warmup + 1 + random.nextInt(41);
            nextForm = warmup + 160 + random.nextInt(220);
        }
    }

    @GameTest(template = "empty", batch = "load-test", timeoutTicks = WARMUP + TICKS + 40)
    public static void twentyMages(GameTestHelper helper) {
        helper.assertTrue(Boolean.getBoolean("fairycraft.loadTest"), "Run via :neoforge:runLoadTestServer");
        var level = helper.getLevel();
        var center = helper.absolutePos(new BlockPos(15, 2, 15));
        for (int x = -15; x < 15; x++) {
            for (int z = -15; z < 15; z++) {
                level.setBlock(center.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
            }
        }
        AABB arena = new AABB(center).inflate(15, 30, 15);
        List<Mage> mages = new ArrayList<>();
        List<LivingEntity> targets = new ArrayList<>();
        LoadTestMeter meter = new LoadTestMeter(TICKS);
        for (int i = 0; i < SCHOOLS.size(); i++) {
            int x = 3 + i % 5 * 6;
            int z = 3 + i / 5 * 7;
            var mage = spawnMage(helper, SCHOOLS.get(i), x, z, i);
            mages.add(mage);
            meter.addBot(mage.player);
            var target = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(x, 2, z + 3));
            target.setNoGravity(true);
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
            target.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            target.setHealth(target.getMaxHealth());
            targets.add(target);
        }

        var clock = new ServerLoadClock(level.getServer(), meter, () -> countSpellEntities(level, arena, meter));
        helper.onEachTick(() -> {
            long tick = helper.getTick();
            if (tick < WARMUP) return;
            if (tick == WARMUP) {
                clock.start();
                ModNetwork.setEffectSinkForTest(LoadTestMeter::effect);
                return;
            }
            if (tick == WARMUP + TICKS + 1) {
                clock.stop();
                meter.stop();
                ModNetwork.setEffectSinkForTest(null);
                cleanup(level, mages, targets);
                LogUtils.getLogger().info("\n===== LOAD TEST =====\n{}===== END LOAD TEST =====", meter.report());
                helper.assertTrue(meter.samples() == TICKS, "Expected precisely 1,200 server tick samples");
                helper.assertTrue(meter.casts() >= 300 && meter.hits() > 0 && meter.deliveries() > 0,
                        "Expected at least 300 committed casts with damage and effect traffic");
                helper.assertTrue(meter.tickP95() < 25, "Server tick p95 must be under 25 ms");
                helper.succeed();
                return;
            }
            for (LivingEntity target : targets) {
                if (target.getHealth() < 512) target.setHealth(target.getMaxHealth());
            }
            for (Mage mage : mages) drive(mage, targets, arena, tick);
        });
    }

    private static Mage spawnMage(GameTestHelper helper, School school, int x, int z, int index) {
        var level = helper.getLevel();
        String name = "LoadMage" + index;
        var profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
        var player = FakePlayerFactory.get(level, profile);
        // NeoForge's shared fake connection has no channel until the fixture supplies one.
        var connection = player.connection.getConnection();
        if (connection.channel() == null) new EmbeddedChannel(connection);
        Vec3 home = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 2, z)));
        player.moveTo(home);
        player.setNoGravity(true);
        arm(helper, player, school);
        level.addNewPlayer(player);
        return ready(player, home, WARMUP, index);
    }

    /** Makes {@code player} a level 100, Prestige V mage of {@code school} with a full deck. */
    static void arm(GameTestHelper helper, ServerPlayer player, School school) {
        arm(player, school);
        var magic = Casting.state(player);
        helper.assertTrue(magic.level() == 100 && magic.prestige() == 5, "Expected a level 100, Prestige V mage");
    }

    static void arm(ServerPlayer player, School school) {
        var catalog = MagicKits.active();
        var kit = catalog.enabled().get(school.id);
        if (kit == null || kit.wip()) throw new IllegalStateException("Load-test school is not enabled: " + school.id);
        var magic = Casting.state(player);
        magic.setProgress(100, Long.MAX_VALUE, 5);
        magic.rebind(school);
        magic.regen(magic.maxMana());
        ModNetwork.claim(player);
        var pool = Stream.concat(kit.starterMoves().stream(), kit.poolMoves().stream())
                .distinct().map(catalog::move).filter(java.util.Objects::nonNull).toList();
        var known = pool.stream().map(MoveDef::id).toList();
        var deck = pool.stream().filter(move -> !LoadoutRules.isFormOnly(move) && !FormSlots.isHeldForm(move))
                .limit(MagicData.Loadout.MAX_SLOTS).map(MoveDef::id).toList();
        var loadout = new MagicData.Loadout(deck, List.of(), known);
        magic.setForms(new MagicData.Forms("", kit.fullForms()));
        for (String form : kit.fullForms()) {
            loadout = loadout.withFormSlots(form, pool.stream().filter(move -> form.equals(move.form()))
                    .limit(MagicData.Loadout.MAX_SLOTS).map(MoveDef::id).toList());
        }
        magic.setLoadout(loadout);
        drawItem(catalog, magic, player);
    }

    /** Equips the school's power-up, if it has one that needs nothing eaten, and wraps the player for {@link #drive}. */
    static Mage ready(ServerPlayer player, Vec3 home, int warmup, int index) {
        var catalog = MagicKits.active();
        var magic = Casting.state(player);
        boolean powerUp = catalog.powerUps().entrySet().stream()
                .filter(entry -> entry.getValue().matches(magic.schoolId()) && entry.getValue().unlock().eatMagic().isEmpty())
                .map(Map.Entry::getKey).sorted().anyMatch(id -> PowerUps.equip(player, id));
        return new Mage(player, magic, home, warmup, index, powerUp);
    }

    private static void drawItem(KitCatalog catalog, MagicData magic, ServerPlayer player) {
        var kit = catalog.schools().get(magic.schoolId());
        magic.setCollection(new MagicData.Collection(Map.of(), kit.arsenal().stream()
                .filter(item -> !ItemKits.spells(catalog, item).isEmpty())
                .limit(1).map(item -> item.id()).toList()));
        if (!magic.collection().arsenal().isEmpty()) Casting.input(player, "item");
    }

    static void drive(Mage mage, List<? extends LivingEntity> targets, AABB arena, long tick) {
        var player = mage.player;
        // Infinite Mana is local to the opted-in bots. Costs and cooldowns still go through normal casting.
        mage.magic.regen(mage.magic.maxMana());
        if (!arena.contains(player.position()) || player.getY() > mage.home.y + 6
                || player.getY() < mage.home.y - 1) player.moveTo(mage.home);
        if (tick >= mage.nextForm) {
            mage.nextForm = tick + 240 + mage.random.nextInt(141);
            if (mage.powerUp) PowerUps.toggle(player);
            else if (FormSlots.equipped(MagicKits.active(), mage.magic) != null) Casting.input(player, "exit");
            else TravelModes.use(player, mage.magic);
        }
        cast(mage, targets, tick);
    }

    /** Casts a random ready spell at the nearest target, every one to three seconds. */
    static void cast(Mage mage, List<? extends LivingEntity> targets, long tick) {
        var player = mage.player;
        if (tick < mage.nextCast) return;
        mage.nextCast = tick + 20 + mage.random.nextInt(41);
        var target = targets.stream().filter(LivingEntity::isAlive)
                .min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (target == null) return;
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        List<Integer> slots = new ArrayList<>(MagicData.Loadout.MAX_SLOTS);
        for (int slot = 1; slot <= MagicData.Loadout.MAX_SLOTS; slot++) {
            var move = Casting.slotDef(player, mage.magic, slot);
            if (move != null && mage.magic.canCast(move, player.level().getGameTime())) slots.add(slot);
        }
        if (!slots.isEmpty()) Casting.input(player, "start" + slots.get(mage.random.nextInt(slots.size())));
    }

    private static int countSpellEntities(ServerLevel level, AABB arena, LoadTestMeter meter) {
        return level.getEntities((Entity) null, arena, entity -> !entity.isRemoved()
                && (BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals("arcaneguilds")
                    || entity instanceof Projectile projectile && projectile.getOwner() != null
                        && meter.isBot(projectile.getOwner().getId()))).size();
    }

    private static void cleanup(ServerLevel level, List<Mage> mages, List<LivingEntity> targets) {
        for (Mage mage : mages) {
            Casting.clear(mage.player);
            PowerUps.stop(mage.player, false);
            level.removePlayerImmediately(mage.player, Entity.RemovalReason.DISCARDED);
        }
        targets.forEach(Entity::discard);
    }
}
