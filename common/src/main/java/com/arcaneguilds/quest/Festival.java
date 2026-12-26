package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.land.Jewels;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A festival in one of Fiore's towns, a quarter of an hour long: a drum tower with dancers round it, strings of
 * lanterns, stalls with free food, fireworks, and two games for everybody. Eight wish lanterns hide in the streets, and
 * straw ogres pop up at the gallery until a spell hits them. All of it is made of display entities, so no block of the
 * town changes and nothing is left when it is over.
 */
public final class Festival {
    private Festival() {}

    static final String TAG = "arcaneguilds.festival";
    static final int LENGTH = 20 * 60 * 15, WISHES = 8, POPS = 10, CHEER = 20 * 25;

    /** The three lantern colours of each town's festival. */
    private static final Map<String, List<Block>> COLOURS = Map.of(
            "quest_village", List.of(Blocks.SHROOMLIGHT, Blocks.RED_CONCRETE, Blocks.OCHRE_FROGLIGHT),
            "clover_valley", List.of(Blocks.PEARLESCENT_FROGLIGHT, Blocks.PINK_CONCRETE, Blocks.VERDANT_FROGLIGHT),
            "oshibana_station", List.of(Blocks.OCHRE_FROGLIGHT, Blocks.RED_CONCRETE, Blocks.SEA_LANTERN),
            "galuna_village", List.of(Blocks.SEA_LANTERN, Blocks.PURPLE_CONCRETE, Blocks.PEARLESCENT_FROGLIGHT),
            "sun_village", List.of(Blocks.SHROOMLIGHT, Blocks.ORANGE_CONCRETE, Blocks.RED_CONCRETE),
            "akane_resort", List.of(Blocks.OCHRE_FROGLIGHT, Blocks.CYAN_CONCRETE, Blocks.SEA_LANTERN));

    private record Stall(String title, String look, Block cloth, List<Item> food, List<Block> goods) {}

    private static final List<Stall> STALLS = List.of(
            new Stall("Bakery", "town_baker", Blocks.ORANGE_WOOL, List.of(Items.PUMPKIN_PIE, Items.COOKIE, Items.BREAD), List.of(Blocks.CAKE, Blocks.PUMPKIN, Blocks.HAY_BLOCK)),
            new Stall("Grill", "town_fisher", Blocks.RED_WOOL, List.of(Items.COOKED_SALMON, Items.COOKED_BEEF, Items.BAKED_POTATO), List.of(Blocks.SMOKER, Blocks.DRIED_KELP_BLOCK, Blocks.BARREL)),
            new Stall("Sweets", "town_florist", Blocks.PINK_WOOL, List.of(Items.HONEY_BOTTLE, Items.COOKIE, Items.GLOW_BERRIES), List.of(Blocks.HONEY_BLOCK, Blocks.PINK_CONCRETE, Blocks.CAKE)),
            new Stall("Fruit", "town_farmer", Blocks.LIME_WOOL, List.of(Items.MELON_SLICE, Items.APPLE, Items.SWEET_BERRIES), List.of(Blocks.MELON, Blocks.MOSS_BLOCK, Blocks.PUMPKIN)));

    /** Our own dance tune: steps up a five-note scale, -1 is a rest. */
    private static final int[] SCALE = {3, 5, 8, 10, 12, 15, 17, 20, 22};
    private static final int[] TUNE = {4, -1, 5, 4, 3, -1, 2, -1, 3, 4, 5, -1, 7, -1, 5, -1, 6, -1, 5, 4, 3, -1, 4, 5, 2, -1, 1, 2, 3, -1, -1, -1,
            4, -1, 5, 7, 8, -1, 7, -1, 6, 5, 4, -1, 5, -1, 3, -1, 2, 3, 4, -1, 5, 4, 3, 1, 2, -1, 0, -1, 2, -1, -1, -1};

    private static final class Party {
        final String town;
        final ServerLevel level;
        final List<Entity> things = new ArrayList<>();
        final List<BlockPos> wishes = new ArrayList<>();
        final Set<Entity> ogres = new HashSet<>();
        final Map<UUID, Set<Integer>> found = new HashMap<>();
        final Map<UUID, Integer> pops = new HashMap<>();
        final Set<String> fed = new HashSet<>();
        TownLife.Streets streets;
        BlockPos gallery;
        long start;
        boolean set;
        /** Who paid for it with gems, or "". */
        String host = "";

        Party(String town, ServerLevel level, long now) {
            this.town = town;
            this.level = level;
            start = now;
        }
    }

    private record Cheer(ServerLevel level, String town, TownLife.Streets streets, long until) {}

    private static @Nullable Party current;
    private static @Nullable Cheer cheer;

    static @Nullable String town() {
        return current == null ? null : current.town;
    }

    static boolean owns(Entity e) {
        return current != null && (current.things.contains(e) || current.ogres.contains(e));
    }

    static int left() {
        var f = current;
        return f == null ? 0 : (int) Math.max(0, (LENGTH - (f.level.getServer().getTickCount() - f.start)) / 20);
    }

    /** How this player does at the two games. */
    static String score(ServerPlayer p) {
        return current == null ? "" : "Lanterns " + current.found.getOrDefault(p.getUUID(), Set.of()).size() + "/" + current.wishes.size()
                + ", ogres " + current.pops.getOrDefault(p.getUUID(), 0) + "/" + POPS;
    }

    /** A festival {@code host} bought: just as big, but it pays no Jewel, XP, Season Marks or keys. */
    static boolean start(MinecraftServer server, String town, String host) {
        if (!start(server, town)) return false;
        current.host = host;
        return true;
    }

    static boolean start(MinecraftServer server, String town) {
        if (TownLife.busy() || TownLife.stand(server, town) == null) return false;
        cheer = null;
        current = new Party(town, server.overworld(), server.getTickCount());
        TownLife.hold(current.level, town, true);
        return true;
    }

    static void tick(MinecraftServer server) {
        cheering(server);
        var f = current;
        if (f == null) return;
        long now = server.getTickCount();
        if (!f.set) {
            if (now % 10 != 0) return;
            f.streets = TownLife.streets(f.level, f.town);
            if (f.streets == null) {
                if (now - f.start > 20 * 90) end(server, false);
                return;
            }
            f.start = now;
            f.set = true;
            build(f);
            var town = TownLife.data().towns.get(f.town);
            TownLife.tell(server, "The " + town.festival() + " has begun in " + town.name() + ": free food, dancing and games." + (f.host.isEmpty() ? "" : " " + f.host + " is treating everyone!"), ChatFormatting.YELLOW, true);
        }
        if (now - f.start > LENGTH) {
            end(server, true);
            return;
        }
        music(f, now - f.start);
        if (now % 10 == 0) wishes(f);
        if (now % 20 == 0) ogres(f);
        if (now % (f.level.isNight() ? 90 : 240) == 0) firework(f.level, TownLife.pick(f.level.getRandom(), f.streets.all()));
    }

    // ---- building it ----

    private static void build(Party f) {
        var r = f.level.getRandom();
        var at = f.streets.middle();
        var colours = COLOURS.getOrDefault(f.town, COLOURS.get("quest_village"));
        tower(f, at, colours);
        // strings of lanterns from the tower to poles round the square
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + .3;
            var want = at.offset((int) Math.round(Math.cos(a) * 11), 0, (int) Math.round(Math.sin(a) * 11));
            var pole = f.streets.all().stream().filter(p -> p.closerThan(want, 5)).min(Comparator.comparingDouble(p -> p.distSqr(want))).orElse(null);
            if (pole == null) continue;
            var foot = Vec3.atBottomCenterOf(pole);
            box(f, Blocks.STRIPPED_SPRUCE_LOG, foot.add(-.09, 0, -.09), .18, 4.3, .18, false);
            box(f, colours.get(1), foot.add(-.22, 4.3, -.22), .44, .1, .44, false);
            string(f, Vec3.atBottomCenterOf(at).add(Math.cos(a) * 1.5, 5, Math.sin(a) * 1.5), foot.add(0, 4.2, 0), colours);
        }
        var taken = new ArrayList<BlockPos>(List.of(at));
        var open = f.streets.all().stream().filter(p -> TownLife.room(f.streets.set(), p, 2) > .95).toList();
        for (var s : STALLS) {
            var spot = open.stream().filter(p -> Math.abs(Math.sqrt(p.distSqr(at)) - 9) < 4 && taken.stream().allMatch(t -> t == at || !t.closerThan(p, 6)))
                    .min(Comparator.comparingDouble(p -> Math.abs(Math.sqrt(p.distSqr(at)) - 8) + (p.hashCode() & 15) / 8.0)).orElse(null);
            if (spot == null) continue;
            taken.add(spot);
            stall(f, spot, s);
        }
        for (int i = 0; i < 8; i++) {                                        // the dancers, in a ring round the tower
            double a = i * Math.PI / 4;
            var p = at.offset((int) Math.round(Math.cos(a) * 4.6), 0, (int) Math.round(Math.sin(a) * 4.6));
            if (!f.streets.set().contains(p)) continue;
            var d = TownLife.bringOut(f.level, f.town, p, List.of("festival_red", "festival_blue", "festival_green", "festival_plum").get(i % 4), "dance");
            if (d == null) continue;
            turn(d, (float) Math.toDegrees(a) + 90);
            d.setMood(Townsperson.Mood.DANCE);
        }
        f.gallery = open.stream().filter(p -> !p.closerThan(at, 15) && taken.stream().noneMatch(t -> t.closerThan(p, 9)))
                .max(Comparator.comparingDouble(p -> TownLife.room(f.streets.set(), p, 7) * 60 - Math.sqrt(p.distSqr(at)))).orElse(at);
        words(f, "Ogre Gallery: hit them with a spell!", Vec3.atBottomCenterOf(f.gallery).add(0, 4.4, 0), 0xFFD860);
        for (int tries = 0; tries < 400 && f.wishes.size() < WISHES; tries++) {
            var p = TownLife.pick(r, f.streets.all());
            int apart = tries < 250 ? 12 : 5;
            if (p.closerThan(at, 12) || p.closerThan(f.gallery, 8) || f.wishes.stream().anyMatch(w -> w.closerThan(p, apart))) continue;
            f.wishes.add(p);
            var c = Vec3.atBottomCenterOf(p).add(0, 1.2, 0);
            box(f, colours.get(f.wishes.size() % 3), c.add(-.22, 0, -.22), .44, .55, .44, true);
            box(f, Blocks.DARK_OAK_PLANKS, c.add(-.27, .55, -.27), .54, .07, .54, false);
            box(f, Blocks.DARK_OAK_PLANKS, c.add(-.27, -.06, -.27), .54, .06, .54, false);
        }
    }

    /** The drum tower: four posts, a railed platform with a drummer, and a striped roof. */
    private static void tower(Party f, BlockPos at, List<Block> colours) {
        var o = Vec3.atBottomCenterOf(at);
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) {
            box(f, Blocks.STRIPPED_CHERRY_LOG, o.add(x * 1.45 - .12, 0, z * 1.45 - .12), .24, 5, .24, false);
            box(f, colours.getFirst(), o.add(x * 1.75 - .28, 3.75, z * 1.75 - .28), .56, .72, .56, true);
            box(f, Blocks.DARK_OAK_PLANKS, o.add(x * 1.75 - .33, 4.47, z * 1.75 - .33), .66, .08, .66, false);
        }
        box(f, Blocks.CHERRY_PLANKS, o.add(-1.75, 2.1, -1.75), 3.5, .22, 3.5, false);
        for (int side = 0; side < 4; side++) {                              // cloth in bands below the platform, rails above it
            boolean x = side < 2;
            double off = side % 2 == 0 ? -1.72 : 1.64;
            for (int i = 0; i < 6; i++) {
                double u = -1.7 + i * .567;
                box(f, i % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL, x ? o.add(u, 1.35, off) : o.add(off, 1.35, u), x ? .567 : .08, .75, x ? .08 : .567, false);
            }
            box(f, Blocks.RED_CONCRETE, x ? o.add(-1.7, 2.95, off) : o.add(off, 2.95, -1.7), x ? 3.4 : .1, .12, x ? .1 : 3.4, false);
        }
        for (int i = 0; i < 4; i++) {
            double w = 2.3 - i * .55;
            box(f, i % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL, o.add(-w, 5 + i * .3, -w), w * 2, .3, w * 2, false);
        }
        box(f, Blocks.GOLD_BLOCK, o.add(-.18, 6.2, -.18), .36, .5, .36, false);
        box(f, Blocks.RED_TERRACOTTA, o.add(.15, 2.32, -.6), .9, .85, 1.2, false);
        box(f, Blocks.WHITE_CONCRETE, o.add(.1, 2.4, -.5), .06, .7, 1, false);
        box(f, Blocks.WHITE_CONCRETE, o.add(1.04, 2.4, -.5), .06, .7, 1, false);
        var drummer = TownLife.bringOut(f.level, f.town, at, "festival_drummer", "drum");
        if (drummer == null) return;
        drummer.setNoGravity(true);
        drummer.moveTo(o.x - .55, o.y + 2.32, o.z, -90, 0);
        turn(drummer, -90);
        drummer.setMood(Townsperson.Mood.DANCE);
    }

    /** A line of lanterns that sags between two points; none hangs inside a wall. */
    private static void string(Party f, Vec3 a, Vec3 b, List<Block> colours) {
        int n = Math.max(3, (int) (a.distanceTo(b) / 1.35));
        for (int i = 1; i < n; i++) {
            double t = i / (double) n;
            var p = a.lerp(b, t).add(0, -Math.sin(t * Math.PI) * .9, 0);
            if (!f.level.getBlockState(BlockPos.containing(p)).isAir()) continue;
            var c = colours.get(i % 3);
            box(f, c, p.add(-.16, -.2, -.16), .32, .4, .32, true);
            box(f, Blocks.DARK_OAK_PLANKS, p.add(-.1, .2, -.1), .2, .08, .2, false);
        }
    }

    /** A stall that looks at the square: a counter with goods, a striped awning on posts, its name and its keeper. */
    private static void stall(Party f, BlockPos at, Stall s) {
        var mid = f.streets.middle();
        int dx = mid.getX() - at.getX(), dz = mid.getZ() - at.getZ();
        boolean alongX = Math.abs(dz) >= Math.abs(dx);                       // the counter runs across the way to the square
        int face = alongX ? dz >= 0 ? 1 : -1 : dx >= 0 ? 1 : -1;
        var o = Vec3.atBottomCenterOf(at);
        part(f, o, alongX, face, Blocks.SPRUCE_PLANKS, -1.5, 0, .55, 3, .9, .5);
        part(f, o, alongX, face, Blocks.STRIPPED_OAK_LOG, -1.6, .9, .45, 3.2, .1, .7);
        part(f, o, alongX, face, s.cloth, -1.4, .2, 1.05, 2.8, .5, .04);
        for (double u : new double[]{-1.55, 1.43}) {
            part(f, o, alongX, face, Blocks.STRIPPED_SPRUCE_LOG, u, 0, .95, .12, 2.5, .12);
            part(f, o, alongX, face, Blocks.STRIPPED_SPRUCE_LOG, u, 0, -.9, .12, 2.9, .12);
        }
        for (int i = 0; i < 6; i++) {
            var cloth = i % 2 == 0 ? s.cloth : Blocks.WHITE_WOOL;
            part(f, o, alongX, face, cloth, -1.74 + i * .58, 2.45, .2, .58, .12, 1.15);
            part(f, o, alongX, face, cloth, -1.74 + i * .58, 2.7, -1, .58, .12, 1.25);
            part(f, o, alongX, face, cloth, -1.74 + i * .58, 2.2, 1.3, .58, .3, .06);
        }
        for (int i = 0; i < s.goods.size(); i++) part(f, o, alongX, face, s.goods.get(i), -1.2 + i * .85, 1, .6, .42, .42, .42);
        words(f, s.title, (alongX ? o.add(0, 0, face * 1.4) : o.add(face * 1.4, 0, 0)).add(0, 2.95, 0), 0xFFF0C0);
        var keeper = TownLife.bringOut(f.level, f.town, at, s.look, "food:" + STALLS.indexOf(s));
        if (keeper != null) turn(keeper, alongX ? face > 0 ? 0 : 180 : face > 0 ? -90 : 90);
    }

    /** A box in a stall's own frame: u along the counter, v towards the square. */
    private static void part(Party f, Vec3 o, boolean alongX, int face, Block b, double u, double y, double v, double du, double dy, double dv) {
        double front = face > 0 ? v : -v - dv;
        box(f, b, alongX ? o.add(u, y, front) : o.add(front, y, u), alongX ? du : dv, dy, alongX ? dv : du, false);
    }

    private static void turn(Townsperson who, float yaw) {
        who.setYRot(yaw);
        who.setYHeadRot(yaw);
        who.setYBodyRot(yaw);
    }

    private static void box(Party f, Block block, Vec3 corner, double w, double h, double d, boolean lit) {
        var t = new CompoundTag();
        t.put("block_state", NbtUtils.writeBlockState(block.defaultBlockState()));
        var shape = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        shape.put("scale", floats(w, h, d));
        t.put("transformation", shape);
        if (lit) t.put("brightness", light());
        add(f, EntityType.BLOCK_DISPLAY.create(f.level), t, corner);
    }

    private static void words(Party f, String text, Vec3 at, int colour) {
        var t = new CompoundTag();
        t.putString("text", Component.Serializer.toJson(Component.literal(text).withStyle(s -> s.withColor(colour).withBold(true)), f.level.registryAccess()));
        t.putString("billboard", "vertical");
        t.putString("alignment", "center");
        t.put("brightness", light());
        add(f, EntityType.TEXT_DISPLAY.create(f.level), t, at);
    }

    private static CompoundTag light() {
        var t = new CompoundTag();
        t.putInt("sky", 15);
        t.putInt("block", 15);
        return t;
    }

    private static ListTag floats(double... of) {
        var l = new ListTag();
        for (double v : of) l.add(FloatTag.valueOf((float) v));
        return l;
    }

    private static void add(Party f, @Nullable Entity e, CompoundTag t, Vec3 at) {
        if (e == null) return;
        e.load(t);
        e.moveTo(at.x, at.y, at.z, 0, 0);
        e.addTag(TAG);
        f.things.add(e);
        f.level.addFreshEntity(e);
    }

    // ---- what goes on ----

    private static void music(Party f, long t) {
        if (t % 5 != 0) return;
        int step = (int) (t / 5 % (TUNE.length * 2 + 60));
        if (step >= TUNE.length * 2) return;
        var at = Vec3.atBottomCenterOf(f.streets.middle()).add(0, 3, 0);
        int note = TUNE[step % TUNE.length];
        if (note >= 0) {
            play(f, at, SoundEvents.NOTE_BLOCK_FLUTE, SCALE[note], .9f);
            f.level.sendParticles(ParticleTypes.NOTE, at.x, at.y + 1, at.z, 0, note / 9.0, 0, 0, 1);
        }
        if (step % 4 == 0) play(f, at, SoundEvents.NOTE_BLOCK_BASEDRUM, step % 16 == 0 ? 6 : 9, 1.1f);
        if (step % 8 == 6) play(f, at, SoundEvents.NOTE_BLOCK_HAT, 12, .5f);
        if (step % 8 == 0) play(f, at, SoundEvents.NOTE_BLOCK_GUITAR, step % 32 < 16 ? 3 : 8, .7f);
    }

    private static void play(Party f, Vec3 at, Holder<SoundEvent> sound, int note, float volume) {
        f.level.playSound(null, at.x, at.y, at.z, sound, SoundSource.RECORDS, volume, (float) Math.pow(2, (note - 12) / 12.0));
    }

    private static void wishes(Party f) {
        for (var p : f.level.players()) {
            if (p.isSpectator() || !p.blockPosition().closerThan(f.streets.middle(), 110)) continue;
            var mine = f.found.computeIfAbsent(p.getUUID(), k -> new HashSet<>());
            for (int i = 0; i < f.wishes.size(); i++) {
                if (mine.contains(i)) continue;
                var c = Vec3.atCenterOf(f.wishes.get(i)).add(0, 1, 0);
                double far = p.position().distanceToSqr(c);
                if (far < 40 * 40) f.level.sendParticles(p, ParticleTypes.END_ROD, false, c.x, c.y, c.z, 2, .25, .3, .25, .01);
                if (far > 2.6 * 2.6) continue;
                mine.add(i);
                f.level.sendParticles(p, ParticleTypes.FIREWORK, false, c.x, c.y, c.z, 24, .2, .3, .2, .12);
                p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1, (float) Math.pow(2, (mine.size() * 2 - 12) / 12.0));
                p.displayClientMessage(Component.literal("Wish lantern " + mine.size() + " of " + f.wishes.size()).withStyle(ChatFormatting.GOLD), true);
                if (mine.size() == f.wishes.size()) prize(f, p, "You found every wish lantern");
                Quests.changed(p);
            }
        }
    }

    /** Keeps a few straw ogres standing at the gallery, more when more people are about. */
    private static void ogres(Party f) {
        f.ogres.removeIf(Entity::isRemoved);
        int players = 0;
        for (var p : f.level.players()) if (!p.isSpectator() && p.blockPosition().closerThan(f.gallery, 40)) players++;
        if (players == 0) return;
        var near = f.streets.all().stream().filter(p -> p.closerThan(f.gallery, 8)).toList();
        while (f.ogres.size() < Math.min(9, 2 + players)) {
            var at = TownLife.pick(f.level.getRandom(), near);
            var o = ModRegistry.STORY_MAGE.get().create(f.level);
            if (o == null) return;
            o.setLook("straw_ogre", "horns");
            o.setNoAi(true);
            o.setSilent(true);
            o.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, f.level.getRandom().nextFloat() * 360, 0);
            o.setYHeadRot(o.getYRot());
            o.setYBodyRot(o.getYRot());
            o.addTag(TAG);
            f.ogres.add(o);
            f.level.addFreshEntity(o);
            f.level.sendParticles(ParticleTypes.POOF, o.getX(), o.getY() + .8, o.getZ(), 8, .3, .5, .3, .02);
        }
    }

    /** A player hit something at a festival: true for a straw ogre, which bursts instead of taking the blow. */
    static boolean hit(LivingEntity victim, DamageSource source) {
        var f = current;
        if (f == null || !f.ogres.contains(victim)) return false;
        if (!(source.getEntity() instanceof ServerPlayer p) || victim.isRemoved()) return true;
        f.ogres.remove(victim);
        f.level.sendParticles(ParticleTypes.WAX_ON, victim.getX(), victim.getY() + 1, victim.getZ(), 20, .4, .7, .4, .1);
        f.level.playSound(null, victim.blockPosition(), SoundEvents.CROP_BREAK, SoundSource.PLAYERS, 1, .8f);
        victim.discard();
        int n = f.pops.merge(p.getUUID(), 1, Integer::sum);
        p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, .5f, 1.2f);
        if (n <= POPS) p.displayClientMessage(Component.literal("Straw ogres: " + n + " of " + POPS).withStyle(ChatFormatting.GOLD), true);
        if (n == POPS) prize(f, p, "You cleared the ogre gallery");
        Quests.changed(p);
        return true;
    }

    private static void prize(Party f, ServerPlayer p, String why) {
        if (!f.host.isEmpty()) {
            p.sendSystemMessage(Component.literal(why + "! This festival is a gift from " + f.host + ", so the games are just for fun.").withStyle(ChatFormatting.GOLD));
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .7f, 1.3f);
            return;
        }
        int rating = Quests.rating(p);
        int jewel = (int) Math.round(WorldEvents.jewel(rating) * .4);
        long xp = Math.round(WorldEvents.xp(rating) * .4);
        Jewels.pay(p, jewel, "FairyCraft: " + TownLife.data().towns.get(f.town).festival());
        Progression.addXp(p, xp);
        Seasons.add(p, SeasonRules.STORY_MARKS);
        p.sendSystemMessage(Component.literal(why + ": +" + Jewels.amount(jewel) + ", +" + xp + " XP").withStyle(ChatFormatting.GOLD));
        com.arcaneguilds.crate.Crates.weeklyKey(p, "festival", com.arcaneguilds.crate.CrateKind.HARVEST);
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .7f, 1.3f);
    }

    /** A stall keeper hands each player something to eat, once a festival at each stall. False: this is no stall keeper. */
    static boolean serve(Townsperson keeper, ServerPlayer p) {
        var f = current;
        if (f == null || !keeper.town.equals(f.town) || !keeper.job.startsWith("food:")) return false;
        var stall = STALLS.get(Integer.parseInt(keeper.job.substring(5)));
        if (!f.fed.add(p.getUUID() + stall.title)) {
            keeper.say("One each! The others are hungry too.", 80);
            return true;
        }
        var food = new ItemStack(TownLife.pick(p.getRandom(), stall.food), 2);
        if (!p.getInventory().add(food)) p.drop(food, false);
        keeper.say("Here, fresh from the " + stall.title.toLowerCase(java.util.Locale.ROOT) + "!", 80);
        return true;
    }

    private static void firework(ServerLevel level, BlockPos at) {
        var r = level.getRandom();
        int[] colours = {0xF04858, 0xFFB030, 0xFFE860, 0x60E878, 0x58C8FF, 0xB070FF, 0xFF80C8};
        var bursts = new ArrayList<FireworkExplosion>();
        for (int i = 0; i < 1 + r.nextInt(2); i++)
            bursts.add(new FireworkExplosion(FireworkExplosion.Shape.values()[r.nextInt(3)], IntList.of(colours[r.nextInt(7)], colours[r.nextInt(7)]), IntList.of(0xFFF8E0), r.nextBoolean(), true));
        var rocket = new ItemStack(Items.FIREWORK_ROCKET);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(2, bursts));
        level.addFreshEntity(new FireworkRocketEntity(level, at.getX() + .5, at.getY() + 5, at.getZ() + .5, rocket));
    }

    // ---- the end ----

    static void end(MinecraftServer server, boolean over) {
        var f = current;
        if (f == null) return;
        current = null;
        if (!f.host.isEmpty()) com.arcaneguilds.gem.Gems.festivalOver(server, over && f.set);
        f.things.forEach(Entity::discard);
        f.ogres.forEach(Entity::discard);
        for (var p : TownLife.peopleOf(f.town)) if (!p.job.isEmpty() || p.look().startsWith("festival")) p.discard();
        TownLife.hold(f.level, f.town, false);
        for (var p : server.getPlayerList().getPlayers()) if (p.level().dimension() == Level.OVERWORLD) Quests.changed(p);
        if (!over || !f.set) return;
        var best = f.pops.entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> {
            var p = server.getPlayerList().getPlayer(e.getKey());
            return p == null ? "" : " Best shot at the ogre gallery: " + p.getGameProfile().getName() + ", with " + e.getValue() + ".";
        }).orElse("");
        var town = TownLife.data().towns.get(f.town);
        TownLife.tell(server, "The " + town.festival() + " in " + town.name() + " is over." + best, ChatFormatting.YELLOW, false);
    }

    /** A saved town comes out to thank the mages. */
    static void cheer(ServerLevel level, String town, TownLife.Streets streets) {
        cheer = new Cheer(level, town, streets, level.getServer().getTickCount() + CHEER);
    }

    private static void cheering(MinecraftServer server) {
        var c = cheer;
        long now = server.getTickCount();
        if (c == null || now % 20 != 0) return;
        var r = c.level.getRandom();
        var people = TownLife.peopleOf(c.town);
        if (now >= c.until) {
            cheer = null;
            for (var p : people) p.setMood(Townsperson.Mood.CALM);
            return;
        }
        if (people.size() < 9) {
            var spot = c.streets.all().stream().filter(p -> p.closerThan(c.streets.middle(), 9)).toList();
            var look = TownLife.data().towns.get(c.town).looks();
            for (int i = 0; i < 3 && !spot.isEmpty(); i++) TownLife.bringOut(c.level, c.town, TownLife.pick(r, spot), TownLife.pick(r, look), "");
        }
        for (var p : people) {
            p.setMood(Townsperson.Mood.DANCE);
            if (p.says().isEmpty() && r.nextInt(4) == 0) p.say(TownLife.pick(r, TownLife.data().thanks), 60);
        }
        if (now % 60 == 0) firework(c.level, TownLife.pick(r, c.streets.all()));
    }

    // ---- for tests ----

    public static List<BlockPos> wishesLeft(ServerPlayer p) {
        var f = current;
        if (f == null) return List.of();
        var mine = f.found.getOrDefault(p.getUUID(), Set.of());
        var out = new ArrayList<BlockPos>();
        for (int i = 0; i < f.wishes.size(); i++) if (!mine.contains(i)) out.add(f.wishes.get(i));
        return out;
    }

    public static List<Entity> ogresOut() {
        return current == null ? List.of() : List.copyOf(current.ogres);
    }

    public static int things() {
        return current == null ? 0 : current.things.size();
    }

    public static @Nullable BlockPos gallery() {
        return current == null ? null : current.gallery;
    }
}
